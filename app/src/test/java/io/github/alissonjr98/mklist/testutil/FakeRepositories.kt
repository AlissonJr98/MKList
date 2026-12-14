package io.github.alissonjr98.mklist.testutil

import io.github.alissonjr98.mklist.domain.model.AppLanguage
import io.github.alissonjr98.mklist.domain.model.AuthActionResult
import io.github.alissonjr98.mklist.domain.model.AuthUser
import io.github.alissonjr98.mklist.domain.model.BarcodeProduct
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.PurchaseRecordItem
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import io.github.alissonjr98.mklist.domain.model.Supermarket
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.model.ThemeMode
import io.github.alissonjr98.mklist.domain.model.UserPreferences
import io.github.alissonjr98.mklist.domain.repository.AuthRepository
import io.github.alissonjr98.mklist.domain.repository.BarcodeLookupResult
import io.github.alissonjr98.mklist.domain.repository.BarcodeProductRepository
import io.github.alissonjr98.mklist.domain.repository.CloudSyncRepository
import io.github.alissonjr98.mklist.domain.repository.CoupleInviteResult
import io.github.alissonjr98.mklist.domain.repository.HistoryRepository
import io.github.alissonjr98.mklist.domain.repository.JoinCoupleResult
import io.github.alissonjr98.mklist.domain.repository.NearbySupermarketResult
import io.github.alissonjr98.mklist.domain.repository.ReminderScheduler
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.SupermarketRepository
import io.github.alissonjr98.mklist.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class FakeShoppingListRepository : ShoppingListRepository {
    private var nextListId = 1L
    private var nextItemId = 1L
    private val lists = MutableStateFlow<List<ShoppingList>>(emptyList())
    private val items = MutableStateFlow<List<ShoppingItem>>(emptyList())
    val purchases = MutableStateFlow<List<PurchaseRecord>>(emptyList())

    override fun observeListsWithSummary(archived: Boolean): Flow<List<ShoppingListSummary>> =
        combine(lists, items) { allLists, allItems ->
            allLists.filter { it.isArchived == archived }.map { list ->
                val listItems = allItems.filter { it.listId == list.id }
                val estimated = listItems.fold(0L) { acc, i -> ShoppingItem.safeAddCents(acc, i.subtotalCents() ?: 0L) }
                val checked = listItems.filter { it.isChecked }
                val checkedTotal = checked.fold(0L) { acc, i -> ShoppingItem.safeAddCents(acc, i.subtotalCents() ?: 0L) }
                ShoppingListSummary(
                    list = list,
                    totalItemsCount = listItems.size,
                    checkedItemsCount = checked.size,
                    estimatedTotalCents = estimated,
                    checkedTotalCents = checkedTotal
                )
            }
        }

    override fun observeListById(listId: Long): Flow<ShoppingList?> =
        lists.map { all -> all.firstOrNull { it.id == listId } }

    override suspend fun getListById(listId: Long): ShoppingList? =
        lists.value.firstOrNull { it.id == listId }

    override suspend fun getLatestListForSupermarket(supermarketName: String): ShoppingList? =
        lists.value
            .filter { it.supermarketName?.equals(supermarketName.trim(), ignoreCase = true) == true }
            .maxByOrNull { it.id }

    override suspend fun createList(
        name: String,
        supermarketName: String?,
        shoppingDateEpochMs: Long?,
        copyFromListId: Long?
    ): Long {
        val id = nextListId++
        lists.value = lists.value + ShoppingList(
            id = id,
            name = name,
            supermarketName = supermarketName,
            shoppingDateEpochMs = shoppingDateEpochMs
        )
        if (copyFromListId != null) {
            val copied = items.value.filter { it.listId == copyFromListId }.map {
                it.copy(id = nextItemId++, listId = id, isChecked = false)
            }
            items.value = items.value + copied
        }
        return id
    }

    override suspend fun renameList(listId: Long, newName: String) {
        lists.value = lists.value.map { if (it.id == listId) it.copy(name = newName) else it }
    }

    override suspend fun duplicateList(listId: Long, newName: String): Long {
        val newId = createList(newName)
        val copied = items.value.filter { it.listId == listId }.map {
            it.copy(id = nextItemId++, listId = newId, isChecked = false)
        }
        items.value = items.value + copied
        return newId
    }

    override suspend fun setArchived(listId: Long, archived: Boolean) {
        lists.value = lists.value.map { if (it.id == listId) it.copy(isArchived = archived) else it }
    }

    override suspend fun updateBudget(listId: Long, budgetCents: Long?) {
        lists.value = lists.value.map { if (it.id == listId) it.copy(budgetCents = budgetCents) else it }
    }

    override suspend fun updateDiscount(listId: Long, discountCents: Long) {
        lists.value = lists.value.map { if (it.id == listId) it.copy(discountCents = discountCents) else it }
    }

    override suspend fun updateReminder(listId: Long, reminderAtEpochMs: Long?) {
        lists.value = lists.value.map { if (it.id == listId) it.copy(reminderAtEpochMs = reminderAtEpochMs) else it }
    }

    override suspend fun deleteList(listId: Long) {
        lists.value = lists.value.filterNot { it.id == listId }
        items.value = items.value.filterNot { it.listId == listId }
    }

    override fun observeItemsForList(listId: Long): Flow<List<ShoppingItem>> =
        items.map { all ->
            all.filter { it.listId == listId }
                .sortedWith(compareBy<ShoppingItem> { it.isChecked }.thenBy { it.sortOrder }.thenBy { it.id })
        }

    override suspend fun getItemById(itemId: Long): ShoppingItem? =
        items.value.firstOrNull { it.id == itemId }

    override suspend fun upsertItem(item: ShoppingItem): Long {
        val id = if (item.id == 0L) nextItemId++ else item.id
        items.value = items.value.filterNot { it.id == id } + item.copy(id = id)
        return id
    }

    override suspend fun setItemChecked(itemId: Long, checked: Boolean) {
        items.value = items.value.map { if (it.id == itemId) it.copy(isChecked = checked) else it }
    }

    override suspend fun updateItemQuantity(itemId: Long, quantity: Double) {
        items.value = items.value.map { if (it.id == itemId) it.copy(quantity = quantity) else it }
    }

    override suspend fun deleteItem(itemId: Long) {
        items.value = items.value.filterNot { it.id == itemId }
    }

    override suspend fun restoreItem(item: ShoppingItem): Long = upsertItem(item)

    override suspend fun reorderItems(listId: Long, orderedItemIds: List<Long>) {
        val orderMap = orderedItemIds.withIndex().associate { (index, id) -> id to index }
        items.value = items.value.map {
            val newOrder = orderMap[it.id]
            if (it.listId == listId && newOrder != null) it.copy(sortOrder = newOrder) else it
        }
    }

    override suspend fun clearCheckedItemsAndRecordHistory(listId: Long): Int {
        val list = getListById(listId) ?: return 0
        val checked = items.value.filter { it.listId == listId && it.isChecked }
        if (checked.isEmpty()) return 0
        val spent = checked.fold(0L) { acc, i -> ShoppingItem.safeAddCents(acc, i.subtotalCents() ?: 0L) }
        purchases.value = purchases.value + PurchaseRecord(
            id = (purchases.value.size + 1).toLong(),
            listName = list.name,
            purchasedAtEpochMs = 1_000L,
            totalItemsCount = checked.size,
            totalSpentCents = spent,
            items = checked.map {
                PurchaseRecordItem(
                    name = it.name,
                    quantity = it.quantity,
                    unit = it.unit,
                    category = it.category,
                    priceCents = it.estimatedPriceCents
                )
            }
        )
        items.value = items.value.filterNot { it.listId == listId && it.isChecked }
        return checked.size
    }

    override suspend fun getAllListsWithItems(): List<Pair<ShoppingList, List<ShoppingItem>>> =
        lists.value.map { list -> list to items.value.filter { it.listId == list.id } }

    override suspend fun replaceAllListsWithItems(data: List<Pair<ShoppingList, List<ShoppingItem>>>) {
        lists.value = emptyList()
        items.value = emptyList()
        data.forEach { (list, listItems) ->
            val id = createList(list.name)
            listItems.forEach { upsertItem(it.copy(id = 0L, listId = id)) }
        }
    }
}

