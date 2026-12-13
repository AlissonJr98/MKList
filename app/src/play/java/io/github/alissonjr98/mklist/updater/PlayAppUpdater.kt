package io.github.alissonjr98.mklist.updater

import android.app.Activity
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import io.github.alissonjr98.mklist.domain.updater.UpdateUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Atualizador oficial do flavor `play` (Play In-App Updates flexivel implementado na Etapa 13).
 * ZERO codigo de download de APK, ZERO OkHttp e ZERO permissao REQUEST_INSTALL_PACKAGES.
 */
@Singleton
class PlayAppUpdater @Inject constructor() : AppUpdater {
    override val channel: UpdateChannel = UpdateChannel.GOOGLE_PLAY
    override val supportsManualCheck: Boolean = false
    override val supportsWifiOnlySetting: Boolean = false

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    override val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private val _wifiOnly = MutableStateFlow(true)
    override val wifiOnly: StateFlow<Boolean> = _wifiOnly.asStateFlow()

    override fun onAppStarted(activity: Activity) = Unit
    override fun checkManually() = Unit
    override fun startDownload() = Unit
    override fun cancelDownload() = Unit
    override fun dismissUpdate() { _state.value = UpdateUiState.Idle }
    override fun ignoreCurrentVersion() = Unit
    override fun setWifiOnly(enabled: Boolean) = Unit
    override fun triggerInstall(activity: Activity) = Unit
    override fun clearFeedbackState() { _state.value = UpdateUiState.Idle }
}
