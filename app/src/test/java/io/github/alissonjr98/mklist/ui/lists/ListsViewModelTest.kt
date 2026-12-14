package io.github.alissonjr98.mklist.ui.lists

import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.usecase.CreateShoppingListUseCase
import io.github.alissonjr98.mklist.domain.usecase.DuplicateShoppingListUseCase
import io.github.alissonjr98.mklist.domain.usecase.RenameShoppingListUseCase
import io.github.alissonjr98.mklist.testutil.FakeAuthRepository
import io.github.alissonjr98.mklist.testutil.FakeCloudSyncRepository
import io.github.alissonjr98.mklist.testutil.FakeReminderScheduler
import io.github.alissonjr98.mklist.testutil.FakeShoppingListRepository
import io.github.alissonjr98.mklist.testutil.FakeSupermarketRepository
import io.github.alissonjr98.mklist.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ListsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var repository: FakeShoppingListRepository
    private lateinit var supermarketRepository: FakeSupermarketRepository
    private lateinit var reminderScheduler: FakeReminderScheduler
    private lateinit var viewModel: ListsViewModel

    @Before
    fun setup() {
        repository = FakeShoppingListRepository()
        supermarketRepository = FakeSupermarketRepository()
        reminderScheduler = FakeReminderScheduler()
        viewModel = ListsViewModel(
            repository = repository,
            supermarketRepository = supermarketRepository,
            reminderScheduler = reminderScheduler,
            authRepository = FakeAuthRepository(),
            cloudSyncRepository = FakeCloudSyncRepository(),
            createListUseCase = CreateShoppingListUseCase(repository),
            renameListUseCase = RenameShoppingListUseCase(repository),
            duplicateListUseCase = DuplicateShoppingListUseCase(repository)
        )
    }

    @Test
    fun createList_withBlankNameEmitsValidationError() = runTest {
        viewModel.createList("   ")

        val event = viewModel.events.first()
        assertEquals(ListsUiEvent.ShowError(DomainError.ListNameEmpty), event)
    }

    @Test
    fun createArchiveAndSwitchTabs_updatesUiStateProperly() = runTest {
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.createList("Mercado do mês")
        val createdEvent = viewModel.events.first()
        assertTrue(createdEvent is ListsUiEvent.ListCreated)
        val listId = (createdEvent as ListsUiEvent.ListCreated).listId

        assertEquals(1, viewModel.uiState.value.lists.size)
        assertEquals("Mercado do mês", viewModel.uiState.value.lists.first().list.name)

        viewModel.setArchived(listId, true)
        assertEquals(0, viewModel.uiState.value.lists.size)

        viewModel.selectTab(ListsTab.ARCHIVED)
        assertEquals(1, viewModel.uiState.value.lists.size)

        collector.cancel()
    }

    @Test
    fun createSupermarketList_recordsSupermarketAndFindsPreviousForRepeat() = runTest {
        viewModel.createList(
            rawName = "Atacadão • 13/12/2026",
            supermarketName = "Atacadão",
            shoppingDateEpochMs = 1_700_000_000_000L,
            latitude = -23.55,
            longitude = -46.63
        )
        val created = viewModel.events.first()
        assertTrue(created is ListsUiEvent.ListCreated)
        assertEquals(1, supermarketRepository.recent.value.size)
        assertEquals("Atacadão", supermarketRepository.recent.value.first().displayName)

        viewModel.onSupermarketSelectionChanged("Atacadão")
        assertEquals("Atacadão • 13/12/2026", viewModel.previousListForMarket.value?.name)
    }
}
