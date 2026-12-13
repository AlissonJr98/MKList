package io.github.alissonjr98.mklist.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alissonjr98.mklist.domain.analytics.SpendingAnalyticsSummary
import io.github.alissonjr98.mklist.domain.analytics.SpendingAnalyticsUseCase
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import io.github.alissonjr98.mklist.domain.model.runDomainAction
import io.github.alissonjr98.mklist.domain.repository.HistoryRepository
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.usecase.RecreateListFromPurchaseUseCase
import io.github.alissonjr98.mklist.domain.usecase.SaveShoppingItemUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class HistoryTab { PURCHASES, FREQUENT, ANALYTICS }

data class HistoryUiState(
    val selectedTab: HistoryTab = HistoryTab.PURCHASES,
    val purchases: List<PurchaseRecord> = emptyList(),
    val frequentItems: List<ItemHistoryEntry> = emptyList(),
    val activeLists: List<ShoppingListSummary> = emptyList(),
    val analytics: SpendingAnalyticsSummary = SpendingAnalyticsSummary(),
    val isLoading: Boolean = true,
    val error: DomainError? = null
)

sealed interface HistoryUiEvent {
    data class ItemAddedToList(val itemName: String) : HistoryUiEvent
    data class ListRecreated(val newListId: Long) : HistoryUiEvent
    data object HistoryCleared : HistoryUiEvent
    data class ShowError(val error: DomainError) : HistoryUiEvent
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val saveShoppingItemUseCase: SaveShoppingItemUseCase,
    private val recreateListFromPurchaseUseCase: RecreateListFromPurchaseUseCase,
    private val spendingAnalyticsUseCase: SpendingAnalyticsUseCase
) : ViewModel() {

    private val selectedTab = MutableStateFlow(HistoryTab.PURCHASES)
    private val _timelineState = MutableStateFlow<Pair<String, List<PriceHistoryEntry>>?>(null)
    val timelineState: StateFlow<Pair<String, List<PriceHistoryEntry>>?> = _timelineState.asStateFlow()
    private val _events = Channel<HistoryUiEvent>(Channel.BUFFERED)
    val events: Flow<HistoryUiEvent> = _events.receiveAsFlow()

    val uiState: StateFlow<HistoryUiState> = combine(
        selectedTab,
        historyRepository.observePurchaseHistory(),
        historyRepository.observeFrequentItems(),
        shoppingListRepository.observeListsWithSummary(archived = false),
        historyRepository.observeAllPriceHistory().onStart { emit(emptyList()) }
    ) { tab, purchases, frequentItems, activeLists, allPrices ->
        HistoryUiState(
            selectedTab = tab,
            purchases = purchases,
            frequentItems = frequentItems,
            activeLists = activeLists,
            analytics = spendingAnalyticsUseCase.buildSummary(
                purchases = purchases,
                priceHistory = allPrices
            ),
            isLoading = false,
            error = null
        )
    }
        .catch { throwable ->
            emit(
                HistoryUiState(
                    selectedTab = selectedTab.value,
                    isLoading = false,
                    error = DomainError.Unexpected(throwable)
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState()
        )

    fun selectTab(tab: HistoryTab) {
        selectedTab.value = tab
    }

    fun openProductTimeline(productName: String) {
        if (productName.isBlank()) return
        viewModelScope.launch {
            val records = runCatching { historyRepository.getPriceHistoryForItem(productName) }
                .getOrDefault(emptyList())
            _timelineState.value = productName to records
        }
    }

    fun dismissProductTimeline() {
        _timelineState.value = null
    }

    fun addFrequentItemToList(entry: ItemHistoryEntry, targetListId: Long) {
        viewModelScope.launch {
            val result = saveShoppingItemUseCase(
                listId = targetListId,
                rawName = entry.displayName,
                quantity = 1.0,
                unit = entry.lastUnit,
                category = entry.lastCategory,
                estimatedPriceCents = entry.lastPriceCents,
                rawNote = ""
            )
            when (result) {
                is AppResult.Success -> _events.send(HistoryUiEvent.ItemAddedToList(entry.displayName))
                is AppResult.Error -> _events.send(HistoryUiEvent.ShowError(result.error))
            }
        }
    }

    fun recreateListFromPurchase(record: PurchaseRecord, rawNewName: String) {
        viewModelScope.launch {
            when (val result = recreateListFromPurchaseUseCase(record, rawNewName)) {
                is AppResult.Success -> _events.send(HistoryUiEvent.ListRecreated(result.data))
                is AppResult.Error -> _events.send(HistoryUiEvent.ShowError(result.error))
            }
        }
    }

    fun deletePurchaseRecord(purchaseId: Long) {
        viewModelScope.launch {
            when (val result = runDomainAction { historyRepository.deletePurchaseRecord(purchaseId) }) {
                is AppResult.Success -> Unit
                is AppResult.Error -> _events.send(HistoryUiEvent.ShowError(result.error))
            }
        }
    }

    fun clearFrequentHistory() {
        viewModelScope.launch {
            when (val result = runDomainAction { historyRepository.clearItemHistory() }) {
                is AppResult.Success -> _events.send(HistoryUiEvent.HistoryCleared)
                is AppResult.Error -> _events.send(HistoryUiEvent.ShowError(result.error))
            }
        }
    }
}
