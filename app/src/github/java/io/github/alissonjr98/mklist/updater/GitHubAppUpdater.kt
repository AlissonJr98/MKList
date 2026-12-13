package io.github.alissonjr98.mklist.updater

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alissonjr98.mklist.BuildConfig
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import io.github.alissonjr98.mklist.domain.updater.UpdateError
import io.github.alissonjr98.mklist.domain.updater.UpdateUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private data class ResolvedRelease(
    val tagName: String,
    val changelog: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val sha256Url: String
)

/**
 * Atualizador automatico via GitHub Releases (compilado EXCLUSIVAMENTE no flavor `github`).
 *
 * Caracteristicas de seguranca:
 * - Zero tokens/segredos embarcados (repositorio publico).
 * - Exige HTTPS em todas as requisicoes e URLs de assets.
 * - Verifica obrigatoriamente o hash SHA-256 do APK baixado; aborta e apaga se divergir.
 * - Suporta retomada via HTTP Range e respeita a preferencia "Baixar apenas no Wi-Fi".
 * - Nao retem referencia de Activity (evita memory leak).
 */
@Singleton
class GitHubAppUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferences: GitHubUpdatePreferences,
    private val timeProvider: TimeProvider
) : AppUpdater {

    override val channel: UpdateChannel = UpdateChannel.GITHUB_RELEASES
    override val supportsManualCheck: Boolean = true
    override val supportsWifiOnlySetting: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true }

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    override val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    override val wifiOnly: StateFlow<Boolean> = preferences.wifiOnlyFlow
        .stateIn(scope, SharingStarted.Eagerly, true)

    @Volatile
    private var latestRelease: ResolvedRelease? = null
    @Volatile
    private var verifiedApkFile: File? = null
    private var activeJob: Job? = null

    override fun onAppStarted(activity: Activity) {
        scope.launch {
            cleanupCachedApks()
            val now = timeProvider.nowEpochMs()
            val lastCheck = preferences.getLastCheckEpochMs()
            if (now - lastCheck < AUTO_CHECK_INTERVAL_MS) return@launch
            checkForUpdate(isManual = false)
        }
    }

    private fun cleanupCachedApks() {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates")
            if (updatesDir.exists()) {
                updatesDir.listFiles()?.forEach { file ->
                    if (file.lastModified() < timeProvider.nowEpochMs() - 24L * 60L * 60L * 1000L) {
                        file.delete()
                    }
                }
            }
        }
    }

    override fun checkManually() {
        activeJob?.cancel()
        activeJob = scope.launch {
            checkForUpdate(isManual = true)
        }
    }

    override fun startDownload() {
        val release = latestRelease ?: return
        activeJob?.cancel()
        activeJob = scope.launch {
            downloadAndVerify(release)
        }
    }

    override fun cancelDownload() {
        activeJob?.cancel()
        activeJob = null
        _state.value = UpdateUiState.Error(UpdateError.CANCELLED)
    }

    override fun dismissUpdate() {
        _state.value = UpdateUiState.Idle
    }

    override fun ignoreCurrentVersion() {
        val tag = latestRelease?.tagName ?: return
        scope.launch {
            preferences.setIgnoredTag(tag)
            _state.value = UpdateUiState.Idle
        }
    }

    override fun setWifiOnly(enabled: Boolean) {
        scope.launch {
            preferences.setWifiOnly(enabled)
        }
    }

    override fun clearFeedbackState() {
        if (_state.value is UpdateUiState.UpToDate || _state.value is UpdateUiState.Error) {
            _state.value = UpdateUiState.Idle
        }
    }

    override fun triggerInstall(activity: Activity) {
        val apkFile = verifiedApkFile ?: return
        val tag = latestRelease?.tagName.orEmpty()
        if (!apkFile.exists()) {
            _state.value = UpdateUiState.Error(UpdateError.UNKNOWN)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activity.packageManager.canRequestPackageInstalls()
        ) {
            _state.value = UpdateUiState.NeedsInstallPermission(tag)
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                "package:${activity.packageName}".toUri()
            )
            runCatching { activity.startActivity(settingsIntent) }
            return
        }

        val apkUri = FileProvider.getUriForFile(
            activity,
            "${activity.packageName}.updater.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            activity.startActivity(installIntent)
            _state.value = UpdateUiState.Idle
        }.onFailure {
            _state.value = UpdateUiState.Error(UpdateError.UNKNOWN)
        }
    }

    private suspend fun checkForUpdate(isManual: Boolean) {
        if (!hasInternetConnection()) {
            if (isManual) _state.value = UpdateUiState.Error(UpdateError.NO_INTERNET)
            return
        }
        if (isManual) {
            _state.value = UpdateUiState.Checking
        }

        val url = "https://api.github.com/repos/${BuildConfig.GITHUB_REPO}/releases/latest"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MKlist-Android/${BuildConfig.VERSION_NAME}")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                preferences.setLastCheckEpochMs(timeProvider.nowEpochMs())
                when (response.code) {
                    200 -> {
                        val body = response.body.string()
                        val dto = json.decodeFromString<GitHubReleaseDto>(body)
                        if (dto.draft || dto.prerelease) {
                            if (isManual) _state.value = UpdateUiState.UpToDate
                            return
                        }
                        if (!SemVerComparator.isRemoteNewer(dto.tagName, BuildConfig.VERSION_NAME)) {
                            if (isManual) _state.value = UpdateUiState.UpToDate
                            return
                        }
                        if (!isManual && preferences.getIgnoredTag() == dto.tagName) {
                            return
                        }

                        val apkAsset = dto.assets.firstOrNull {
                            it.name.endsWith(".apk", ignoreCase = true) &&
                                it.downloadUrl.startsWith("https://")
                        }
                        val shaAsset = dto.assets.firstOrNull {
                            it.name.endsWith(".sha256", ignoreCase = true) &&
                                it.downloadUrl.startsWith("https://")
                        }
                        if (apkAsset == null || shaAsset == null) {
                            if (isManual) _state.value = UpdateUiState.Error(UpdateError.MISSING_ASSETS)
                            return
                        }

                        val resolved = ResolvedRelease(
                            tagName = dto.tagName,
                            changelog = dto.body.orEmpty().trim(),
                            apkUrl = apkAsset.downloadUrl,
                            apkSizeBytes = apkAsset.size,
                            sha256Url = shaAsset.downloadUrl
                        )
                        latestRelease = resolved
                        _state.value = UpdateUiState.Available(
                            versionTag = resolved.tagName,
                            changelog = resolved.changelog,
                            apkSizeBytes = resolved.apkSizeBytes
                        )
                    }
                    404 -> {
                        if (isManual) _state.value = UpdateUiState.Error(UpdateError.NO_RELEASE_FOUND)
                    }
                    403, 429 -> {
                        if (isManual) _state.value = UpdateUiState.Error(UpdateError.RATE_LIMITED)
                    }
                    else -> {
                        if (isManual) _state.value = UpdateUiState.Error(UpdateError.UNKNOWN)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: UnknownHostException) {
            if (isManual) _state.value = UpdateUiState.Error(UpdateError.NO_INTERNET)
        } catch (_: IOException) {
            if (isManual) _state.value = UpdateUiState.Error(UpdateError.NO_INTERNET)
        } catch (_: Throwable) {
            if (isManual) _state.value = UpdateUiState.Error(UpdateError.UNKNOWN)
        }
    }

    private suspend fun downloadAndVerify(release: ResolvedRelease) = withContext(Dispatchers.IO) {
        if (!hasInternetConnection()) {
            _state.value = UpdateUiState.Error(UpdateError.NO_INTERNET)
            return@withContext
        }
        if (wifiOnly.value && !isOnWifi()) {
            _state.value = UpdateUiState.Error(UpdateError.WIFI_REQUIRED)
            return@withContext
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        // Remove APKs antigos de outras versoes para nao acumular espaco
        val safeTagFileName = release.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val targetApk = File(updatesDir, "mklist-$safeTagFileName.apk")
        updatesDir.listFiles()?.forEach { old ->
            if (old.name != targetApk.name) old.delete()
        }

        val requiredBytes = (release.apkSizeBytes * 2L) + MIN_EXTRA_STORAGE_BYTES
        if (!hasEnoughStorage(updatesDir, requiredBytes)) {
            _state.value = UpdateUiState.Error(UpdateError.INSUFFICIENT_STORAGE)
            return@withContext
        }

        try {
            // 1. Baixar arquivo .sha256 oficial da release
            val expectedHashContent = fetchText(release.sha256Url)
            val expectedHash = Sha256Verifier.extractExpectedHash(expectedHashContent)
            if (expectedHash == null) {
                _state.value = UpdateUiState.Error(UpdateError.MISSING_ASSETS)
                return@withContext
            }

            // 2. Baixar APK com retomada HTTP Range se houver download parcial anterior
            var existingBytes = if (targetApk.exists()) targetApk.length() else 0L
            if (release.apkSizeBytes > 0L && existingBytes > release.apkSizeBytes) {
                targetApk.delete()
                existingBytes = 0L
            }

            if (release.apkSizeBytes <= 0L || existingBytes < release.apkSizeBytes) {
                val requestBuilder = Request.Builder()
                    .url(release.apkUrl)
                    .header("User-Agent", "MKlist-Android/${BuildConfig.VERSION_NAME}")
                if (existingBytes > 0L) {
                    requestBuilder.header("Range", "bytes=$existingBytes-")
                }

                httpClient.newCall(requestBuilder.build()).execute().use { response ->
                    val isResumed = response.code == 206 && existingBytes > 0L
                    if (response.code !in listOf(200, 206)) {
                        if (response.code == 416) {
                            targetApk.delete()
                        }
                        _state.value = UpdateUiState.Error(UpdateError.UNKNOWN)
                        return@withContext
                    }

                    val body = response.body
                    val contentLength = body.contentLength()
                    val totalBytes = when {
                        isResumed && contentLength > 0L -> existingBytes + contentLength
                        contentLength > 0L -> contentLength
                        else -> release.apkSizeBytes
                    }

                    var downloaded = if (isResumed) existingBytes else 0L
                    body.byteStream().use { input ->
                        FileOutputStream(targetApk, isResumed).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var lastEmittedPercent = -1
                            while (isActive) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val percent = if (totalBytes > 0L) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    0
                                }
                                if (percent != lastEmittedPercent) {
                                    lastEmittedPercent = percent
                                    _state.value = UpdateUiState.Downloading(
                                        versionTag = release.tagName,
                                        progressPercent = percent,
                                        downloadedBytes = downloaded,
                                        totalBytes = totalBytes
                                    )
                                }
                            }
                        }
                    }
                    if (!isActive) {
                        _state.value = UpdateUiState.Error(UpdateError.CANCELLED)
                        return@withContext
                    }
                }
            }

            // 3. Verificacao obrigatoria de integridade SHA-256
            _state.value = UpdateUiState.VerifyingChecksum(release.tagName)
            val valid = Sha256Verifier.verifyFile(targetApk, expectedHash)
            if (!valid) {
                targetApk.delete()
                verifiedApkFile = null
                _state.value = UpdateUiState.Error(UpdateError.CHECKSUM_MISMATCH)
                return@withContext
            }

            verifiedApkFile = targetApk
            val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            _state.value = if (needsPerm) {
                UpdateUiState.NeedsInstallPermission(release.tagName)
            } else {
                UpdateUiState.ReadyToInstall(release.tagName)
            }
        } catch (cancelled: CancellationException) {
            _state.value = UpdateUiState.Error(UpdateError.CANCELLED)
            throw cancelled
        } catch (_: IOException) {
            _state.value = UpdateUiState.Error(UpdateError.NO_INTERNET)
        } catch (_: Throwable) {
            _state.value = UpdateUiState.Error(UpdateError.UNKNOWN)
        }
    }

    private fun fetchText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "MKlist-Android/${BuildConfig.VERSION_NAME}")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return response.body.string()
        }
    }

    private fun hasInternetConnection(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private fun hasEnoughStorage(dir: File, requiredBytes: Long): Boolean {
        return runCatching {
            val stat = StatFs(dir.absolutePath)
            stat.availableBytes >= requiredBytes
        }.getOrDefault(true)
    }

    companion object {
        // Verifica automaticamente ao abrir o app com janela curta (5 min) para detectar novas versoes na hora
        private const val AUTO_CHECK_INTERVAL_MS = 5L * 60L * 1000L
        private const val MIN_EXTRA_STORAGE_BYTES = 10L * 1024L * 1024L // 10 MB de folga
    }
}
