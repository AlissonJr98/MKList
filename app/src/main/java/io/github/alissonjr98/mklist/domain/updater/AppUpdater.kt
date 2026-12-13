package io.github.alissonjr98.mklist.domain.updater

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class UpdateChannel {
    GITHUB_RELEASES,
    GOOGLE_PLAY
}

enum class UpdateError {
    NO_INTERNET,
    RATE_LIMITED,
    NO_RELEASE_FOUND,
    MISSING_ASSETS,
    INSUFFICIENT_STORAGE,
    WIFI_REQUIRED,
    CHECKSUM_MISMATCH,
    CANCELLED,
    UNKNOWN
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(
        val versionTag: String,
        val changelog: String,
        val apkSizeBytes: Long
    ) : UpdateUiState
    data class Downloading(
        val versionTag: String,
        val progressPercent: Int,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateUiState
    data class VerifyingChecksum(val versionTag: String) : UpdateUiState
    data class NeedsInstallPermission(val versionTag: String) : UpdateUiState
    data class ReadyToInstall(val versionTag: String) : UpdateUiState
    data class Error(val error: UpdateError) : UpdateUiState
}

/**
 * Contrato neutro de atualizacao compartilhado entre os flavors `github` e `play`.
 * Nenhuma referencia de Activity e armazenada como propriedade (evita memory leak).
 */
interface AppUpdater {
    val channel: UpdateChannel
    val supportsManualCheck: Boolean
    val supportsWifiOnlySetting: Boolean
    val state: StateFlow<UpdateUiState>
    val wifiOnly: StateFlow<Boolean>

    fun onAppStarted(activity: Activity)
    fun checkManually()
    fun startDownload()
    fun cancelDownload()
    fun dismissUpdate()
    fun ignoreCurrentVersion()
    fun setWifiOnly(enabled: Boolean)
    fun triggerInstall(activity: Activity)
    fun clearFeedbackState()
}
