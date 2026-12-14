package io.github.alissonjr98.mklist.ui.listdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alissonjr98.mklist.data.barcode.OpenFoodFactsBarcodeRepository
import io.github.alissonjr98.mklist.domain.analytics.RestockSuggestion
import io.github.alissonjr98.mklist.domain.analytics.SpendingAnalyticsUseCase
import io.github.alissonjr98.mklist.domain.catalog.CatalogProduct
import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.AuthActionResult
import io.github.alissonjr98.mklist.domain.model.AuthUser
import io.github.alissonjr98.mklist.domain.model.BarcodeProduct
import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.model.runDomainAction
import io.github.alissonjr98.mklist.domain.parser.ParsedShoppingItem
import io.github.alissonjr98.mklist.domain.repository.AuthRepository
import io.github.alissonjr98.mklist.domain.repository.BarcodeLookupResult
import io.github.alissonjr98.mklist.domain.repository.BarcodeProductRepository
import io.github.alissonjr98.mklist.domain.repository.CloudSyncRepository
import io.github.alissonjr98.mklist.domain.repository.CoupleInviteResult
import io.github.alissonjr98.mklist.domain.repository.HistoryRepository
import io.github.alissonjr98.mklist.domain.repository.ReminderScheduler
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.UserPreferencesRepository
import io.github.alissonjr98.mklist.domain.usecase.CalculateListTotalsUseCase
import io.github.alissonjr98.mklist.domain.usecase.CategorySection
import io.github.alissonjr98.mklist.domain.usecase.FormatShareListTextUseCase
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import io.github.alissonjr98.mklist.domain.usecase.ListTotals
import io.github.alissonjr98.mklist.domain.usecase.RenameShoppingListUseCase
import io.github.alissonjr98.mklist.domain.usecase.SaveShoppingItemUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max

data class PendingPriceComparisonPopup(
    val itemName: String,
    val category: ItemCategory,
    val unit: ItemUnit,
    val photoPath: String?,
    val comparison: PriceComparison
)

data class PriceTimelineDialogState(
    val productName: String,
    val records: List<PriceHistoryEntry>
)

data class ListDetailUiState(
    val list: ShoppingList? = null,
    val allItems: List<ShoppingItem> = emptyList(),
    val uncheckedItems: List<ShoppingItem> = emptyList(),
    val checkedItems: List<ShoppingItem> = emptyList(),
    val groupedUnchecked: List<CategorySection> = emptyList(),
    val groupByCategory: Boolean = true,
    val keepScreenOn: Boolean = false,
    val favoriteCatalogIds: Set<String> = emptySet(),
    val restockSuggestions: List<RestockSuggestion> = emptyList(),
    val searchQuery: String = "",
    val totals: ListTotals = ListTotals(),
    val budgetUsesCheckedOnly: Boolean = false,
    val autocompleteSuggestions: List<ItemHistoryEntry> = emptyList(),
    val catalogSuggestions: List<CatalogProduct> = emptyList(),
    val editorPriceComparison: PriceComparison? = null,
    val latestPricesByNormalizedName: Map<String, PriceHistoryEntry> = emptyMap(),
    val pendingPricePopup: PendingPriceComparisonPopup? = null,
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val error: DomainError? = null
) {
    val budgetCents: Long?
        get() = list?.budgetCents

    val discountCents: Long
        get() = list?.discountCents ?: 0L

    val netEstimatedTotalCents: Long
        get() = (totals.estimatedTotalCents - discountCents).coerceAtLeast(0L)

    val netCheckedTotalCents: Long
        get() = (totals.checkedTotalCents - discountCents).coerceAtLeast(0L)

    val budgetSpentCents: Long
        get() = if (budgetUsesCheckedOnly) netCheckedTotalCents else netEstimatedTotalCents

    val budgetRemainingCents: Long?
        get() = budgetCents?.let { it - budgetSpentCents }

    val budgetUsageRatio: Float
        get() {
            val budget = budgetCents ?: return 0f
            if (budget <= 0L) return 0f
            return (budgetSpentCents.toFloat() / budget.toFloat()).coerceAtLeast(0f)
        }
}