class FakeHistoryRepository : HistoryRepository {
    val historyEntries = MutableStateFlow<List<ItemHistoryEntry>>(emptyList())
    val purchases = MutableStateFlow<List<PurchaseRecord>>(emptyList())
    val priceHistory = MutableStateFlow<List<PriceHistoryEntry>>(emptyList())

    override fun observeAutocompleteSuggestions(query: String, limit: Int): Flow<List<ItemHistoryEntry>> {
        val normalized = TextNormalizer.normalizeItemName(query)
        return historyEntries.map { entries ->
            if (normalized.isEmpty()) emptyList()
            else entries.filter { it.normalizedName.contains(normalized) }.take(limit)
        }
    }

    override fun observeFrequentItems(limit: Int): Flow<List<ItemHistoryEntry>> =
        historyEntries.map { entries -> entries.sortedByDescending { it.usageCount }.take(limit) }

    override fun observePurchaseHistory(): Flow<List<PurchaseRecord>> = purchases

    override fun observeAllPriceHistory(): Flow<List<PriceHistoryEntry>> = priceHistory

    override suspend fun getPriceHistoryForItem(rawItemName: String): List<PriceHistoryEntry> {
        val norm = TextNormalizer.normalizeItemName(rawItemName)
        return priceHistory.value
            .filter { it.normalizedName == norm }
            .sortedByDescending { it.recordedAtEpochMs }
    }

