package io.github.alissonjr98.mklist.ui.listdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.model.runDomainAction
import io.github.alissonjr98.mklist.domain.repository.HistoryRepository
import io.github.alissonjr98.mklist.domain.repository.ReminderScheduler
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.UserPreferencesRepository
import io.github.alissonjr98.mklist.domain.usecase.CalculateListTotalsUseCase
import io.github.alissonjr98.mklist.domain.usecase.CategorySection
import io.github.alissonjr98.mklist.domain.usecase.FormatShareListTextUseCase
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
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ListDetailUiState(
    val list: ShoppingList? = null,
    val allItems: List<ShoppingItem> = emptyList(),
    val uncheckedItems: List<ShoppingItem> = emptyList(),
    val checkedItems: List<ShoppingItem> = emptyList(),
    val groupedUnchecked: List<CategorySection> = emptyList(),
    val groupByCategory: Boolean = true,
    val searchQuery: String = "",
    val totals: ListTotals = ListTotals(),
    val autocompleteSuggestions: List<ItemHistoryEntry> = emptyList(),
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val error: DomainError? = null
)

sealed interface ListDetailUiEvent {
    data object ItemSaved : ListDetailUiEvent
    data class ItemCheckedChanged(val item: ShoppingItem, val newChecked: Boolean) : ListDetailUiEvent
    data class ItemDeleted(val deletedItem: ShoppingItem) : ListDetailUiEvent
    data class CheckedItemsCleared(val clearedCount: Int) : ListDetailUiEvent
    data class ReminderScheduled(val triggerAtEpochMs: Long) : ListDetailUiEvent
    data object ReminderCancelled : ListDetailUiEvent
    data class ShowError(val error: DomainError) : ListDetailUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ListDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val shoppingListRepository: ShoppingListRepository,
    private val historyRepository: HistoryRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
    private val saveShoppingItemUseCase: SaveShoppingItemUseCase,
    private val renameShoppingListUseCase: RenameShoppingListUseCase,
    private val calculateListTotalsUseCase: CalculateListTotalsUseCase,
    private val formatShareListTextUseCase: FormatShareListTextUseCase
) : ViewModel() {

    val listId: Long = savedStateHandle.get<Long>(ARG_LIST_ID) ?: 0L

    private val searchQuery = MutableStateFlow("")
    private val autocompleteQuery = MutableStateFlow("")
    private val _events = Channel<ListDetailUiEvent>(Channel.BUFFERED)
    val events: Flow<ListDetailUiEvent> = _events.receiveAsFlow()

    private val suggestionsFlow: Flow<List<ItemHistoryEntry>> = autocompleteQuery
        .debounce(150L)
        .distinctUntilChanged()
        .flatMapLatest { query ->
            historyRepository.observeAutocompleteSuggestions(query, limit = 8)
        }
        .onStart { emit(emptyList()) }

    private val coreDataFlow = combine(
        shoppingListRepository.observeListById(listId),
        shoppingListRepository.observeItemsForList(listId),
        userPreferencesRepository.preferences
    ) { list, items, prefs ->
        Triple(list, items, prefs.groupByCategory)
    }

    val uiState: StateFlow<ListDetailUiState> = combine(
        coreDataFlow,
        searchQuery,
        suggestionsFlow
    ) { (list, allItems, groupByCategory), query, suggestions ->
        if (list == null) {
            return@combine ListDetailUiState(
                isLoading = false,
                notFound = true
            )
        }

        val normalizedQuery = TextNormalizer.normalizeItemName(query)
        val filtered = if (normalizedQuery.isEmpty()) {
            allItems
        } else {
            allItems.filter { item ->
                TextNormalizer.normalizeItemName(item.name).contains(normalizedQuery) ||
                    TextNormalizer.normalizeItemName(item.note).contains(normalizedQuery)
            }
        }

        val unchecked = filtered.filterNot { it.isChecked }
        val checked = filtered.filter { it.isChecked }

        ListDetailUiState(
            list = list,
            allItems = allItems,
            uncheckedItems = unchecked,
            checkedItems = checked,
            groupedUnchecked = calculateListTotalsUseCase.groupByCategory(unchecked),
            groupByCategory = groupByCategory,
            searchQuery = query,
            totals = calculateListTotalsUseCase(allItems),
            autocompleteSuggestions = suggestions,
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

    fun saveItem(
        itemId: Long = 0L,
        rawName: String,
        quantity: Double,
        unit: ItemUnit,
        category: ItemCategory,
        estimatedPriceCents: Long?,
        rawNote: String,
        isChecked: Boolean = false,
        sortOrder: Int = 0
    ) {
        viewModelScope.launch {
            val result = saveShoppingItemUseCase(
                itemId = itemId,
                listId = listId,
                rawName = rawName,
                quantity = quantity,
                unit = unit,
                category = category,
                estimatedPriceCents = estimatedPriceCents,
                rawNote = rawNote,
                isChecked = isChecked,
                sortOrder = sortOrder
            )
            when (result) {
                is AppResult.Success -> {
                    autocompleteQuery.value = ""
                    _events.send(ListDetailUiEvent.ItemSaved)
                }
                is AppResult.Error -> _events.send(ListDetailUiEvent.ShowError(result.error))
            }
        }
    }

    fun toggleItemChecked(item: ShoppingItem) {
        val newChecked = !item.isChecked
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.setItemChecked(item.id, newChecked) }) {
                is AppResult.Success -> _events.send(ListDetailUiEvent.ItemCheckedChanged(item, newChecked))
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
        viewModelScope.launch {
            when (val result = runDomainAction { shoppingListRepository.deleteItem(item.id) }) {
                is AppResult.Success -> _events.send(ListDetailUiEvent.ItemDeleted(item))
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
                is AppResult.Success -> Unit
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

    companion object {
        const val ARG_LIST_ID = "listId"
    }
}
