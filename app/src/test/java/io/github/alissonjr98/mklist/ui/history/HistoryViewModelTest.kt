package io.github.alissonjr98.mklist.ui.history

import io.github.alissonjr98.mklist.domain.analytics.SpendingAnalyticsUseCase
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.PurchaseRecordItem
import io.github.alissonjr98.mklist.domain.usecase.RecreateListFromPurchaseUseCase
import io.github.alissonjr98.mklist.domain.usecase.SaveShoppingItemUseCase
import io.github.alissonjr98.mklist.testutil.FakeHistoryRepository
import io.github.alissonjr98.mklist.testutil.FakeShoppingListRepository
import io.github.alissonjr98.mklist.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var historyRepo: FakeHistoryRepository
    private lateinit var listRepo: FakeShoppingListRepository
    private lateinit var viewModel: HistoryViewModel

    @Before
    fun setup() {
        historyRepo = FakeHistoryRepository()
        listRepo = FakeShoppingListRepository()
        viewModel = HistoryViewModel(
            historyRepository = historyRepo,
            shoppingListRepository = listRepo,
            saveShoppingItemUseCase = SaveShoppingItemUseCase(listRepo),
            recreateListFromPurchaseUseCase = RecreateListFromPurchaseUseCase(listRepo),
            spendingAnalyticsUseCase = SpendingAnalyticsUseCase()
        )
    }

    @Test
    fun addFrequentItemToList_addsItemAndEmitsEvent() = runTest {
        val listId = listRepo.createList("Semanal")
        val entry = ItemHistoryEntry(
            id = 1L,
            normalizedName = "leite",
            displayName = "Leite Integral",
            lastCategory = ItemCategory.DAIRY,
            lastUnit = ItemUnit.LITER,
            lastPriceCents = 550L,
            usageCount = 4,
            lastUsedEpochMs = 1000L
        )

        viewModel.addFrequentItemToList(entry, listId)

        assertEquals(HistoryUiEvent.ItemAddedToList("Leite Integral"), viewModel.events.first())
        val items = listRepo.observeItemsForList(listId).first()
        assertEquals(1, items.size)
        assertEquals("Leite Integral", items.first().name)
    }

    @Test
    fun recreateListFromPurchase_createsNewActiveListWithAllItems() = runTest {
        val record = PurchaseRecord(
            id = 10L,
            listName = "Feira",
            purchasedAtEpochMs = 5000L,
            totalItemsCount = 2,
            totalSpentCents = 1500L,
            items = listOf(
                PurchaseRecordItem(name = "Banana", quantity = 1.0, unit = ItemUnit.KG, category = ItemCategory.PRODUCE, priceCents = 600L),
                PurchaseRecordItem(name = "Maçã", quantity = 1.0, unit = ItemUnit.KG, category = ItemCategory.PRODUCE, priceCents = 900L)
            )
        )

        viewModel.recreateListFromPurchase(record, "Feira Nova")
        val event = viewModel.events.first()
        assertTrue(event is HistoryUiEvent.ListRecreated)

        val newListId = (event as HistoryUiEvent.ListRecreated).newListId
        val items = listRepo.observeItemsForList(newListId).first()
        assertEquals(2, items.size)
        assertTrue(items.none { it.isChecked })
    }
}
