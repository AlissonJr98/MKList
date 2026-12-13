package io.github.alissonjr98.mklist.ui.history

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.ui.components.EmptyState
import io.github.alissonjr98.mklist.ui.components.Formatters
import io.github.alissonjr98.mklist.ui.components.ItemThumbnail
import io.github.alissonjr98.mklist.ui.components.accentColor
import io.github.alissonjr98.mklist.ui.components.icon
import io.github.alissonjr98.mklist.ui.components.labelRes
import io.github.alissonjr98.mklist.ui.components.shortLabelRes
import io.github.alissonjr98.mklist.ui.components.toLocalizedMessage
import io.github.alissonjr98.mklist.ui.listdetail.ProductPriceTimelineDialog
import io.github.alissonjr98.mklist.ui.lists.ListNameDialog
import io.github.alissonjr98.mklist.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit,
    onOpenList: (Long) -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timelineState by viewModel.timelineState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val darkTheme = LocalIsDarkTheme.current

    var purchaseToRecreate by remember { mutableStateOf<PurchaseRecord?>(null) }
    var purchaseToDelete by remember { mutableStateOf<PurchaseRecord?>(null) }
    var frequentItemToChooseList by remember { mutableStateOf<ItemHistoryEntry?>(null) }
    var showClearFrequentDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HistoryUiEvent.ItemAddedToList -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.history_snackbar_item_added, event.itemName)
                    )
                }
                is HistoryUiEvent.ListRecreated -> onOpenList(event.newListId)
                HistoryUiEvent.HistoryCleared -> {
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.history_snackbar_cleared)
                    )
                }
                is HistoryUiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.error.toLocalizedMessage(resources))
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.action_history)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back)
                        )
                    }
                },
                actions = {
                    if (uiState.selectedTab == HistoryTab.FREQUENT && uiState.frequentItems.isNotEmpty()) {
                        IconButton(onClick = { showClearFrequentDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.history_clear_frequent)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
                Tab(
                    selected = uiState.selectedTab == HistoryTab.PURCHASES,
                    onClick = { viewModel.selectTab(HistoryTab.PURCHASES) },
                    text = { Text(stringResource(R.string.history_tab_purchases)) }
                )
                Tab(
                    selected = uiState.selectedTab == HistoryTab.FREQUENT,
                    onClick = { viewModel.selectTab(HistoryTab.FREQUENT) },
                    text = { Text(stringResource(R.string.history_tab_frequent)) }
                )
                Tab(
                    selected = uiState.selectedTab == HistoryTab.ANALYTICS,
                    onClick = { viewModel.selectTab(HistoryTab.ANALYTICS) },
                    text = { Text(stringResource(R.string.history_tab_analytics)) }
                )
            }

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.selectedTab == HistoryTab.PURCHASES -> {
                    if (uiState.purchases.isEmpty()) {
                        EmptyState(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            title = stringResource(R.string.history_empty_purchases_title),
                            subtitle = stringResource(R.string.history_empty_purchases_subtitle)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.purchases,
                                key = { "purchase_${it.id}" }
                            ) { record ->
                                PurchaseRecordCard(
                                    record = record,
                                    onRecreate = { purchaseToRecreate = record },
                                    onDelete = { purchaseToDelete = record }
                                )
                            }
                        }
                    }
                }
                uiState.selectedTab == HistoryTab.ANALYTICS -> {
                    SpendingAnalyticsTab(
                        summary = uiState.analytics,
                        onOpenProductTimeline = { productName ->
                            viewModel.openProductTimeline(productName)
                        }
                    )
                }
                else -> {
                    if (uiState.frequentItems.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.Star,
                            title = stringResource(R.string.history_empty_frequent_title),
                            subtitle = stringResource(R.string.history_empty_frequent_subtitle)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = uiState.frequentItems,
                                key = { "freq_${it.id}" }
                            ) { entry ->
                                FrequentItemCard(
                                    entry = entry,
                                    darkTheme = darkTheme,
                                    onCardClick = { viewModel.openProductTimeline(entry.displayName) },
                                    onAddClick = {
                                        when (uiState.activeLists.size) {
                                            0 -> scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    resources.getString(R.string.history_no_active_list)
                                                )
                                            }
                                            1 -> viewModel.addFrequentItemToList(
                                                entry = entry,
                                                targetListId = uiState.activeLists.first().list.id
                                            )
                                            else -> frequentItemToChooseList = entry
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    purchaseToRecreate?.let { record ->
        ListNameDialog(
            title = stringResource(R.string.history_recreate_dialog_title),
            initialValue = record.listName.take(InputValidators.MAX_LIST_NAME_LENGTH),
            confirmLabel = stringResource(R.string.history_recreate_list),
            onDismiss = { purchaseToRecreate = null },
            onConfirm = { newName ->
                viewModel.recreateListFromPurchase(record, newName)
                purchaseToRecreate = null
            }
        )
    }

    purchaseToDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { purchaseToDelete = null },
            title = { Text(stringResource(R.string.history_delete_purchase_title)) },
            text = { Text(stringResource(R.string.history_delete_purchase_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePurchaseRecord(record.id)
                        purchaseToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { purchaseToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    frequentItemToChooseList?.let { entry ->
        AlertDialog(
            onDismissRequest = { frequentItemToChooseList = null },
            title = { Text(stringResource(R.string.history_choose_list_title)) },
            text = {
                Column {
                    uiState.activeLists.forEach { summary ->
                        ListItem(
                            headlineContent = { Text(summary.list.name) },
                            supportingContent = {
                                Text(
                                    stringResource(
                                        R.string.lists_items_progress,
                                        summary.checkedItemsCount,
                                        summary.totalItemsCount
                                    )
                                )
                            },
                            modifier = Modifier.clickable {
                                viewModel.addFrequentItemToList(entry, summary.list.id)
                                frequentItemToChooseList = null
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { frequentItemToChooseList = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    timelineState?.let { (productName, records) ->
        ProductPriceTimelineDialog(
            productName = productName,
            records = records,
            onDismiss = { viewModel.dismissProductTimeline() }
        )
    }

    if (showClearFrequentDialog) {
        AlertDialog(
            onDismissRequest = { showClearFrequentDialog = false },
            title = { Text(stringResource(R.string.history_clear_frequent_title)) },
            text = { Text(stringResource(R.string.history_clear_frequent_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearFrequentHistory()
                        showClearFrequentDialog = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearFrequentDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PurchaseRecordCard(
    record: PurchaseRecord,
    onRecreate: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by rememberSaveable(record.id) { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.listName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatDateTime(record.purchasedAtEpochMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.history_purchase_items_count, record.totalItemsCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (record.totalSpentCents > 0L) {
                            Text(
                                text = "• ${Formatters.formatCurrencyCents(record.totalSpentCents)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    record.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.name} (${Formatters.formatQuantity(item.quantity)} ${stringResource(item.unit.shortLabelRes)})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            item.priceCents?.let { price ->
                                Text(
                                    text = Formatters.formatCurrencyCents(price),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.action_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = onRecreate) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.history_recreate_list))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequentItemCard(
    entry: ItemHistoryEntry,
    darkTheme: Boolean,
    onCardClick: () -> Unit,
    onAddClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ItemThumbnail(
                itemName = entry.displayName,
                category = entry.lastCategory,
                photoPath = entry.photoPath,
                darkTheme = darkTheme,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.history_usage_count, entry.usageCount) +
                            stringResource(entry.lastCategory.labelRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    entry.lastPriceCents?.let { price ->
                        Text(
                            text = "• ${Formatters.formatCurrencyCents(price)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            FilledTonalIconButton(
                onClick = onAddClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.history_add_to_list)
                )
            }
        }
    }
}
