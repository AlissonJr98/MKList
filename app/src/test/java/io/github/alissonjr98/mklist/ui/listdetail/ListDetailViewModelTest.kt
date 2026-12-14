package io.github.alissonjr98.mklist.ui.listdetail

import androidx.lifecycle.SavedStateHandle
import io.github.alissonjr98.mklist.domain.analytics.SpendingAnalyticsUseCase
import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.usecase.CalculateListTotalsUseCase
import io.github.alissonjr98.mklist.domain.usecase.FormatShareListTextUseCase
import io.github.alissonjr98.mklist.domain.usecase.RenameShoppingListUseCase
import io.github.alissonjr98.mklist.domain.usecase.SaveShoppingItemUseCase
import io.github.alissonjr98.mklist.testutil.FakeAuthRepository
import io.github.alissonjr98.mklist.testutil.FakeBarcodeProductRepository
import io.github.alissonjr98.mklist.testutil.FakeCloudSyncRepository
import io.github.alissonjr98.mklist.testutil.FakeHistoryRepository
import io.github.alissonjr98.mklist.testutil.FakeReminderScheduler
import io.github.alissonjr98.mklist.testutil.FakeShoppingListRepository
import io.github.alissonjr98.mklist.testutil.FakeUserPreferencesRepository
import io.github.alissonjr98.mklist.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var listRepo: FakeShoppingListRepository
    private lateinit var historyRepo: FakeHistoryRepository
    private lateinit var barcodeRepo: FakeBarcodeProductRepository
    private lateinit var prefsRepo: FakeUserPreferencesRepository
    private lateinit var reminderScheduler: FakeReminderScheduler
    private lateinit var viewModel: ListDetailViewModel
    private var listId: Long = 0L

    @Before
    fun setup() = runTest {
        listRepo = FakeShoppingListRepository()
        historyRepo = FakeHistoryRepository()
        barcodeRepo = FakeBarcodeProductRepository()
        prefsRepo = FakeUserPreferencesRepository()
        reminderScheduler = FakeReminderScheduler()
        listId = listRepo.createList("Churrasco")

        val calc = CalculateListTotalsUseCase()
        viewModel = ListDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(ListDetailViewModel.ARG_LIST_ID to listId)),
            shoppingListRepository = listRepo,
            historyRepository = historyRepo,
            barcodeProductRepository = barcodeRepo,
            userPreferencesRepository = prefsRepo,
            reminderScheduler = reminderScheduler,
            authRepository = FakeAuthRepository(),
            cloudSyncRepository = FakeCloudSyncRepository(),
            saveShoppingItemUseCase = SaveShoppingItemUseCase(listRepo),
            renameShoppingListUseCase = RenameShoppingListUseCase(listRepo),
            calculateListTotalsUseCase = calc,
            formatShareListTextUseCase = FormatShareListTextUseCase(calc),
            spendingAnalyticsUseCase = SpendingAnalyticsUseCase()
        )
    }

    @Test
    fun saveItem_andAccentInsensitiveSearch_filtersItemsAndUpdatesTotals() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.saveItem(
            rawName = "Pão de Alho",
            quantity = 2.0,
            unit = ItemUnit.PACK,
            category = ItemCategory.BAKERY,
            estimatedPriceCents = 1500L,
            rawNote = "tradicional"
        )
        viewModel.saveItem(
            rawName = "Carvão",
            quantity = 1.0,
            unit = ItemUnit.PACK,
            category = ItemCategory.OTHER,
            estimatedPriceCents = 2500L,
            rawNote = ""
        )

        assertEquals(2, viewModel.uiState.value.uncheckedItems.size)
        assertEquals(5500L, viewModel.uiState.value.totals.estimatedTotalCents)

        // Busca sem acento deve encontrar "Pão de Alho"
        viewModel.onSearchQueryChange("pao")
        assertEquals(1, viewModel.uiState.value.uncheckedItems.size)
        assertEquals("Pão de Alho", viewModel.uiState.value.uncheckedItems.first().name)
        // Totais continuam refletindo a lista completa
        assertEquals(5500L, viewModel.uiState.value.totals.estimatedTotalCents)

        collector.cancel()
    }

    @Test
    fun saveItem_withBlankNameEmitsValidationError() = runTest {
        viewModel.saveItem(
            rawName = "",
            quantity = 1.0,
            unit = ItemUnit.UNIT,
            category = ItemCategory.OTHER,
            estimatedPriceCents = null,
            rawNote = ""
        )

        val event = viewModel.events.first()
        assertEquals(ListDetailUiEvent.ShowError(DomainError.ItemNameEmpty), event)
    }

    @Test
    fun toggleDeleteUndoAndClearChecked_workEndToEnd() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.saveItem(
            rawName = "Picanha",
            quantity = 2.0,
            unit = ItemUnit.KG,
            category = ItemCategory.BUTCHER,
            estimatedPriceCents = 7000L,
            rawNote = ""
        )
        assertEquals(ListDetailUiEvent.ItemSaved, viewModel.events.first())

        val item = viewModel.uiState.value.uncheckedItems.first()
        viewModel.toggleItemChecked(item)
        assertTrue(viewModel.events.first() is ListDetailUiEvent.ItemCheckedChanged)
        assertEquals(1, viewModel.uiState.value.checkedItems.size)
        assertEquals(14000L, viewModel.uiState.value.totals.checkedTotalCents)

        viewModel.deleteItem(viewModel.uiState.value.checkedItems.first())
        val deleteEvent = viewModel.events.first() as ListDetailUiEvent.ItemDeleted
        assertEquals(0, viewModel.uiState.value.allItems.size)

        viewModel.undoDeleteItem(deleteEvent.deletedItem)
        assertEquals(1, viewModel.uiState.value.checkedItems.size)

        viewModel.clearCheckedItems()
        val clearedEvent = viewModel.events.first() as ListDetailUiEvent.CheckedItemsCleared
        assertEquals(1, clearedEvent.clearedCount)
        assertEquals(0, viewModel.uiState.value.allItems.size)
        assertEquals(1, listRepo.purchases.value.size)

        collector.cancel()
    }

    @Test
    fun autocompleteQuery_debouncesAndReturnsMatchingHistoryEntries() = runTest {
        historyRepo.historyEntries.value = listOf(
            ItemHistoryEntry(
                id = 1L,
                normalizedName = "linguica toscana",
                displayName = "Linguiça Toscana",
                lastCategory = ItemCategory.BUTCHER,
                lastUnit = ItemUnit.KG,
                lastPriceCents = 2490L,
                usageCount = 5,
                lastUsedEpochMs = 1000L
            )
        )

        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.onAutocompleteQueryChange("ling")
        advanceTimeBy(200L)

        assertEquals(1, viewModel.uiState.value.autocompleteSuggestions.size)
        assertEquals("Linguiça Toscana", viewModel.uiState.value.autocompleteSuggestions.first().displayName)

        collector.cancel()
    }

    @Test
    fun scheduleAndCancelReminder_updatesRepositoryAndScheduler() = runTest {
        val trigger = 9_999_999L
        viewModel.scheduleReminder(trigger)

        assertEquals(ListDetailUiEvent.ReminderScheduled(trigger), viewModel.events.first())
        assertEquals(trigger, reminderScheduler.scheduled[listId])
        assertEquals(trigger, listRepo.getListById(listId)?.reminderAtEpochMs)

        viewModel.cancelReminder()

        assertEquals(ListDetailUiEvent.ReminderCancelled, viewModel.events.first())
        assertTrue(reminderScheduler.cancelled.contains(listId))
        assertEquals(null, listRepo.getListById(listId)?.reminderAtEpochMs)
    }

    @Test
    fun budgetMode_emitsNearLimitAndExceededAlerts() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.updateBudget(10_000L) // R$ 100,00
        assertEquals(10_000L, viewModel.uiState.value.budgetCents)

        // Adiciona R$ 85,00 (85% -> dispara BudgetNearLimit)
        viewModel.saveItem(
            rawName = "Carne",
            quantity = 1.0,
            unit = ItemUnit.KG,
            category = ItemCategory.BUTCHER,
            estimatedPriceCents = 8_500L,
            rawNote = ""
        )
        assertEquals(ListDetailUiEvent.ItemSaved, viewModel.events.first())
        val nearEvent = viewModel.events.first()
        assertTrue(nearEvent is ListDetailUiEvent.BudgetNearLimit)
        assertEquals(85, (nearEvent as ListDetailUiEvent.BudgetNearLimit).percentUsed)

        // Adiciona mais R$ 25,00 (110% -> dispara BudgetExceeded em R$ 10,00)
        viewModel.saveItem(
            rawName = "Queijo",
            quantity = 1.0,
            unit = ItemUnit.UNIT,
            category = ItemCategory.DAIRY,
            estimatedPriceCents = 2_500L,
            rawNote = ""
        )
        assertEquals(ListDetailUiEvent.ItemSaved, viewModel.events.first())
        val exceededEvent = viewModel.events.first()
        assertTrue(exceededEvent is ListDetailUiEvent.BudgetExceeded)
        assertEquals(1_000L, (exceededEvent as ListDetailUiEvent.BudgetExceeded).exceededByCents)

        collector.cancel()
    }

    @Test
    fun quickAddFromCatalog_opensPriceComparisonPopupWhenBoughtBefore() = runTest {
        historyRepo.priceHistory.value = listOf(
            PriceHistoryEntry(
                id = 1L,
                normalizedName = "arroz 5kg",
                displayName = "Arroz 5kg",
                priceCents = 2490L,
                listName = "Mercado Anterior",
                recordedAtEpochMs = 1_000L
            )
        )
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        val rice = ProductCatalog.all.first { it.id == "arroz" }
        viewModel.quickAddFromCatalog(rice, "Arroz 5kg")

        val popup = viewModel.uiState.value.pendingPricePopup
        assertTrue(popup != null)
        assertEquals(2490L, popup?.comparison?.lastPriceCents)

        viewModel.confirmQuickAddWithPrice(2690L)
        assertEquals(null, viewModel.uiState.value.pendingPricePopup)
        assertEquals(1, viewModel.uiState.value.allItems.size)
        assertEquals(2690L, viewModel.uiState.value.allItems.first().estimatedPriceCents)

        collector.cancel()
    }
}