sealed interface ListDetailUiEvent {
    data object ItemSaved : ListDetailUiEvent
    data class ItemCheckedChanged(val item: ShoppingItem, val newChecked: Boolean) : ListDetailUiEvent
    data class ItemDeleted(val deletedItem: ShoppingItem) : ListDetailUiEvent
    data class CheckedItemsCleared(val clearedCount: Int) : ListDetailUiEvent
    data class ReminderScheduled(val triggerAtEpochMs: Long) : ListDetailUiEvent
    data object ReminderCancelled : ListDetailUiEvent
    data class BudgetNearLimit(val percentUsed: Int, val remainingCents: Long) : ListDetailUiEvent
    data class BudgetExceeded(val exceededByCents: Long) : ListDetailUiEvent
    data class QuickItemAdded(val itemName: String) : ListDetailUiEvent
    data class BatchItemsImported(val count: Int) : ListDetailUiEvent
    data object ShoppingListCompleted : ListDetailUiEvent
    data class ShowError(val error: DomainError) : ListDetailUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shoppingListRepository: ShoppingListRepository,
    private val historyRepository: HistoryRepository,
    private val barcodeProductRepository: BarcodeProductRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val saveShoppingItemUseCase: SaveShoppingItemUseCase,
    private val renameShoppingListUseCase: RenameShoppingListUseCase,
    private val calculateListTotalsUseCase: CalculateListTotalsUseCase,
    private val formatShareListTextUseCase: FormatShareListTextUseCase,
    private val spendingAnalyticsUseCase: SpendingAnalyticsUseCase
) : ViewModel() {

    val listId: Long = savedStateHandle.get<Long>(ARG_LIST_ID) ?: 0L

    val currentUser: StateFlow<AuthUser?> = authRepository.currentUser
    val isSyncing: StateFlow<Boolean> = cloudSyncRepository.isSyncing

    private val _coupleActionBusy = MutableStateFlow(false)
    val coupleActionBusy: StateFlow<Boolean> = _coupleActionBusy.asStateFlow()
    private val _coupleActionError = MutableStateFlow<String?>(null)
    val coupleActionError: StateFlow<String?> = _coupleActionError.asStateFlow()

    init {
        if (listId > 0L) {
            cloudSyncRepository.startObservingListItems(listId)
        }
    }

    override fun onCleared() {
        cloudSyncRepository.stopObservingListItems()
        super.onCleared()
    }

    private val searchQuery = MutableStateFlow("")
    private val autocompleteQuery = MutableStateFlow("")
    private val budgetUsesCheckedOnly = MutableStateFlow(false)
    private val pendingPricePopup = MutableStateFlow<PendingPriceComparisonPopup?>(null)
    private val _isLookingUpBarcode = MutableStateFlow(false)
    val isLookingUpBarcode: StateFlow<Boolean> = _isLookingUpBarcode.asStateFlow()
    private val _scannedProductPrompt = MutableStateFlow<ScannedProductPrompt?>(null)
    val scannedProductPrompt: StateFlow<ScannedProductPrompt?> = _scannedProductPrompt.asStateFlow()
    private val _priceTimelineState = MutableStateFlow<PriceTimelineDialogState?>(null)
    val priceTimelineState: StateFlow<PriceTimelineDialogState?> = _priceTimelineState.asStateFlow()
    private val _events = Channel<ListDetailUiEvent>(Channel.BUFFERED)
    val events: Flow<ListDetailUiEvent> = _events.receiveAsFlow()

    // Evita repetir alertas de orcamento a cada edicao menor
    private var lastAlertedBudgetTier: Int = 0 // 0=ok, 1=near(>=80%), 2=exceeded(>100%)

    private val suggestionsFlow: Flow<List<ItemHistoryEntry>> = autocompleteQuery
        .debounce(150L)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            historyRepository.observeAutocompleteSuggestions(query, limit = 8)
        }
        .onStart { emit(emptyList()) }

    private val editorComparisonFlow: Flow<PriceComparison?> = autocompleteQuery
        .debounce(200L)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            flow {
                emit(historyRepository.getPriceComparison(query))
            }
        }
        .onStart { emit(null) }

    private val coreDataFlow = combine(
        shoppingListRepository.observeListById(listId),
        shoppingListRepository.observeItemsForList(listId),
        userPreferencesRepository.preferences,
        historyRepository.observeAllPriceHistory().onStart { emit(emptyList()) },
        historyRepository.observeFrequentItems(limit = 40).onStart { emit(emptyList()) }
    ) { list, items, prefs, allPrices, frequentItems ->
        val latestMap = LinkedHashMap<String, PriceHistoryEntry>()
        for (p in allPrices) {
            if (!latestMap.containsKey(p.normalizedName)) {
                latestMap[p.normalizedName] = p
            }
        }
        val existingNorm = items.map { TextNormalizer.normalizeItemName(it.name) }.toSet()
        val restock = spendingAnalyticsUseCase.computeRestockSuggestions(
            frequentItems = frequentItems,
            priceHistory = allPrices,
            existingNormalizedNames = existingNorm
        )
        CoreListData(
            list = list,
            allItems = items,
            groupByCategory = prefs.groupByCategory,
            keepScreenOn = prefs.keepScreenOn,
            favoriteCatalogIds = prefs.favoriteCatalogIds,
            restockSuggestions = restock,
            latestPrices = latestMap
        )
    }

    private val interactiveInputsFlow = combine(
        searchQuery,
        autocompleteQuery,
        budgetUsesCheckedOnly,
        suggestionsFlow,
        editorComparisonFlow
    ) { query, autoQuery, checkedOnly, suggestions, comparison ->
        InteractiveInputs(query, autoQuery, checkedOnly, suggestions, comparison)
    }

    val uiState: StateFlow<ListDetailUiState> = combine(
        coreDataFlow,
        interactiveInputsFlow,
        pendingPricePopup
    ) { core, inputs, popup ->
        val list = core.list
        if (list == null) {
            return@combine ListDetailUiState(
                isLoading = false,
                notFound = true
            )
        }

        val normalizedQuery = TextNormalizer.normalizeItemName(inputs.searchQuery)
        val filtered = if (normalizedQuery.isEmpty()) {
            core.allItems
        } else {
            core.allItems.filter { item ->
                TextNormalizer.normalizeItemName(item.name).contains(normalizedQuery) ||
                    TextNormalizer.normalizeItemName(item.note).contains(normalizedQuery)
            }
        }

        val unchecked = filtered.filterNot { it.isChecked }
        val checked = filtered.filter { it.isChecked }
        val totals = calculateListTotalsUseCase(core.allItems)

        val catalogMatches = if (inputs.autocompleteQuery.trim().length >= 2) {
            ProductCatalog.search(inputs.autocompleteQuery, limit = 8)
        } else {
            emptyList()
        }

        ListDetailUiState(
            list = list,
            allItems = core.allItems,
            uncheckedItems = unchecked,
            checkedItems = checked,
            groupedUnchecked = calculateListTotalsUseCase.groupByCategory(unchecked),
            groupByCategory = core.groupByCategory,
            keepScreenOn = core.keepScreenOn,
            favoriteCatalogIds = core.favoriteCatalogIds,
            restockSuggestions = core.restockSuggestions,
            searchQuery = inputs.searchQuery,
            totals = totals,
            budgetUsesCheckedOnly = inputs.budgetUsesCheckedOnly,
            autocompleteSuggestions = inputs.suggestions,
            catalogSuggestions = catalogMatches,
            editorPriceComparison = inputs.editorComparison,
            latestPricesByNormalizedName = core.latestPrices,
            pendingPricePopup = popup,
            isLoading = false,
            notFound = false,
            error = null
        )
    }
        .catch { throwable ->
            emit(
                ListDetailUiState(
                    isLoading = false,
                    error = DomainError.Unexpected(throwable)
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ListDetailUiState()
        )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onAutocompleteQueryChange(query: String) {
        autocompleteQuery.value = query
    }

    fun toggleGroupByCategory() {
        val current = uiState.value.groupByCategory
        viewModelScope.launch {
            userPreferencesRepository.setGroupByCategory(!current)
        }
    }

    fun toggleKeepScreenOn() {
        val current = uiState.value.keepScreenOn
        viewModelScope.launch {
            userPreferencesRepository.setKeepScreenOn(!current)
        }
    }

    fun toggleFavoriteCatalogId(productId: String) {
        viewModelScope.launch {
            userPreferencesRepository.toggleFavoriteCatalogId(productId)
        }
    }

    fun updateDiscount(discountCents: Long) {
        viewModelScope.launch {
            when (val result = runDomainAction {
                shoppingListRepository.updateDiscount(listId, discountCents.coerceAtLeast(0L))
            }) {
                is AppResult.Success -> cloudSyncRepository.pushListChangesAsync(listId)
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun activateCoupleMode(genericErrorMsg: String) {
        viewModelScope.launch {
            _coupleActionBusy.value = true
            _coupleActionError.value = null
            when (val res = cloudSyncRepository.enableCoupleMode(listId)) {
                is CoupleInviteResult.Success -> Unit
                CoupleInviteResult.NotSignedIn -> _coupleActionError.value = genericErrorMsg
                is CoupleInviteResult.Error -> _coupleActionError.value = res.message ?: genericErrorMsg
            }
            _coupleActionBusy.value = false
        }
    }

    suspend fun signInEmail(email: String, password: String): AuthActionResult =
        authRepository.signInWithEmail(email, password)

    suspend fun signUpEmail(name: String, email: String, password: String): AuthActionResult =
        authRepository.signUpWithEmail(name, email, password)

    suspend fun resetPassword(email: String): AuthActionResult =
        authRepository.sendPasswordReset(email)

    suspend fun signInGoogleToken(idToken: String): AuthActionResult =
        authRepository.signInWithGoogleIdToken(idToken)

    suspend fun syncAllListsNow(): Int =
        cloudSyncRepository.syncAllLocalListsToCloud()

    fun signOut() {
        authRepository.signOut()
    }

    fun openPriceTimeline(productName: String) {
        if (productName.isBlank()) return
        viewModelScope.launch {
            val records = runCatching { historyRepository.getPriceHistoryForItem(productName) }
                .getOrDefault(emptyList())
            _priceTimelineState.value = PriceTimelineDialogState(
                productName = productName,
                records = records
            )
        }
    }

    fun dismissPriceTimeline() {
        _priceTimelineState.value = null
    }

    fun quickAddFromRestock(entry: ItemHistoryEntry) {
        viewModelScope.launch {
            val res = saveShoppingItemUseCase(
                listId = listId,
                rawName = entry.displayName,
                quantity = 1.0,
                unit = entry.lastUnit,
                category = entry.lastCategory,
                estimatedPriceCents = entry.lastPriceCents,
                rawNote = "",
                photoPath = entry.photoPath
            )
            when (res) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushItemUpsertAsync(listId, res.data)
                    _events.send(ListDetailUiEvent.QuickItemAdded(entry.displayName))
                    evaluateBudgetAlert(extraDeltaCents = entry.lastPriceCents ?: 0L)
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(res.error))
            }
        }
    }

    fun importParsedItems(items: List<ParsedShoppingItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            var addedCount = 0
            for (parsed in items) {
                val res = saveShoppingItemUseCase(
                    listId = listId,
                    rawName = parsed.name,
                    quantity = parsed.quantity,
                    unit = parsed.unit,
                    category = parsed.category,
                    estimatedPriceCents = null,
                    rawNote = "",
                    photoPath = null
                )
                if (res is AppResult.Success) {
                    cloudSyncRepository.pushItemUpsertAsync(listId, res.data)
                    addedCount++
                }
            }
            if (addedCount > 0) {
                _events.send(ListDetailUiEvent.BatchItemsImported(addedCount))
            }
        }
    }

    fun toggleBudgetMode() {
        budgetUsesCheckedOnly.value = !budgetUsesCheckedOnly.value
        lastAlertedBudgetTier = 0
    }

    fun updateBudget(budgetCents: Long?) {
        viewModelScope.launch {
            if (budgetCents != null && (budgetCents <= 0L || budgetCents > InputValidators.MAX_UNIT_PRICE_CENTS)) {
                _events.send(ListDetailUiEvent.ShowError(DomainError.InvalidPrice))
                return@launch
            }
            when (val result = runDomainAction { shoppingListRepository.updateBudget(listId, budgetCents) }) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushListChangesAsync(listId)
                    lastAlertedBudgetTier = 0
                    evaluateBudgetAlert(budgetCentsOverride = budgetCents)
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun saveItem(
        itemId: Long = 0L,
        rawName: String,
        quantity: Double,
        unit: ItemUnit,
        category: ItemCategory,
        estimatedPriceCents: Long?,
        rawNote: String,
        photoPath: String? = null,
        isChecked: Boolean = false,
        sortOrder: Int = 0
    ) {
        viewModelScope.launch {
            val resolvedPhoto = photoPath ?: historyRepository.getItemHistoryByName(rawName)?.photoPath
            val result = saveShoppingItemUseCase(
                itemId = itemId,
                listId = listId,
                rawName = rawName,
                quantity = quantity,
                unit = unit,
                category = category,
                estimatedPriceCents = estimatedPriceCents,
                rawNote = rawNote,
                photoPath = resolvedPhoto,
                isChecked = isChecked,
                sortOrder = sortOrder
            )
            when (result) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushItemUpsertAsync(listId, result.data)
                    autocompleteQuery.value = ""
                    _events.send(ListDetailUiEvent.ItemSaved)
                    evaluateBudgetAlert(
                        extraDeltaCents = computeBudgetDelta(
                            itemId = itemId,
                            newQty = quantity,
                            newPriceCents = estimatedPriceCents,
                            isChecked = isChecked
                        )
                    )
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    /**
     * Adicao rapida a partir do Catalogo de produtos:
     * Se o produto ja teve preco registrado em compra anterior, abre o pop-up comparativo
     * mostrando o valor da compra anterior para comparar se subiu ou baixou!
     */
    fun quickAddFromCatalog(product: CatalogProduct, localizedName: String) {
        viewModelScope.launch {
            val comparison = historyRepository.getPriceComparison(localizedName)
            val savedHistory = historyRepository.getItemHistoryByName(localizedName)
            if (comparison != null) {
                pendingPricePopup.value = PendingPriceComparisonPopup(
                    itemName = localizedName,
                    category = savedHistory?.lastCategory ?: product.category,
                    unit = savedHistory?.lastUnit ?: product.defaultUnit,
                    photoPath = savedHistory?.photoPath,
                    comparison = comparison
                )
            } else {
                val res = saveShoppingItemUseCase(
                    listId = listId,
                    rawName = localizedName,
                    quantity = 1.0,
                    unit = savedHistory?.lastUnit ?: product.defaultUnit,
                    category = savedHistory?.lastCategory ?: product.category,
                    estimatedPriceCents = savedHistory?.lastPriceCents,
                    rawNote = "",
                    photoPath = savedHistory?.photoPath
                )
                when (res) {
                    is AppResult.Success -> {
                        _events.send(ListDetailUiEvent.QuickItemAdded(localizedName))
                        evaluateBudgetAlert(extraDeltaCents = savedHistory?.lastPriceCents ?: 0L)
                    }
                    is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(res.error))
                }
            }
        }
    }

    fun confirmQuickAddWithPrice(priceCents: Long?) {
        val popup = pendingPricePopup.value ?: return
        pendingPricePopup.value = null
        viewModelScope.launch {
            val res = saveShoppingItemUseCase(
                listId = listId,
                rawName = popup.itemName,
                quantity = 1.0,
                unit = popup.unit,
                category = popup.category,
                estimatedPriceCents = priceCents,
                rawNote = "",
                photoPath = popup.photoPath
            )
            when (res) {
                is AppResult.Success -> {
                    _events.send(ListDetailUiEvent.QuickItemAdded(popup.itemName))
                    evaluateBudgetAlert(extraDeltaCents = priceCents ?: 0L)
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(res.error))
            }
        }
    }

    fun dismissPricePopup() {
        pendingPricePopup.value = null
    }

    fun adjustItemQuantity(item: ShoppingItem, delta: Double) {
        val nextQty = max(1.0, item.quantity + delta)
        if (nextQty == item.quantity) return
        viewModelScope.launch {
            when (val result = runDomainAction {
                shoppingListRepository.updateItemQuantity(item.id, nextQty)
            }) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushItemUpsertAsync(listId, item.id)
                    val oldSub = item.subtotalCents() ?: 0L
                    val newSub = item.copy(quantity = nextQty).subtotalCents() ?: 0L
                    val applies = !uiState.value.budgetUsesCheckedOnly || item.isChecked
                    if (applies) {
                        evaluateBudgetAlert(extraDeltaCents = newSub - oldSub)
                    }
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun toggleItemChecked(item: ShoppingItem) {
        val newChecked = !item.isChecked
        val remainingBefore = uiState.value.allItems.count { !it.isChecked }
        val totalCount = uiState.value.allItems.size
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.setItemChecked(item.id, newChecked) }) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushItemUpsertAsync(listId, item.id)
                    _events.send(ListDetailUiEvent.ItemCheckedChanged(item, newChecked))
                    if (newChecked && remainingBefore == 1 && totalCount >= 2) {
                        _events.send(ListDetailUiEvent.ShoppingListCompleted)
                    }
                    if (uiState.value.budgetUsesCheckedOnly) {
                        val sub = item.subtotalCents() ?: 0L
                        evaluateBudgetAlert(extraDeltaCents = if (newChecked) sub else -sub)
                    }
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun undoToggleItemChecked(itemId: Long, previousChecked: Boolean) {
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.setItemChecked(itemId, previousChecked) }) {
                is AppResult.Success -> Unit
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun deleteItem(item: ShoppingItem) {
        val cloudListId = uiState.value.list?.cloudId
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.deleteItem(item.id) }) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushItemDeleteAsync(cloudListId, item.cloudItemId)
                    _events.send(ListDetailUiEvent.ItemDeleted(item))
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun undoDeleteItem(item: ShoppingItem) {
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.restoreItem(item) }) {
                is AppResult.Success -> Unit
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun reorderItems(orderedItemIds: List<Long>) {
        if (orderedItemIds.isEmpty()) return
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.reorderItems(listId, orderedItemIds) }) {
                is AppResult.Success -> Unit
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun clearCheckedItems() {
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.clearCheckedItemsAndRecordHistory(listId) }) {
                is AppResult.Success -> _events.send(ListDetailUiEvent.CheckedItemsCleared(result.data))
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun renameList(rawNewName: String) {
        viewModelScope.launch {
            when (val result = renameShoppingListUseCase(listId, rawNewName)) {
                is AppResult.Success -> cloudSyncRepository.pushListChangesAsync(listId)
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun onBarcodeScanned(rawBarcode: String) {
        val trimmed = rawBarcode.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _isLookingUpBarcode.value = true
            try {
                val prompt = when (val result = barcodeProductRepository.lookupBarcode(trimmed)) {
                    is BarcodeLookupResult.FoundLocal -> {
                        val p = result.product
                        val comparison = historyRepository.getPriceComparison(p.name)
                        ScannedProductPrompt(
                            barcodeKey = p.barcode,
                            rawBarcode = trimmed,
                            initialName = p.name,
                            brand = p.brand,
                            category = p.category,
                            unit = p.unit,
                            quantity = p.defaultQuantity,
                            photoPath = p.photoPath,
                            initialPriceCents = comparison?.lastPriceCents,
                            isUnknownProduct = false,
                            scaleInfo = null,
                            priceComparison = comparison
                        )
                    }
                    is BarcodeLookupResult.FoundOnline -> {
                        val p = result.product
                        val comparison = historyRepository.getPriceComparison(p.name)
                        ScannedProductPrompt(
                            barcodeKey = p.barcode,
                            rawBarcode = trimmed,
                            initialName = p.name,
                            brand = p.brand,
                            category = p.category,
                            unit = p.unit,
                            quantity = p.defaultQuantity,
                            photoPath = p.photoPath,
                            initialPriceCents = comparison?.lastPriceCents,
                            isUnknownProduct = false,
                            scaleInfo = null,
                            priceComparison = comparison
                        )
                    }
                    is BarcodeLookupResult.ScaleLabel -> {
                        val cached = result.cachedProduct
                        val comparison = cached?.let { historyRepository.getPriceComparison(it.name) }
                        ScannedProductPrompt(
                            barcodeKey = OpenFoodFactsBarcodeRepository.scalePluKey(result.info.pluCode),
                            rawBarcode = trimmed,
                            initialName = cached?.name ?: "",
                            brand = cached?.brand ?: "",
                            category = cached?.category ?: ItemCategory.BUTCHER,
                            unit = cached?.unit ?: ItemUnit.UNIT,
                            quantity = 1.0,
                            photoPath = cached?.photoPath,
                            initialPriceCents = result.info.totalPriceCents,
                            isUnknownProduct = cached == null,
                            scaleInfo = result.info,
                            priceComparison = comparison
                        )
                    }
                    is BarcodeLookupResult.NotFound -> {
                        ScannedProductPrompt(
                            barcodeKey = result.barcode,
                            rawBarcode = result.barcode,
                            initialName = "",
                            brand = "",
                            category = ItemCategory.GROCERY,
                            unit = ItemUnit.UNIT,
                            quantity = 1.0,
                            photoPath = null,
                            initialPriceCents = null,
                            isUnknownProduct = true,
                            scaleInfo = null,
                            priceComparison = null
                        )
                    }
                }
                _scannedProductPrompt.value = prompt
            } catch (throwable: Throwable) {
                _events.send(ListDetailUiEvent.ShowError(DomainError.Unexpected(throwable)))
            } finally {
                _isLookingUpBarcode.value = false
            }
        }
    }

    fun dismissBarcodeLookup() {
        _isLookingUpBarcode.value = false
        _scannedProductPrompt.value = null
    }

    fun confirmScannedProduct(
        name: String,
        quantity: Double,
        unit: ItemUnit,
        category: ItemCategory,
        priceCents: Long?,
        photoPath: String?,
        markAsChecked: Boolean
    ) {
        val currentPrompt = _scannedProductPrompt.value ?: return
        _scannedProductPrompt.value = null

        viewModelScope.launch {
            // Salva o produto no cache local de codigos de barras para reconhecimento offline futuro
            runCatching {
                barcodeProductRepository.saveBarcodeProduct(
                    BarcodeProduct(
                        barcode = currentPrompt.barcodeKey,
                        name = name,
                        brand = currentPrompt.brand,
                        category = category,
                        unit = unit,
                        defaultQuantity = quantity,
                        photoPath = photoPath
                    )
                )
            }

            // Se o item ja existir desmarcado na lista, atualiza preco/foto e marca no carrinho!
            val norm = TextNormalizer.normalizeItemName(name)
            val existing = uiState.value.uncheckedItems.firstOrNull {
                TextNormalizer.normalizeItemName(it.name) == norm
            }
            val itemId = existing?.id ?: 0L
            val deltaCents = computeBudgetDelta(
                itemId = itemId,
                newQty = quantity,
                newPriceCents = priceCents,
                isChecked = markAsChecked
            )
            when (
                val result = saveShoppingItemUseCase(
                    itemId = itemId,
                    listId = listId,
                    rawName = name,
                    quantity = quantity,
                    unit = unit,
                    category = category,
                    estimatedPriceCents = priceCents,
                    rawNote = existing?.note ?: "",
                    photoPath = photoPath ?: existing?.photoPath,
                    isChecked = markAsChecked,
                    sortOrder = existing?.sortOrder ?: 0
                )
            ) {
                is AppResult.Success -> {
                    cloudSyncRepository.pushItemUpsertAsync(listId, result.data)
                    _events.send(ListDetailUiEvent.QuickItemAdded(name))
                    evaluateBudgetAlert(extraDeltaCents = deltaCents)
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun scheduleReminder(triggerAtEpochMs: Long) {
        viewModelScope.launch {
            when (val result = runDomainAction {
                shoppingListRepository.updateReminder(listId, triggerAtEpochMs)
                reminderScheduler.scheduleReminder(listId, triggerAtEpochMs)
            }) {
                is AppResult.Success -> _events.send(ListDetailUiEvent.ReminderScheduled(triggerAtEpochMs))
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun cancelReminder() {
        viewModelScope.launch {
            when (val result = runDomainAction {
                reminderScheduler.cancelReminder(listId)
                shoppingListRepository.updateReminder(listId, null)
            }) {
                is AppResult.Success -> _events.send(ListDetailUiEvent.ReminderCancelled)
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun buildShareText(labels: FormatShareListTextUseCase.Labels): String? {
        val state = uiState.value
        val list = state.list ?: return null
        return formatShareListTextUseCase(
            listName = list.name,
            items = state.allItems,
            groupByCategory = state.groupByCategory,
            labels = labels
        )
    }

    private fun computeBudgetDelta(
        itemId: Long,
        newQty: Double,
        newPriceCents: Long?,
        isChecked: Boolean
    ): Long {
        val state = uiState.value
        if (state.budgetUsesCheckedOnly && !isChecked) return 0L
        val oldSubtotal = if (itemId > 0L) {
            state.allItems.firstOrNull { it.id == itemId }?.subtotalCents() ?: 0L
        } else {
            0L
        }
        val newSubtotal = ShoppingItem(
            listId = listId,
            name = "",
            quantity = newQty,
            estimatedPriceCents = newPriceCents
        ).subtotalCents() ?: 0L
        return newSubtotal - oldSubtotal
    }

    private suspend fun evaluateBudgetAlert(
        budgetCentsOverride: Long? = uiState.value.budgetCents,
        extraDeltaCents: Long = 0L
    ) {
        val budget = budgetCentsOverride ?: run {
            lastAlertedBudgetTier = 0
            return
        }
        if (budget <= 0L) return

        val projectedSpent = (uiState.value.budgetSpentCents + extraDeltaCents).coerceAtLeast(0L)
        val ratio = projectedSpent.toDouble() / budget.toDouble()

        when {
            ratio > 1.0 -> {
                if (lastAlertedBudgetTier < 2) {
                    lastAlertedBudgetTier = 2
                    _events.send(ListDetailUiEvent.BudgetExceeded(projectedSpent - budget))
                }
            }
            ratio >= BUDGET_WARNING_THRESHOLD -> {
                if (lastAlertedBudgetTier < 1) {
                    lastAlertedBudgetTier = 1
                    _events.send(
                        ListDetailUiEvent.BudgetNearLimit(
                            percentUsed = (ratio * 100.0).toInt().coerceAtMost(100),
                            remainingCents = (budget - projectedSpent).coerceAtLeast(0L)
                        )
                    )
                }
            }
            else -> {
                lastAlertedBudgetTier = 0
            }
        }
    }

    private data class CoreListData(
        val list: ShoppingList?,
        val allItems: List<ShoppingItem>,
        val groupByCategory: Boolean,
        val keepScreenOn: Boolean,
        val favoriteCatalogIds: Set<String>,
        val restockSuggestions: List<RestockSuggestion>,
        val latestPrices: Map<String, PriceHistoryEntry>
    )

    private data class InteractiveInputs(
        val searchQuery: String,
        val autocompleteQuery: String,
        val budgetUsesCheckedOnly: Boolean,
        val suggestions: List<ItemHistoryEntry>,
        val editorComparison: PriceComparison?
    )

    companion object {
        const val ARG_LIST_ID = "listId"
        private const val BUDGET_WARNING_THRESHOLD = 0.80
    }
}
