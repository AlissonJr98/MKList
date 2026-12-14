package io.github.alissonjr98.mklist.ui.listdetail

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.usecase.FormatShareListTextUseCase
import io.github.alissonjr98.mklist.domain.usecase.ListTotals
import io.github.alissonjr98.mklist.ui.account.AccountAuthDialog
import io.github.alissonjr98.mklist.ui.components.EmptyState
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.accentColor
import io.github.alissonjr98.mklist.ui.components.icon
import io.github.alissonjr98.mklist.ui.components.labelRes
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.lists.ListNameDialog
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: ListDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val coupleActionBusy by viewModel.coupleActionBusy.collectAsStateWithLifecycle()
    val coupleActionError by viewModel.coupleActionError.collectAsStateWithLifecycle()
    val isLookingUpBarcode by viewModel.isLookingUpBarcode.collectAsStateWithLifecycle()
    val scannedProductPrompt by viewModel.scannedProductPrompt.collectAsStateWithLifecycle()
    val priceTimelineState by viewModel.priceTimelineState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val darkTheme = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()

    // Modo "Nao apagar a tela" enquanto o usuario esta no corredor do mercado
    DisposableEffect(uiState.keepScreenOn) {
        val window = context.findActivity()?.window
        if (uiState.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var isReorderMode by rememberSaveable { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var showCatalogSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ShoppingItem?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showClearCheckedDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showDiscountDialog by remember { mutableStateOf(false) }
    var showBarcodeScanner by remember { mutableStateOf(false) }
    var showUnitCalculator by remember { mutableStateOf(false) }
    var showSmartImportDialog by remember { mutableStateOf(false) }
    var launchVoiceImmediately by remember { mutableStateOf(false) }
    var showCompletedDialog by remember { mutableStateOf(false) }
    var showCoupleDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    val existingNormalizedNames = remember(uiState.allItems) {
        uiState.allItems.map { TextNormalizer.normalizeItemName(it.name) }.toSet()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                ListDetailUiEvent.ItemSaved -> {
                    showEditorSheet = false
                    editingItem = null
                }
                is ListDetailUiEvent.QuickItemAdded -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = resources.getString(R.string.catalog_snackbar_added, event.itemName),
                        duration = SnackbarDuration.Short
                    )
                }
                is ListDetailUiEvent.BatchItemsImported -> {
                    snackbarHostState.showSnackbar(
                        message = resources.getString(R.string.smart_import_snackbar, event.count),
                        duration = SnackbarDuration.Short
                    )
                }
                ListDetailUiEvent.ShoppingListCompleted -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showCompletedDialog = true
                }
                is ListDetailUiEvent.ItemCheckedChanged -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val message = resources.getString(
                        if (event.newChecked) R.string.detail_snackbar_item_checked
                        else R.string.detail_snackbar_item_unchecked,
                        event.item.name
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = message,
                        actionLabel = resources.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoToggleItemChecked(event.item.id, !event.newChecked)
                    }
                }
                is ListDetailUiEvent.ItemDeleted -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = resources.getString(R.string.detail_snackbar_item_deleted, event.deletedItem.name),
                        actionLabel = resources.getString(R.string.action_undo),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteItem(event.deletedItem)
                    }
                }
                is ListDetailUiEvent.CheckedItemsCleared -> {
                    if (event.clearedCount > 0) {
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.detail_snackbar_cleared, event.clearedCount)
                        )
                    }
                }
                is ListDetailUiEvent.ReminderScheduled -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(
                            R.string.reminder_snackbar_scheduled,
                            Formatters.formatDateTime(event.triggerAtEpochMs)
                        )
                    )
                }
                ListDetailUiEvent.ReminderCancelled -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.reminder_snackbar_cancelled)
                    )
                }
                is ListDetailUiEvent.BudgetNearLimit -> {
                    snackbarHostState.showSnackbar(
                        message = resources.getString(
                            R.string.budget_alert_near_limit,
                            event.percentUsed,
                            Formatters.formatCurrencyCents(event.remainingCents)
                        ),
                        duration = SnackbarDuration.Long
                    )
                }
                is ListDetailUiEvent.BudgetExceeded -> {
                    snackbarHostState.showSnackbar(
                        message = resources.getString(
                            R.string.budget_alert_exceeded,
                            Formatters.formatCurrencyCents(event.exceededByCents)
                        ),
                        duration = SnackbarDuration.Long
                    )
                }
                is ListDetailUiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.error.toLocalizedMessage(resources))
                }
            }
        }
    }

    fun shareList() {
        val shareText = viewModel.buildShareText(
            FormatShareListTextUseCase.Labels(
                checkedSectionTitle = resources.getString(R.string.detail_checked_section_plain),
                estimatedTotalLabel = resources.getString(R.string.detail_estimated_total),
                checkedTotalLabel = resources.getString(R.string.detail_checked_total),
                categoryLabel = { resources.getString(it.labelRes) },
                unitLabel = { resources.getString(it.shortLabelRes) },
                formatQuantity = { Formatters.formatQuantity(it) },
                formatCurrency = { Formatters.formatCurrencyCents(it) }
            )
        ) ?: return

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, uiState.list?.name.orEmpty())
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(sendIntent, resources.getString(R.string.detail_share))
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.list?.name ?: stringResource(R.string.app_name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (isReorderMode) {
                        TextButton(onClick = { isReorderMode = false }) {
                            Text(stringResource(R.string.detail_reorder_done))
                        }
                    } else {
                        IconButton(onClick = { showBarcodeScanner = true }) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = stringResource(R.string.barcode_scan_cd)
                            )
                        }
                        IconButton(onClick = { showCatalogSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = stringResource(R.string.catalog_open_cd)
                            )
                        }
                        IconButton(
                            onClick = {
                                showSearchBar = !showSearchBar
                                if (!showSearchBar) viewModel.onSearchQueryChange("")
                            }
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.detail_search_toggle)
                            )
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
                                    text = { Text(stringResource(R.string.couple_mode_menu_item)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        if (currentUser == null) {
                                            showAccountDialog = true
                                        } else {
                                            showCoupleDialog = true
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.budget_menu_item)) },
                                    leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showBudgetDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.discount_menu_item)) },
                                    leadingIcon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showDiscountDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.smart_import_menu_item)) },
                                    leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        launchVoiceImmediately = false
                                        showSmartImportDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (uiState.keepScreenOn) R.string.keep_screen_on_disable
                                                else R.string.keep_screen_on_enable
                                            )
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.LightMode,
                                            contentDescription = null,
                                            tint = if (uiState.keepScreenOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.toggleKeepScreenOn()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.unit_calc_menu_item)) },
                                    leadingIcon = { Icon(Icons.Rounded.Balance, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showUnitCalculator = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(
                                                if (uiState.groupByCategory) R.string.detail_ungroup
                                                else R.string.detail_group_by_category
                                            )
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (uiState.groupByCategory) Icons.Rounded.ViewAgenda else Icons.Rounded.Category,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.toggleGroupByCategory()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.detail_reorder_mode)) },
                                    leadingIcon = { Icon(Icons.Rounded.SwapVert, contentDescription = null) },
                                    enabled = uiState.uncheckedItems.size > 1,
                                    onClick = {
                                        menuExpanded = false
                                        showSearchBar = false
                                        viewModel.onSearchQueryChange("")
                                        isReorderMode = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.reminder_menu_item)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (uiState.list?.reminderAtEpochMs != null) {
                                                Icons.Rounded.NotificationsActive
                                            } else {
                                                Icons.Rounded.NotificationsNone
                                            },
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        showReminderDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.detail_share)) },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    enabled = uiState.allItems.isNotEmpty(),
                                    onClick = {
                                        menuExpanded = false
                                        shareList()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.detail_clear_checked)) },
                                    leadingIcon = { Icon(Icons.Rounded.DoneAll, contentDescription = null) },
                                    enabled = uiState.totals.checkedItemsCount > 0,
                                    onClick = {
                                        menuExpanded = false
                                        showClearCheckedDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_rename)) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        showRenameDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!uiState.isLoading && !uiState.notFound && uiState.allItems.isNotEmpty()) {
                TotalsBottomBar(
                    totals = uiState.totals,
                    discountCents = uiState.discountCents,
                    onDiscountClick = { showDiscountDialog = true }
                )
            }
        },
        floatingActionButton = {
            if (!uiState.isLoading && !uiState.notFound && !isReorderMode) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = { showBarcodeScanner = true },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = stringResource(R.string.barcode_scan_cd)
                        )
                    }
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingItem = null
                            showEditorSheet = true
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text(stringResource(R.string.detail_add_item)) }
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = showSearchBar) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.onSearchQueryChange(it) },
                    placeholder = { Text(stringResource(R.string.detail_search_hint)) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_clear)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            if (!uiState.isLoading && !uiState.notFound && !isReorderMode) {
                uiState.list?.takeIf { it.isShared }?.let { sharedList ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clickable {
                                if (currentUser == null) showAccountDialog = true else showCoupleDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(
                                    R.string.couple_mode_live_banner,
                                    sharedList.membersSummary.ifBlank { stringResource(R.string.couple_mode_title) }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            sharedList.inviteCode?.let { code ->
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
                BudgetSummaryCard(
                    budgetCents = uiState.budgetCents,
                    spentCents = uiState.budgetSpentCents,
                    remainingCents = uiState.budgetRemainingCents,
                    usageRatio = uiState.budgetUsageRatio,
                    usesCheckedOnly = uiState.budgetUsesCheckedOnly,
                    onToggleMode = { viewModel.toggleBudgetMode() },
                    onEditBudget = { showBudgetDialog = true }
                )
            }

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.notFound -> {
                    EmptyState(
                        icon = Icons.Rounded.ShoppingCart,
                        title = stringResource(R.string.detail_list_not_found),
                        subtitle = "",
                        actionLabel = stringResource(R.string.action_back),
                        onActionClick = onNavigateBack
                    )
                }
                uiState.allItems.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Rounded.ShoppingCart,
                        title = stringResource(R.string.detail_empty_title),
                        subtitle = stringResource(R.string.detail_empty_subtitle),
                        actionLabel = stringResource(R.string.catalog_open_button),
                        onActionClick = { showCatalogSheet = true }
                    )
                }
                uiState.uncheckedItems.isEmpty() && uiState.checkedItems.isEmpty() -> {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.detail_search_empty_title),
                        subtitle = stringResource(R.string.detail_search_empty_subtitle),
                        actionLabel = stringResource(R.string.action_clear),
                        onActionClick = { viewModel.onSearchQueryChange("") }
                    )
                }
                isReorderMode -> {
                    ReorderableItemsList(
                        items = uiState.uncheckedItems,
                        darkTheme = darkTheme,
                        onCommitOrder = { orderedIds -> viewModel.reorderItems(orderedIds) }
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.groupByCategory) {
                            uiState.groupedUnchecked.forEach { section ->
                                item(
                                    key = "header_${section.category.storageKey}",
                                    contentType = "category_header"
                                ) {
                                    CategorySectionHeader(
                                        category = section.category,
                                        count = section.items.size,
                                        darkTheme = darkTheme
                                    )
                                }
                                items(
                                    items = section.items,
                                    key = { "item_${it.id}" },
                                    contentType = { "shopping_item" }
                                ) { item ->
                                    SwipeableShoppingItemRow(
                                        item = item,
                                        darkTheme = darkTheme,
                                        onToggleChecked = { viewModel.toggleItemChecked(item) },
                                        onAdjustQuantity = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                        onEdit = {
                                            editingItem = item
                                            showEditorSheet = true
                                        },
                                        onDelete = { viewModel.deleteItem(item) }
                                    )
                                }
                            }
                        } else {
                            items(
                                items = uiState.uncheckedItems,
                                key = { "item_${it.id}" },
                                contentType = { "shopping_item" }
                            ) { item ->
                                SwipeableShoppingItemRow(
                                    item = item,
                                    darkTheme = darkTheme,
                                    onToggleChecked = { viewModel.toggleItemChecked(item) },
                                    onAdjustQuantity = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                    onEdit = {
                                        editingItem = item
                                        showEditorSheet = true
                                    },
                                    onDelete = { viewModel.deleteItem(item) }
                                )
                            }
                        }

                        if (uiState.checkedItems.isNotEmpty()) {
                            item(key = "header_checked", contentType = "checked_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.detail_checked_section,
                                            uiState.checkedItems.size
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    TextButton(onClick = { showClearCheckedDialog = true }) {
                                        Text(text = stringResource(R.string.detail_clear_checked))
                                    }
                                }
                            }
                            items(
                                items = uiState.checkedItems,
                                key = { "checked_${it.id}" },
                                contentType = { "checked_item" }
                            ) { item ->
                                SwipeableShoppingItemRow(
                                    item = item,
                                    darkTheme = darkTheme,
                                    onToggleChecked = { viewModel.toggleItemChecked(item) },
                                    onAdjustQuantity = { delta -> viewModel.adjustItemQuantity(item, delta) },
                                    onEdit = {
                                        editingItem = item
                                        showEditorSheet = true
                                    },
                                    onDelete = { viewModel.deleteItem(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBarcodeScanner) {
        BarcodeScannerDialog(
            onBarcodeDetected = { code ->
                showBarcodeScanner = false
                viewModel.onBarcodeScanned(code)
            },
            onDismiss = { showBarcodeScanner = false }
        )
    }

    if (isLookingUpBarcode) {
        BarcodeLookupLoadingDialog(
            onDismiss = { viewModel.dismissBarcodeLookup() }
        )
    }

    scannedProductPrompt?.let { prompt ->
        ScannedProductDialog(
            prompt = prompt,
            onDismiss = { viewModel.dismissBarcodeLookup() },
            onConfirm = { name, qty, unit, category, priceCents, photoPath, markAsChecked, scanNext ->
                viewModel.confirmScannedProduct(
                    name = name,
                    quantity = qty,
                    unit = unit,
                    category = category,
                    priceCents = priceCents,
                    photoPath = photoPath,
                    markAsChecked = markAsChecked
                )
                if (scanNext) {
                    showBarcodeScanner = true
                }
            }
        )
    }

    if (showSmartImportDialog) {
        PasteOrVoiceImportDialog(
            initialLaunchVoice = launchVoiceImmediately,
            onImportItems = { items ->
                viewModel.importParsedItems(items)
                showSmartImportDialog = false
            },
            onDismiss = { showSmartImportDialog = false }
        )
    }

    if (showDiscountDialog) {
        DiscountEditorDialog(
            currentDiscountCents = uiState.discountCents,
            referenceTotalCents = uiState.totals.estimatedTotalCents,
            onSaveDiscount = { cents ->
                viewModel.updateDiscount(cents)
                showDiscountDialog = false
            },
            onDismiss = { showDiscountDialog = false }
        )
    }

    if (showCompletedDialog && uiState.list != null) {
        ShoppingCompletedDialog(
            listName = uiState.list!!.name,
            itemsCount = uiState.totals.checkedItemsCount,
            finalSpentCents = uiState.netCheckedTotalCents,
            discountCents = uiState.discountCents,
            budgetCents = uiState.budgetCents,
            onFinishAndSaveHistory = {
                viewModel.clearCheckedItems()
                showCompletedDialog = false
            },
            onKeepInList = { showCompletedDialog = false }
        )
    }

    priceTimelineState?.let { timeline ->
        ProductPriceTimelineDialog(
            productName = timeline.productName,
            records = timeline.records,
            onDismiss = { viewModel.dismissPriceTimeline() }
        )
    }

    if (showCoupleDialog && uiState.list != null) {
        CoupleModeShareDialog(
            listName = uiState.list!!.name,
            inviteCode = uiState.list!!.inviteCode,
            membersSummary = uiState.list!!.membersSummary,
            isLoading = coupleActionBusy,
            errorMessage = coupleActionError,
            onActivateCoupleMode = {
                viewModel.activateCoupleMode(resources.getString(R.string.couple_mode_error))
            },
            onDismiss = { showCoupleDialog = false }
        )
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

    if (showUnitCalculator) {
        UnitPriceCalculatorDialog(
            onDismiss = { showUnitCalculator = false }
        )
    }

    if (showEditorSheet) {
        ItemEditorBottomSheet(
            editingItem = editingItem,
            suggestions = uiState.autocompleteSuggestions,
            catalogSuggestions = uiState.catalogSuggestions,
            priceComparison = uiState.editorPriceComparison,
            onViewPriceTimeline = { productName -> viewModel.openPriceTimeline(productName) },
            onNameQueryChange = { viewModel.onAutocompleteQueryChange(it) },
            onDismiss = {
                showEditorSheet = false
                editingItem = null
                viewModel.onAutocompleteQueryChange("")
            },
            onSave = { itemId, name, qty, unit, category, priceCents, note, photoPath, isChecked, sortOrder ->
                viewModel.saveItem(
                    itemId = itemId,
                    rawName = name,
                    quantity = qty,
                    unit = unit,
                    category = category,
                    estimatedPriceCents = priceCents,
                    rawNote = note,
                    photoPath = photoPath,
                    isChecked = isChecked,
                    sortOrder = sortOrder
                )
            }
        )
    }

    if (showCatalogSheet) {
        CatalogQuickAddBottomSheet(
            existingItemNormalizedNames = existingNormalizedNames,
            favoriteIds = uiState.favoriteCatalogIds,
            restockSuggestions = uiState.restockSuggestions,
            onToggleFavorite = { viewModel.toggleFavoriteCatalogId(it) },
            onSelectRestockItem = { entry -> viewModel.quickAddFromRestock(entry) },
            onSelectProduct = { product, localizedName ->
                viewModel.quickAddFromCatalog(product, localizedName)
            },
            onDismiss = { showCatalogSheet = false }
        )
    }

    uiState.pendingPricePopup?.let { popup ->
        PriceComparisonPopupDialog(
            popup = popup,
            onConfirm = { newPriceCents ->
                viewModel.confirmQuickAddWithPrice(newPriceCents)
            },
            onDismiss = { viewModel.dismissPricePopup() }
        )
    }

    if (showBudgetDialog) {
        BudgetEditorDialog(
            currentBudgetCents = uiState.budgetCents,
            onSave = { newBudget ->
                viewModel.updateBudget(newBudget)
                showBudgetDialog = false
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    if (showRenameDialog && uiState.list != null) {
        ListNameDialog(
            title = stringResource(R.string.lists_rename_title),
            initialValue = uiState.list!!.name,
            confirmLabel = stringResource(R.string.action_save),
            onDismiss = { showRenameDialog = false },
            onConfirm = { newName ->
                viewModel.renameList(newName)
                showRenameDialog = false
            }
        )
    }

    if (showClearCheckedDialog) {
        AlertDialog(
            onDismissRequest = { showClearCheckedDialog = false },
            title = { Text(stringResource(R.string.detail_clear_checked_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.detail_clear_checked_message,
                        uiState.totals.checkedItemsCount
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearCheckedItems()
                        showClearCheckedDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCheckedDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showReminderDialog && uiState.list != null) {
        ReminderDialog(
            currentReminderEpochMs = uiState.list!!.reminderAtEpochMs,
            onSchedule = { epochMs ->
                viewModel.scheduleReminder(epochMs)
                showReminderDialog = false
            },
            onCancelReminder = {
                viewModel.cancelReminder()
                showReminderDialog = false
            },
            onPermissionDenied = {
                showReminderDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.reminder_permission_denied)
                    )
                }
            },
            onDismiss = { showReminderDialog = false }
        )
    }
}

@Composable
private fun CategorySectionHeader(
    category: ItemCategory,
    count: Int,
    darkTheme: Boolean
) {
    val accent = category.accentColor(darkTheme)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { heading() }
            .padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = category.icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "${stringResource(category.labelRes)} ($count)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableShoppingItemRow(
    item: ShoppingItem,
    darkTheme: Boolean,
    onToggleChecked: () -> Unit,
    onAdjustQuantity: (Double) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()

    SwipeToDismissBox(
        state = dismissState,
        onDismiss = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onToggleChecked()
                    scope.launch { dismissState.snapTo(SwipeToDismissBoxValue.Settled) }
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onDelete()
                }
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val alignment = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = alignment
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.detail_swipe_check),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    SwipeToDismissBoxValue.EndToStart -> Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.detail_swipe_delete),
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        }
    ) {
        ShoppingItemCard(
            item = item,
            darkTheme = darkTheme,
            onToggleChecked = onToggleChecked,
            onAdjustQuantity = onAdjustQuantity,
            onEdit = onEdit
        )
    }
}

@Composable
private fun ShoppingItemCard(
    item: ShoppingItem,
    darkTheme: Boolean,
    onToggleChecked: () -> Unit,
    onAdjustQuantity: (Double) -> Unit,
    onEdit: () -> Unit
) {
    val checkCd = stringResource(R.string.detail_checkbox_cd, item.name)
    val subtotal = item.subtotalCents()
    val haptic = LocalHapticFeedback.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .alpha(if (item.isChecked) 0.58f else 1f)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.isChecked,
                onCheckedChange = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleChecked()
                },
                modifier = Modifier.semantics { contentDescription = checkCd }
            )

            ItemThumbnail(
                itemName = item.name,
                category = item.category,
                photoPath = item.photoPath,
                darkTheme = darkTheme,
                size = 42.dp
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${Formatters.formatQuantity(item.quantity)} ${stringResource(item.unit.shortLabelRes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (subtotal != null) {
                        Text(
                            text = "• ${Formatters.formatCurrencyCents(subtotal)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (item.note.isNotBlank()) {
                    Text(
                        text = item.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val authorBadge = when {
                    item.isChecked && !item.checkedByName.isNullOrBlank() ->
                        stringResource(R.string.couple_item_checked_by, item.checkedByName)
                    !item.addedByName.isNullOrBlank() ->
                        stringResource(R.string.couple_item_added_by, item.addedByName)
                    else -> null
                }
                if (authorBadge != null) {
                    Text(
                        text = authorBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Steppers rapidos - / + direto no card (para ajustar quantidade no corredor sem abrir editor!)
            if (!item.isChecked) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustQuantity(-1.0)
                        },
                        enabled = item.quantity > 1.0,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.item_editor_decrease_qty),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAdjustQuantity(1.0)
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.item_editor_increase_qty),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalsBottomBar(
    totals: ListTotals,
    discountCents: Long = 0L,
    onDiscountClick: () -> Unit = {}
) {
    val netEstimated = (totals.estimatedTotalCents - discountCents).coerceAtLeast(0L)
    val netChecked = (totals.checkedTotalCents - discountCents).coerceAtLeast(0L)

    Surface(
        tonalElevation = 4.dp,
        shadowElevation = 4.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider()
            if (discountCents > 0L) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onDiscountClick)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.discount_applied_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Text(
                        text = "- ${Formatters.formatCurrencyCents(discountCents)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.detail_estimated_total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatCurrencyCents(netEstimated),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${stringResource(R.string.detail_checked_total)} (${totals.checkedItemsCount}/${totals.totalItemsCount})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatCurrencyCents(netChecked),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
