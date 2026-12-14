package io.github.alissonjr98.mklist.ui.lists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.account.AccountAuthDialog
import io.github.alissonjr98.mklist.ui.components.EmptyState
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.listdetail.JoinCoupleListDialog
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenDark
import io.github.alissonjr98.mklist.ui.theme.SuccessGreenLight
import io.github.alissonjr98.mklist.ui.theme.WarningAmberDark
import io.github.alissonjr98.mklist.ui.theme.WarningAmberLight

private sealed interface ListDialogState {
    data object Create : ListDialogState
    data class Rename(val list: ShoppingList) : ListDialogState
    data class Duplicate(val list: ShoppingList) : ListDialogState
    data class ConfirmDelete(val list: ShoppingList) : ListDialogState
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListsScreen(
    onOpenList: (Long) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: ListsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val joinCoupleBusy by viewModel.joinCoupleBusy.collectAsStateWithLifecycle()
    val joinCoupleError by viewModel.joinCoupleError.collectAsStateWithLifecycle()
    val recentSupermarkets by viewModel.recentSupermarkets.collectAsStateWithLifecycle()
    val gpsState by viewModel.gpsState.collectAsStateWithLifecycle()
    val previousListForMarket by viewModel.previousListForMarket.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    var activeDialog by remember { mutableStateOf<ListDialogState?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showJoinCoupleDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is ListsUiEvent.ListCreated -> onOpenList(event.listId)
                is ListsUiEvent.ListDuplicated -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.lists_snackbar_duplicated)
                    )
                }
                is ListsUiEvent.ListArchivedChanged -> {
                    val res = if (event.archived) {
                        R.string.lists_snackbar_archived
                    } else {
                        R.string.lists_snackbar_unarchived
                    }
                    snackbarHostState.showSnackbar(resources.getString(res))
                }
                ListsUiEvent.ListDeleted -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.lists_snackbar_deleted)
                    )
                }
                is ListsUiEvent.JoinedSharedList -> {
                    showJoinCoupleDialog = false
                    onOpenList(event.listId)
                }
                is ListsUiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.error.toLocalizedMessage(resources))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                actions = {
                    IconButton(
                        onClick = {
                            if (currentUser == null) {
                                showAccountDialog = true
                            } else {
                                viewModel.clearJoinError()
                                showJoinCoupleDialog = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = stringResource(R.string.couple_join_title)
                        )
                    }
                    IconButton(onClick = { showAccountDialog = true }) {
                        Icon(
                            imageVector = if (currentUser != null) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                            contentDescription = stringResource(R.string.account_sign_in_title),
                            tint = if (currentUser != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.action_history)
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.action_settings)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.selectedTab == ListsTab.ACTIVE) {
                ExtendedFloatingActionButton(
                    onClick = { activeDialog = ListDialogState.Create },
                    icon = { Icon(imageVector = Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(text = stringResource(R.string.lists_new_button)) }
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = uiState.selectedTab.ordinal
            ) {
                Tab(
                    selected = uiState.selectedTab == ListsTab.ACTIVE,
                    onClick = { viewModel.selectTab(ListsTab.ACTIVE) },
                    text = { Text(text = stringResource(R.string.lists_tab_active)) }
                )
                Tab(
                    selected = uiState.selectedTab == ListsTab.ARCHIVED,
                    onClick = { viewModel.selectTab(ListsTab.ARCHIVED) },
                    text = { Text(text = stringResource(R.string.lists_tab_archived)) }
                )
            }

            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                uiState.lists.isEmpty() -> {
                    if (uiState.selectedTab == ListsTab.ACTIVE) {
                        EmptyState(
                            icon = Icons.Rounded.ShoppingBasket,
                            title = stringResource(R.string.lists_empty_active_title),
                            subtitle = stringResource(R.string.lists_empty_active_subtitle),
                            actionLabel = stringResource(R.string.lists_new_button),
                            onActionClick = { activeDialog = ListDialogState.Create }
                        )
                    } else {
                        EmptyState(
                            icon = Icons.Rounded.Archive,
                            title = stringResource(R.string.lists_empty_archived_title),
                            subtitle = stringResource(R.string.lists_empty_archived_subtitle)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.lists,
                            key = { it.list.id }
                        ) { summary ->
                            ShoppingListCard(
                                summary = summary,
                                onClick = { onOpenList(summary.list.id) },
                                onRename = { activeDialog = ListDialogState.Rename(summary.list) },
                                onDuplicate = { activeDialog = ListDialogState.Duplicate(summary.list) },
                                onToggleArchive = {
                                    viewModel.setArchived(summary.list.id, !summary.list.isArchived)
                                },
                                onDelete = { activeDialog = ListDialogState.ConfirmDelete(summary.list) }
                            )
                        }
                    }
                }
            }
        }
    }

    when (val dialog = activeDialog) {
        ListDialogState.Create -> {
            CreateListBottomSheet(
                recentSupermarkets = recentSupermarkets,
                gpsState = gpsState,
                previousListForSelectedMarket = previousListForMarket,
                onSupermarketNameChanged = viewModel::onSupermarketSelectionChanged,
                onRequestGpsSearch = viewModel::searchNearbySupermarkets,
                onDismiss = {
                    viewModel.resetCreateSheetState()
                    activeDialog = null
                },
                onConfirmCreate = { listName, marketName, dateMs, lat, lon, address, copyId ->
                    viewModel.createList(
                        rawName = listName,
                        supermarketName = marketName,
                        shoppingDateEpochMs = dateMs,
                        latitude = lat,
                        longitude = lon,
                        address = address,
                        copyFromListId = copyId
                    )
                    viewModel.resetCreateSheetState()
                    activeDialog = null
                }
            )
        }
        is ListDialogState.Rename -> {
            ListNameDialog(
                title = stringResource(R.string.lists_rename_title),
                initialValue = dialog.list.name,
                confirmLabel = stringResource(R.string.action_save),
                onDismiss = { activeDialog = null },
                onConfirm = { newName ->
                    viewModel.renameList(dialog.list.id, newName)
                    activeDialog = null
                }
            )
        }
        is ListDialogState.Duplicate -> {
            val suggestedName = stringResource(R.string.lists_copy_suffix, dialog.list.name)
            ListNameDialog(
                title = stringResource(R.string.lists_duplicate_title),
                initialValue = suggestedName.take(InputValidators.MAX_LIST_NAME_LENGTH),
                confirmLabel = stringResource(R.string.action_duplicate),
                onDismiss = { activeDialog = null },
                onConfirm = { newName ->
                    viewModel.duplicateList(dialog.list.id, newName)
                    activeDialog = null
                }
            )
        }
        is ListDialogState.ConfirmDelete -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                title = { Text(text = stringResource(R.string.lists_delete_title)) },
                text = {
                    Text(
                        text = stringResource(R.string.lists_delete_message, dialog.list.name)
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteList(dialog.list.id)
                            activeDialog = null
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            )
        }
        null -> Unit
    }

    if (showAccountDialog) {
        AccountAuthDialog(
            currentUser = currentUser,
            isSyncing = isSyncing,
            onSignInEmail = viewModel::signInEmail,
            onSignUpEmail = viewModel::signUpEmail,
            onResetPassword = viewModel::resetPassword,
            onSignInGoogleToken = viewModel::signInGoogleToken,
            onSyncAllNow = viewModel::syncAllListsNow,
            onSignOut = viewModel::signOut,
            onDismiss = { showAccountDialog = false }
        )
    }

    if (showJoinCoupleDialog) {
        JoinCoupleListDialog(
            isLoading = joinCoupleBusy,
            errorMessage = joinCoupleError,
            onJoin = { code ->
                viewModel.joinCoupleList(
                    code = code,
                    invalidCodeMsg = resources.getString(R.string.couple_join_invalid_code),
                    genericErrMsg = resources.getString(R.string.couple_join_error)
                )
            },
            onDismiss = { showJoinCoupleDialog = false }
        )
    }
}

