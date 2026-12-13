package io.github.alissonjr98.mklist

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.alissonjr98.mklist.data.reminder.ReminderNotificationHelper
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.domain.updater.AppUpdater
import io.github.alissonjr98.mklist.ui.AppViewModel
import io.github.alissonjr98.mklist.ui.navigation.MKListNavGraph
import io.github.alissonjr98.mklist.ui.theme.MKListTheme
import io.github.alissonjr98.mklist.ui.updater.SettingsUpdateSection
import io.github.alissonjr98.mklist.ui.updater.UpdateDialogHost
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appUpdater: AppUpdater

    private val pendingOpenListId = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractNotificationListId(intent)
        enableEdgeToEdge()
        appUpdater.onAppStarted(this)
        setContent {
            val appViewModel: AppViewModel = hiltViewModel()
            val appState by appViewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (appState.preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            MKListTheme(
                darkTheme = darkTheme,
                dynamicColor = appState.preferences.dynamicColorsEnabled
            ) {
                if (appState.isReady) {
                    MKListNavGraph(
                        onboardingCompleted = appState.preferences.onboardingCompleted,
                        onCompleteOnboarding = { appViewModel.completeOnboarding() },
                        initialListIdToOpen = pendingOpenListId.value,
                        onConsumedInitialListId = { pendingOpenListId.value = null },
                        settingsUpdateSection = { SettingsUpdateSection(updater = appUpdater) }
                    )
                    UpdateDialogHost(updater = appUpdater, activity = this)
                } else {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractNotificationListId(intent)
    }

    private fun extractNotificationListId(intent: Intent?) {
        val listId = intent?.getLongExtra(ReminderNotificationHelper.EXTRA_LIST_ID, -1L) ?: -1L
        if (listId > 0L) {
            pendingOpenListId.value = listId
        }
    }
}
