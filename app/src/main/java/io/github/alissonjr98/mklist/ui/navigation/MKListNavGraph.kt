package io.github.alissonjr98.mklist.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.alissonjr98.mklist.ui.history.HistoryScreen
import io.github.alissonjr98.mklist.ui.listdetail.ListDetailScreen
import io.github.alissonjr98.mklist.ui.lists.ListsScreen
import io.github.alissonjr98.mklist.ui.onboarding.OnboardingScreen
import io.github.alissonjr98.mklist.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

@Serializable
data object ListsRoute

@Serializable
data class ListDetailRoute(val listId: Long)

@Serializable
data object HistoryRoute

@Serializable
data object SettingsRoute

@Composable
fun MKListNavGraph(
    onboardingCompleted: Boolean,
    onCompleteOnboarding: () -> Unit,
    initialListIdToOpen: Long? = null,
    onConsumedInitialListId: () -> Unit = {},
    settingsUpdateSection: @Composable () -> Unit = {}
) {
    val navController = rememberNavController()
    val startDestination: Any = if (onboardingCompleted) ListsRoute else OnboardingRoute

    LaunchedEffect(initialListIdToOpen, onboardingCompleted) {
        if (onboardingCompleted && initialListIdToOpen != null && initialListIdToOpen > 0L) {
            navController.navigate(ListDetailRoute(initialListIdToOpen))
            onConsumedInitialListId()
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable<OnboardingRoute> {
            OnboardingScreen(
                onFinish = {
                    onCompleteOnboarding()
                    navController.navigate(ListsRoute) {
                        popUpTo(OnboardingRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<ListsRoute> {
            ListsScreen(
                onOpenList = { listId ->
                    navController.navigate(ListDetailRoute(listId))
                },
                onOpenHistory = {
                    navController.navigate(HistoryRoute)
                },
                onOpenSettings = {
                    navController.navigate(SettingsRoute)
                }
            )
        }

        composable<ListDetailRoute> {
            ListDetailScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<HistoryRoute> {
            HistoryScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenList = { listId ->
                    navController.navigate(ListDetailRoute(listId))
                }
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                updateSectionSlot = settingsUpdateSection
            )
        }
    }
}