@Composable
private fun ShoppingListCard(
    summary: ShoppingListSummary,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (summary.list.isShared) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = stringResource(R.string.couple_mode_title),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (!summary.list.supermarketName.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = summary.list.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.lists_items_progress,
                                summary.checkedItemsCount,
                                summary.totalItemsCount
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (summary.estimatedTotalCents > 0L) {
                            Text(
                                text = "• ${Formatters.formatCurrencyCents(summary.estimatedTotalCents)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        summary.list.budgetCents?.let { budget ->
                            val ratio = if (budget > 0L) summary.estimatedTotalCents.toFloat() / budget.toFloat() else 0f
                            val dark = LocalIsDarkTheme.current
                            val badgeColor = when {
                                ratio > 1.0f -> MaterialTheme.colorScheme.error
                                ratio >= 0.80f -> if (dark) WarningAmberDark else WarningAmberLight
                                else -> if (dark) SuccessGreenDark else SuccessGreenLight
                            }
                            Text(
                                text = "/ ${Formatters.formatCurrencyCents(budget)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = badgeColor
                            )
                        }
                        if (summary.list.reminderAtEpochMs != null) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = stringResource(R.string.lists_reminder_active),
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_rename)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_duplicate)) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        if (summary.list.isArchived) R.string.action_unarchive
                                        else R.string.action_archive
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (summary.list.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onToggleArchive()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.action_delete),
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            if (summary.totalItemsCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { summary.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp)
                        .height(6.dp)
                        .semantics(mergeDescendants = true) {}
                )
            }
        }
    }
}

@Composable
fun ListNameDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val resources = LocalResources.current
    var text by rememberSaveable(initialValue) { mutableStateOf(initialValue) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        when (val result = InputValidators.validateListName(text)) {
            is AppResult.Success -> onConfirm(result.data)
            is AppResult.Error -> errorMessage = result.error.toLocalizedMessage(resources)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    errorMessage = null
                },
                label = { Text(stringResource(R.string.lists_name_label)) },
                placeholder = { Text(stringResource(R.string.lists_name_placeholder)) },
                singleLine = true,
                isError = errorMessage != null,
                supportingText = errorMessage?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { submit() }) {
                Text(text = confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