    override fun observeLatestPricesByNormalizedName(): Flow<Map<String, PriceHistoryEntry>> =
        priceHistory.map { entries ->
            entries.sortedByDescending { it.recordedAtEpochMs }
                .associateBy { it.normalizedName }
        }

    override suspend fun getPriceComparison(rawItemName: String): PriceComparison? {
        val norm = TextNormalizer.normalizeItemName(rawItemName)
        if (norm.isEmpty()) return null
        val matches = priceHistory.value
            .filter { it.normalizedName == norm }
            .sortedByDescending { it.recordedAtEpochMs }
        if (matches.isEmpty()) return null
        val latest = matches.first()
        val lowestRecord = matches.minBy { it.priceCents }
        return PriceComparison(
            normalizedName = norm,
            displayName = latest.displayName,
            lastPriceCents = latest.priceCents,
            lastRecordedAtEpochMs = latest.recordedAtEpochMs,
            lastListName = latest.listName,
            lastSupermarketName = latest.supermarketName,
            lowestPriceCents = lowestRecord.priceCents,
            lowestSupermarketName = lowestRecord.supermarketName,
            lowestRecordedAtEpochMs = lowestRecord.recordedAtEpochMs,
            highestPriceCents = matches.maxOf { it.priceCents },
            recordsCount = matches.size
        )
    }

    override suspend fun getItemHistoryByName(rawItemName: String): ItemHistoryEntry? {
        val norm = TextNormalizer.normalizeItemName(rawItemName)
        return historyEntries.value.firstOrNull { it.normalizedName == norm }
    }

    override suspend fun deletePurchaseRecord(purchaseId: Long) {
        purchases.value = purchases.value.filterNot { it.id == purchaseId }
    }

    override suspend fun clearItemHistory() {
        historyEntries.value = emptyList()
    }
}

class FakeUserPreferencesRepository : UserPreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setThemeMode(mode: ThemeMode) {
        state.value = state.value.copy(themeMode = mode)
    }

    override suspend fun setDynamicColorsEnabled(enabled: Boolean) {
        state.value = state.value.copy(dynamicColorsEnabled = enabled)
    }

    override suspend fun setLanguage(language: AppLanguage) {
        state.value = state.value.copy(language = language)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.value = state.value.copy(onboardingCompleted = completed)
    }

    override suspend fun setGroupByCategory(enabled: Boolean) {
        state.value = state.value.copy(groupByCategory = enabled)
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        state.value = state.value.copy(keepScreenOn = enabled)
    }

    override suspend fun toggleFavoriteCatalogId(productId: String) {
        val current = state.value.favoriteCatalogIds
        state.value = state.value.copy(
            favoriteCatalogIds = if (current.contains(productId)) current - productId else current + productId
        )
    }
}

