package io.github.alissonjr98.mklist.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alissonjr98.mklist.data.backup.BackupError
import io.github.alissonjr98.mklist.data.backup.BackupManager
import io.github.alissonjr98.mklist.data.backup.BackupResult
import io.github.alissonjr98.mklist.data.backup.RestoreSummary
import io.github.alissonjr98.mklist.domain.model.AppLanguage
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.domain.model.UserPreferences
import io.github.alissonjr98.mklist.domain.repository.UserPreferencesRepository
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.domain.updater.UpdateChannel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val updateChannel: UpdateChannel = UpdateChannel.GITHUB_RELEASES,
    val supportsManualUpdateCheck: Boolean = false,
    val isBackupBusy: Boolean = false
)

sealed interface SettingsUiEvent {
    data class BackupReadyToSave(val jsonContent: String) : SettingsUiEvent
    data object BackupExported : SettingsUiEvent
    data class BackupRestored(val summary: RestoreSummary) : SettingsUiEvent
    data class BackupFailed(val error: BackupError) : SettingsUiEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val backupManager: BackupManager,
    private val appUpdater: AppUpdater
) : ViewModel() {

    private val isBackupBusy = MutableStateFlow(false)
    private val _events = Channel<SettingsUiEvent>(Channel.BUFFERED)
    val events: Flow<SettingsUiEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferences,
        isBackupBusy
    ) { prefs, busy ->
        SettingsUiState(
            preferences = prefs,
            updateChannel = appUpdater.channel,
            supportsManualUpdateCheck = appUpdater.supportsManualCheck,
            isBackupBusy = busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            updateChannel = appUpdater.channel,
            supportsManualUpdateCheck = appUpdater.supportsManualCheck
        )
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setDynamicColorsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDynamicColorsEnabled(enabled)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun setGroupByCategory(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setGroupByCategory(enabled)
        }
    }

    fun prepareExportJson() {
        viewModelScope.launch {
            isBackupBusy.value = true
            when (val result = backupManager.exportToJson()) {
                is BackupResult.Success -> _events.send(SettingsUiEvent.BackupReadyToSave(result.data))
                is BackupResult.Failure -> _events.send(SettingsUiEvent.BackupFailed(result.error))
            }
            isBackupBusy.value = false
        }
    }

    fun notifyExportCompleted(success: Boolean, cause: Throwable? = null) {
        viewModelScope.launch {
            if (success) {
                _events.send(SettingsUiEvent.BackupExported)
            } else {
                _events.send(SettingsUiEvent.BackupFailed(BackupError.IoError(cause)))
            }
        }
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            isBackupBusy.value = true
            when (val result = backupManager.importFromJson(rawJson)) {
                is BackupResult.Success -> _events.send(SettingsUiEvent.BackupRestored(result.data))
                is BackupResult.Failure -> _events.send(SettingsUiEvent.BackupFailed(result.error))
            }
            isBackupBusy.value = false
        }
    }
}
