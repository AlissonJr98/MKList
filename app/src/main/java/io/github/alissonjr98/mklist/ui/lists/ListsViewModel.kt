package io.github.alissonjr98.mklist.ui.lists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.AuthActionResult
import io.github.alissonjr98.mklist.domain.model.AuthUser
import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import io.github.alissonjr98.mklist.domain.model.Supermarket
import io.github.alissonjr98.mklist.domain.model.runDomainAction
import io.github.alissonjr98.mklist.domain.repository.AuthRepository
import io.github.alissonjr98.mklist.domain.repository.CloudSyncRepository
import io.github.alissonjr98.mklist.domain.repository.JoinCoupleResult
import io.github.alissonjr98.mklist.domain.repository.NearbySupermarketResult
import io.github.alissonjr98.mklist.domain.repository.ReminderScheduler
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.SupermarketRepository
import io.github.alissonjr98.mklist.domain.usecase.CreateShoppingListUseCase
import io.github.alissonjr98.mklist.domain.usecase.DuplicateShoppingListUseCase
import io.github.alissonjr98.mklist.domain.usecase.RenameShoppingListUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ListsTab { ACTIVE, ARCHIVED }

data class ListsUiState(
    val selectedTab: ListsTab = ListsTab.ACTIVE,
    val lists: List<ShoppingListSummary> = emptyList(),
    val isLoading: Boolean = true,
    val error: DomainError? = null
)

