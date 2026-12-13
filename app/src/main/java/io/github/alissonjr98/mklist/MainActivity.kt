package io.github.alissonjr98.mklist

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.ui.AppViewModel
import io.github.alissonjr98.mklist.ui.navigation.MKListNavGraph
import io.github.alissonjr98.mklist.ui.theme.MKListTheme

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
                        onCompleteOnboarding = { appViewModel.completeOnboarding() }
                    )
                } else {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
