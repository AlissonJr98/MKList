package io.github.alissonjr98.mklist.updater

import android.app.Activity
import android.content.Context
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import io.github.alissonjr98.mklist.domain.updater.UpdateUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementacao oficial de atualizacoes do flavor `play` usando Google Play In-App Updates
 * em modo flexivel (FLEXIBLE).
 *
 * - ZERO codigo de download de APK, ZERO OkHttp e ZERO permissao REQUEST_INSTALL_PACKAGES.
 * - Usa WeakReference temporaria da Activity apenas durante a verificacao assincrona,
 *   garantindo ausencia de memory leak ao rotacionar ou fechar a tela.
 */
@Singleton
class PlayAppUpdater @Inject constructor(
    @param:ApplicationContext context: Context
) : AppUpdater {

    override val channel: UpdateChannel = UpdateChannel.GOOGLE_PLAY
    override val supportsManualCheck: Boolean = false
    override val supportsWifiOnlySetting: Boolean = false

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    override val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _wifiOnly = MutableStateFlow(true)
    override val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.DOWNLOADED -> {
                _state.value = UpdateUiState.ReadyToInstall(versionTag = "Google Play")
            }
            InstallStatus.INSTALLED,
            InstallStatus.CANCELED,
            InstallStatus.FAILED -> {
                _state.value = UpdateUiState.Idle
            }
            else -> Unit
        }
    }

    init {
        appUpdateManager.registerListener(installStateListener)
    }

    override fun onAppStarted(activity: Activity) {
        val activityRef = WeakReference(activity)
        appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) {
                _state.value = UpdateUiState.ReadyToInstall(versionTag = "Google Play")
                return@addOnSuccessListener
            }

            val isFlexibleAllowed =
                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)

            val hostActivity = activityRef.get()
            if (isFlexibleAllowed && hostActivity != null && !hostActivity.isFinishing && !hostActivity.isDestroyed) {
                runCatching {
                    val options = AppUpdateOptions.newBuilder(AppUpdateType.FLEXIBLE).build()
                    appUpdateManager.startUpdateFlowForResult(
                        info,
                        hostActivity,
                        options,
                        REQUEST_CODE_FLEXIBLE_UPDATE
                    )
                }
            }
        }
    }

    override fun checkManually() = Unit
    override fun startDownload() = Unit
    override fun cancelDownload() = Unit

    override fun dismissUpdate() {
        _state.value = UpdateUiState.Idle
    }

    override fun ignoreCurrentVersion() = Unit
    override fun setWifiOnly(enabled: Boolean) = Unit

    override fun triggerInstall(activity: Activity) {
        appUpdateManager.completeUpdate()
        _state.value = UpdateUiState.Idle
    }

    override fun clearFeedbackState() {
        _state.value = UpdateUiState.Idle
    }

    companion object {
        private const val REQUEST_CODE_FLEXIBLE_UPDATE = 4102
    }
}