class FakeReminderScheduler : ReminderScheduler {
    val scheduled = mutableMapOf<Long, Long>()
    val cancelled = mutableListOf<Long>()

    override fun scheduleReminder(listId: Long, triggerAtEpochMs: Long) {
        scheduled[listId] = triggerAtEpochMs
    }

    override fun cancelReminder(listId: Long) {
        scheduled.remove(listId)
        cancelled.add(listId)
    }
}

class FakeSupermarketRepository : SupermarketRepository {
    val recent = MutableStateFlow<List<Supermarket>>(emptyList())
    var nearbyResult: NearbySupermarketResult = NearbySupermarketResult.NoResults

    override fun observeRecentSupermarkets(limit: Int): Flow<List<Supermarket>> = recent

    override suspend fun recordSupermarketUsage(
        name: String,
        latitude: Double?,
        longitude: Double?,
        address: String
    ) {
        val norm = TextNormalizer.normalizeItemName(name)
        val existing = recent.value.firstOrNull { it.normalizedName == norm }
        recent.value = if (existing == null) {
            recent.value + Supermarket(
                id = (recent.value.size + 1).toLong(),
                normalizedName = norm,
                displayName = name,
                latitude = latitude,
                longitude = longitude,
                address = address
            )
        } else {
            recent.value.map {
                if (it.normalizedName == norm) it.copy(usageCount = it.usageCount + 1) else it
            }
        }
    }

    override suspend fun findNearbySupermarkets(): NearbySupermarketResult = nearbyResult
}

class FakeBarcodeProductRepository : BarcodeProductRepository {
    val products = mutableMapOf<String, BarcodeProduct>()
    var customLookup: ((String) -> BarcodeLookupResult)? = null

    override suspend fun lookupBarcode(rawBarcode: String): BarcodeLookupResult {
        customLookup?.let { return it(rawBarcode) }
        val existing = products[rawBarcode]
        return if (existing != null) {
            BarcodeLookupResult.FoundLocal(existing)
        } else {
            BarcodeLookupResult.NotFound(rawBarcode)
        }
    }

    override suspend fun saveBarcodeProduct(product: BarcodeProduct) {
        products[product.barcode] = product
    }
}

class FakeAuthRepository : AuthRepository {
    private val _user = MutableStateFlow<AuthUser?>(null)
    override val currentUser: StateFlow<AuthUser?> = _user

    override suspend fun signInWithEmail(email: String, password: String): AuthActionResult {
        val u = AuthUser(uid = "uid_1", displayName = "Alisson", email = email)
        _user.value = u
        return AuthActionResult.Success(u)
    }

    override suspend fun signUpWithEmail(displayName: String, email: String, password: String): AuthActionResult {
        val u = AuthUser(uid = "uid_1", displayName = displayName, email = email)
        _user.value = u
        return AuthActionResult.Success(u)
    }

    override suspend fun sendPasswordReset(email: String): AuthActionResult =
        AuthActionResult.Success(null)

    override suspend fun signInWithGoogleIdToken(idToken: String): AuthActionResult {
        val u = AuthUser(uid = "uid_g", displayName = "Alisson", email = "alisson@example.com")
        _user.value = u
        return AuthActionResult.Success(u)
    }

    override fun signOut() {
        _user.value = null
    }
}

class FakeCloudSyncRepository : CloudSyncRepository {
    override val isSyncing: StateFlow<Boolean> = MutableStateFlow(false)
    override fun startObservingUserLists() = Unit
    override fun stopObserving() = Unit
    override fun startObservingListItems(localListId: Long) = Unit
    override fun stopObservingListItems() = Unit
    override suspend fun enableCoupleMode(localListId: Long): CoupleInviteResult =
        CoupleInviteResult.Success("MK7K9P", "cloud_1")
    override suspend fun joinByInviteCode(rawCode: String): JoinCoupleResult =
        JoinCoupleResult.InvalidOrExpiredCode
    override suspend fun syncAllLocalListsToCloud(): Int = 0
    override fun pushListChangesAsync(localListId: Long) = Unit
    override fun pushItemUpsertAsync(localListId: Long, localItemId: Long) = Unit
    override fun pushItemDeleteAsync(cloudListId: String?, cloudItemId: String?) = Unit
}