sealed interface ListsUiEvent {
    data class ListCreated(val listId: Long) : ListsUiEvent
    data class ListDuplicated(val newListId: Long) : ListsUiEvent
    data class ListArchivedChanged(val listId: Long, val archived: Boolean) : ListsUiEvent
    data object ListDeleted : ListsUiEvent
    data class JoinedSharedList(val listId: Long, val listName: String) : ListsUiEvent
    data class ShowError(val error: DomainError) : ListsUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ListsViewModel @Inject constructor(
    private val repository: ShoppingListRepository,
    private val supermarketRepository: SupermarketRepository,
    private val reminderScheduler: ReminderScheduler,
    private val authRepository: AuthRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val createListUseCase: CreateShoppingListUseCase,
    private val renameListUseCase: RenameShoppingListUseCase,
    private val duplicateListUseCase: DuplicateShoppingListUseCase
) : ViewModel() {

    val currentUser: StateFlow<AuthUser?> = authRepository.currentUser
    val isSyncing: StateFlow<Boolean> = cloudSyncRepository.isSyncing

    private val _joinCoupleBusy = MutableStateFlow(false)
    val joinCoupleBusy: StateFlow<Boolean> = _joinCoupleBusy.asStateFlow()
    private val _joinCoupleError = MutableStateFlow<String?>(null)
    val joinCoupleError: StateFlow<String?> = _joinCoupleError.asStateFlow()

    private val selectedTab = MutableStateFlow(ListsTab.ACTIVE)
    private val _events = Channel<ListsUiEvent>(Channel.BUFFERED)
    val events: Flow<ListsUiEvent> = _events.receiveAsFlow()

    private val _gpsState = MutableStateFlow<GpsLookupUiState>(GpsLookupUiState.Idle)
    val gpsState: StateFlow<GpsLookupUiState> = _gpsState.asStateFlow()

    private val _previousListForMarket = MutableStateFlow<ShoppingList?>(null)
    val previousListForMarket: StateFlow<ShoppingList?> = _previousListForMarket.asStateFlow()

    val recentSupermarkets: StateFlow<List<Supermarket>> =
        supermarketRepository.observeRecentSupermarkets(limit = 15)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val uiState: StateFlow<ListsUiState> = selectedTab
        .flatMapLatest { tab ->
            repository.observeListsWithSummary(archived = tab == ListsTab.ARCHIVED)
                .map { summaries ->
                    ListsUiState(
                        selectedTab = tab,
                        lists = summaries,
                        isLoading = false,
                        error = null
                    )
                }
                .catch { throwable ->
                    emit(
                        ListsUiState(
                            selectedTab = tab,
                            lists = emptyList(),
                            isLoading = false,
                            error = DomainError.Unexpected(throwable)
                        )
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ListsUiState()
        )

    fun selectTab(tab: ListsTab) {
        selectedTab.value = tab
    }

    fun resetCreateSheetState() {
        _gpsState.value = GpsLookupUiState.Idle
        _previousListForMarket.value = null
    }

    fun onSupermarketSelectionChanged(marketName: String) {
        val clean = marketName.trim()
        if (clean.length < 2) {
            _previousListForMarket.value = null
            return
        }
        viewModelScope.launch {
            _previousListForMarket.value = runCatching {
                repository.getLatestListForSupermarket(clean)
            }.getOrNull()
        }
    }

    fun searchNearbySupermarkets() {
        viewModelScope.launch {
            _gpsState.value = GpsLookupUiState.Loading
            _gpsState.value = when (val result = supermarketRepository.findNearbySupermarkets()) {
                is NearbySupermarketResult.Success -> GpsLookupUiState.Found(result.supermarkets)
                NearbySupermarketResult.PermissionDenied ->
                    GpsLookupUiState.Error(R.string.lists_gps_permission_denied)
                NearbySupermarketResult.LocationDisabled ->
                    GpsLookupUiState.Error(R.string.lists_gps_disabled)
                NearbySupermarketResult.NoResults ->
                    GpsLookupUiState.Error(R.string.lists_gps_no_results)
                NearbySupermarketResult.NetworkError ->
                    GpsLookupUiState.Error(R.string.lists_gps_network_error)
            }
        }
    }

    fun createList(
        rawName: String,
        supermarketName: String? = null,
        shoppingDateEpochMs: Long? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        address: String = "",
        copyFromListId: Long? = null
    ) {
        viewModelScope.launch {
            when (
                val result = createListUseCase(
                    rawName = rawName,
                    supermarketName = supermarketName,
                    shoppingDateEpochMs = shoppingDateEpochMs,
                    copyFromListId = copyFromListId
                )
            ) {
                is AppResult.Success -> {
                    if (!supermarketName.isNullOrBlank()) {
                        runCatching {
                            supermarketRepository.recordSupermarketUsage(
                                name = supermarketName,
                                latitude = latitude,
                                longitude = longitude,
                                address = address
                            )
                        }
                    }
                    _events.send(ListsUiEvent.ListCreated(result.data))
                }
                is AppResult.Error -> _events.send(ListsUiEvent.ShowError(result.error))
            }
        }
    }

    fun renameList(listId: Long, rawNewName: String) {
        viewModelScope.launch {
            when (val result = renameListUseCase(listId, rawNewName)) {
                is AppResult.Success -> Unit
                is AppResult.Error -> _events.send(ListsUiEvent.ShowError(result.error))
            }
        }
    }

    fun duplicateList(sourceListId: Long, rawNewName: String) {
        viewModelScope.launch {
            when (val result = duplicateListUseCase(sourceListId, rawNewName)) {
                is AppResult.Success -> _events.send(ListsUiEvent.ListDuplicated(result.data))
                is AppResult.Error -> _events.send(ListsUiEvent.ShowError(result.error))
            }
        }
    }

    fun setArchived(listId: Long, archived: Boolean) {
        viewModelScope.launch {
            when (val result = runDomainAction { repository.setArchived(listId, archived) }) {
                is AppResult.Success -> _events.send(ListsUiEvent.ListArchivedChanged(listId, archived))
                is AppResult.Error -> _events.send(ListsUiEvent.ShowError(result.error))
            }
        }
    }

    fun deleteList(listId: Long) {
        viewModelScope.launch {
            when (val result = runDomainAction {
                reminderScheduler.cancelReminder(listId)
                repository.deleteList(listId)
            }) {
                is AppResult.Success -> _events.send(ListsUiEvent.ListDeleted)
                is AppResult.Error -> _events.send(ListsUiEvent.ShowError(result.error))
            }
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

    fun clearJoinError() {
        _joinCoupleError.value = null
    }

    fun joinCoupleList(code: String, invalidCodeMsg: String, genericErrMsg: String) {
        viewModelScope.launch {
            _joinCoupleBusy.value = true
            _joinCoupleError.value = null
            when (val res = cloudSyncRepository.joinByInviteCode(code)) {
                is JoinCoupleResult.Success -> {
                    _events.send(ListsUiEvent.JoinedSharedList(res.localListId, res.listName))
                }
                JoinCoupleResult.NotSignedIn -> {
                    _joinCoupleError.value = genericErrMsg
                }
                JoinCoupleResult.InvalidOrExpiredCode -> {
                    _joinCoupleError.value = invalidCodeMsg
                }
                is JoinCoupleResult.Error -> {
                    _joinCoupleError.value = res.message ?: genericErrMsg
                }
            }
            _joinCoupleBusy.value = false
        }
    }
}
