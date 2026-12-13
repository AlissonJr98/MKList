package io.github.alissonjr98.mklist.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.ui.components.EmptyState
import io.github.alissonjr98.mklist.ui.listdetail.ListDetailScreen
import io.github.alissonjr98.mklist.ui.lists.ListsScreen
import kotlinx.serialization.Serializable

@Serializable
data object ListsRoute

@Serializable
data class ListDetailRoute(val listId: Long)

@Serializable
data object HistoryRoute

@Serializable
data object SettingsRoute

@Composable
fun MKListNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ListsRoute
    ) {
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
            PlaceholderStageScreen(
                title = stringResource(R.string.action_history),
                icon = Icons.Rounded.History,
                message = stringResource(R.string.placeholder_stage6_history),
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable<SettingsRoute> {
            PlaceholderStageScreen(
                title = stringResource(R.string.action_settings),
                icon = Icons.Rounded.Settings,
                message = stringResource(R.string.placeholder_stage7_settings),
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaceholderStageScreen(
    title: String,
    icon: ImageVector,
    message: String,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        EmptyState(
            icon = icon,
            title = title,
            subtitle = message,
            modifier = Modifier.padding(innerPadding)
        )
    }
}
