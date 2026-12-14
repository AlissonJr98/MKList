package io.github.alissonjr98.mklist.data.repository

import io.github.alissonjr98.mklist.data.local.db.TransactionRunner
import io.github.alissonjr98.mklist.data.local.db.dao.ItemHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PriceHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PurchaseHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingItemDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingListDao
import io.github.alissonjr98.mklist.data.local.db.entity.ItemHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PriceHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryWithItems
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListWithItems
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import io.github.alissonjr98.mklist.domain.repository.WidgetRefresher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RoomShoppingListRepositoryTest {

    private lateinit var listDao: FakeShoppingListDao
    private lateinit var itemDao: FakeShoppingItemDao
    private lateinit var itemHistoryDao: FakeItemHistoryDao
    private lateinit var purchaseHistoryDao: FakePurchaseHistoryDao
    private lateinit var priceHistoryDao: FakePriceHistoryDao
    private lateinit var repository: RoomShoppingListRepository
    private var fakeClockMs = 10_000L

    @Before
    fun setup() {
        listDao = FakeShoppingListDao()
        itemDao = FakeShoppingItemDao(listDao)
        itemHistoryDao = FakeItemHistoryDao()
        purchaseHistoryDao = FakePurchaseHistoryDao()
        priceHistoryDao = FakePriceHistoryDao()

        val immediateTransactionRunner = object : TransactionRunner {
            override suspend fun <T> runInTransaction(block: suspend () -> T): T = block()
        }
        val fakeTimeProvider = object : TimeProvider {
            override fun nowEpochMs(): Long = fakeClockMs
        }

        repository = RoomShoppingListRepository(
            listDao = listDao,
            itemDao = itemDao,
            itemHistoryDao = itemHistoryDao,
            purchaseHistoryDao = purchaseHistoryDao,
            priceHistoryDao = priceHistoryDao,
            transactionRunner = immediateTransactionRunner,
            timeProvider = fakeTimeProvider,
            widgetRefresher = WidgetRefresher {}
        )
    }

    @Test
    fun upsertItem_recordsAndIncrementsItemHistory() = runTest {
        val listId = repository.createList("Mercado")

        repository.upsertItem(
            ShoppingItem(
                listId = listId,
                name = "  Café Torrado  ",
                quantity = 1.0,
                unit = ItemUnit.PACK,
                category = ItemCategory.GROCERY,
                estimatedPriceCents = 1890L
            )
        )
        fakeClockMs += 5_000L
        repository.upsertItem(
            ShoppingItem(
                listId = listId,
                name = "cafe torrado",
                quantity = 2.0,
                unit = ItemUnit.PACK,
                category = ItemCategory.GROCERY,
                estimatedPriceCents = 1990L
            )
        )

        val history = itemHistoryDao.getByNormalizedName("cafe torrado")
        assertEquals(2, history?.usageCount)
        assertEquals(1990L, history?.lastPriceCents)
        assertEquals("cafe torrado", history?.displayName)
    }

    @Test
    fun duplicateList_copiesAllItemsResettingCheckedStatus() = runTest {
        val originalId = repository.createList("Churrasco")
        val item1Id = repository.upsertItem(
            ShoppingItem(listId = originalId, name = "Picanha", quantity = 2.0, unit = ItemUnit.KG, category = ItemCategory.BUTCHER, estimatedPriceCents = 7000L)
        )
        repository.setItemChecked(item1Id, true)
        repository.upsertItem(
            ShoppingItem(listId = originalId, name = "Carvão", quantity = 1.0, unit = ItemUnit.PACK, category = ItemCategory.OTHER, estimatedPriceCents = 2500L)
        )

        val copyId = repository.duplicateList(originalId, "Churrasco 2")
        val copiedItems = repository.observeItemsForList(copyId).first()

        assertEquals(2, copiedItems.size)
        assertTrue(copiedItems.none { it.isChecked })
        assertEquals(listOf("Picanha", "Carvão"), copiedItems.map { it.name })
    }

    @Test
    fun clearCheckedItemsAndRecordHistory_savesPurchaseAndDeletesOnlyChecked() = runTest {
        val listId = repository.createList("Feira")
        val bananaId = repository.upsertItem(
            ShoppingItem(listId = listId, name = "Banana", quantity = 2.0, unit = ItemUnit.KG, category = ItemCategory.PRODUCE, estimatedPriceCents = 600L)
        )
        repository.upsertItem(
            ShoppingItem(listId = listId, name = "Maçã", quantity = 1.0, unit = ItemUnit.KG, category = ItemCategory.PRODUCE, estimatedPriceCents = 900L)
        )
        repository.setItemChecked(bananaId, true)

        val clearedCount = repository.clearCheckedItemsAndRecordHistory(listId)

        assertEquals(1, clearedCount)
        val remaining = repository.observeItemsForList(listId).first()
        assertEquals(1, remaining.size)
        assertEquals("Maçã", remaining.first().name)
        assertFalse(remaining.first().isChecked)

        val purchases = purchaseHistoryDao.observeAllWithItems().first()
        assertEquals(1, purchases.size)
        assertEquals("Feira", purchases.first().purchase.listName)
        assertEquals(1200L, purchases.first().purchase.totalSpentCents)
        assertEquals(1, purchases.first().items.size)
    }

    @Test
    fun clearCheckedItemsAndRecordHistory_doesNothingWhenNoItemsChecked() = runTest {
        val listId = repository.createList("Padaria")
        repository.upsertItem(ShoppingItem(listId = listId, name = "Pão", quantity = 6.0))

        val clearedCount = repository.clearCheckedItemsAndRecordHistory(listId)

        assertEquals(0, clearedCount)
        assertTrue(purchaseHistoryDao.observeAllWithItems().first().isEmpty())
    }

    @Test
    fun reorderItems_updatesSortOrderInProvidedSequence() = runTest {
        val listId = repository.createList("Semanal")
        val id1 = repository.upsertItem(ShoppingItem(listId = listId, name = "A"))
        val id2 = repository.upsertItem(ShoppingItem(listId = listId, name = "B"))
        val id3 = repository.upsertItem(ShoppingItem(listId = listId, name = "C"))

        repository.reorderItems(listId, listOf(id3, id1, id2))
        val ordered = repository.observeItemsForList(listId).first()

        assertEquals(listOf("C", "A", "B"), ordered.map { it.name })
    }
}

private class FakeShoppingListDao : ShoppingListDao {
    private var nextId = 1L
    val lists = MutableStateFlow<List<ShoppingListEntity>>(emptyList())
    var itemProvider: (Long) -> List<ShoppingItemEntity> = { emptyList() }

    override fun observeListsWithItems(archived: Boolean): Flow<List<ShoppingListWithItems>> =
        lists.map { all ->
            all.filter { it.isArchived == archived }
                .sortedWith(compareBy<ShoppingListEntity> { it.sortOrder }.thenByDescending { it.updatedAtEpochMs })
                .map { ShoppingListWithItems(it, itemProvider(it.id)) }
        }

    override suspend fun getAllListsWithItems(): List<ShoppingListWithItems> =
        lists.value.map { ShoppingListWithItems(it, itemProvider(it.id)) }

    override fun observeById(listId: Long): Flow<ShoppingListEntity?> =
        lists.map { all -> all.firstOrNull { it.id == listId } }

    override suspend fun getById(listId: Long): ShoppingListEntity? =
        lists.value.firstOrNull { it.id == listId }

    override suspend fun getByCloudId(cloudId: String): ShoppingListEntity? =
        lists.value.firstOrNull { it.cloudId == cloudId }

    override suspend fun updateCloudMetadata(
        listId: Long,
        cloudId: String?,
        inviteCode: String?,
        isShared: Boolean,
        membersSummary: String,
        updatedAt: Long
    ) {
        lists.value = lists.value.map {
            if (it.id == listId) {
                it.copy(
                    cloudId = cloudId,
                    inviteCode = inviteCode,
                    isShared = isShared,
                    membersSummary = membersSummary,
                    updatedAtEpochMs = updatedAt
                )
            } else {
                it
            }
        }
    }

    override suspend fun applyCloudListUpdate(
        listId: Long,
        name: String,
        budgetCents: Long?,
        discountCents: Long,
        supermarketName: String?,
        shoppingDateEpochMs: Long?,
        isArchived: Boolean,
        inviteCode: String?,
        isShared: Boolean,
        membersSummary: String,
        updatedAt: Long
    ) {
        lists.value = lists.value.map {
            if (it.id == listId) {
                it.copy(
                    name = name,
                    budgetCents = budgetCents,
                    discountCents = discountCents,
                    supermarketName = supermarketName,
                    shoppingDateEpochMs = shoppingDateEpochMs,
                    isArchived = isArchived,
                    inviteCode = inviteCode,
                    isShared = isShared,
                    membersSummary = membersSummary,
                    updatedAtEpochMs = updatedAt
                )
            } else {
                it
            }
        }
    }

    override suspend fun getLatestBySupermarketName(supermarketName: String): ShoppingListEntity? =
        lists.value
            .filter { it.supermarketName?.trim()?.equals(supermarketName.trim(), ignoreCase = true) == true }
            .maxByOrNull { it.updatedAtEpochMs }

    override suspend fun getMaxSortOrder(): Int = lists.value.maxOfOrNull { it.sortOrder } ?: -1

    override suspend fun insert(entity: ShoppingListEntity): Long {
        val id = if (entity.id == 0L) nextId++ else entity.id
        lists.value = lists.value + entity.copy(id = id)
        return id
    }

    override suspend fun rename(listId: Long, newName: String, updatedAt: Long) {
        lists.value = lists.value.map {
            if (it.id == listId) it.copy(name = newName, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun setArchived(listId: Long, archived: Boolean, updatedAt: Long) {
        lists.value = lists.value.map {
            if (it.id == listId) it.copy(isArchived = archived, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun updateBudget(listId: Long, budgetCents: Long?, updatedAt: Long) {
        lists.value = lists.value.map {
            if (it.id == listId) it.copy(budgetCents = budgetCents, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun updateDiscount(listId: Long, discountCents: Long, updatedAt: Long) {
        lists.value = lists.value.map {
            if (it.id == listId) it.copy(discountCents = discountCents, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun getMostRecentActiveList(): ShoppingListEntity? =
        lists.value.filterNot { it.isArchived }.maxByOrNull { it.updatedAtEpochMs }

    override suspend fun updateReminder(listId: Long, reminderAtEpochMs: Long?, updatedAt: Long) {
        lists.value = lists.value.map {
            if (it.id == listId) it.copy(reminderAtEpochMs = reminderAtEpochMs, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun touchUpdatedAt(listId: Long, updatedAt: Long) {
        lists.value = lists.value.map {
            if (it.id == listId) it.copy(updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun deleteById(listId: Long) {
        lists.value = lists.value.filterNot { it.id == listId }
    }

    override suspend fun deleteAll() {
        lists.value = emptyList()
    }
}

private class FakeShoppingItemDao(listDao: FakeShoppingListDao) : ShoppingItemDao {
    private var nextId = 1L
    private val items = MutableStateFlow<List<ShoppingItemEntity>>(emptyList())

    init {
        listDao.itemProvider = { listId -> items.value.filter { it.listId == listId } }
    }

    override fun observeByListId(listId: Long): Flow<List<ShoppingItemEntity>> =
        items.map { all ->
            all.filter { it.listId == listId }
                .sortedWith(compareBy<ShoppingItemEntity> { it.isChecked }.thenBy { it.sortOrder }.thenBy { it.id })
        }

    override suspend fun getByListId(listId: Long): List<ShoppingItemEntity> =
        items.value.filter { it.listId == listId }.sortedWith(compareBy<ShoppingItemEntity> { it.sortOrder }.thenBy { it.id })

    override suspend fun getCheckedByListId(listId: Long): List<ShoppingItemEntity> =
        items.value.filter { it.listId == listId && it.isChecked }

    override suspend fun getById(itemId: Long): ShoppingItemEntity? =
        items.value.firstOrNull { it.id == itemId }

    override suspend fun getByCloudItemId(listId: Long, cloudItemId: String): ShoppingItemEntity? =
        items.value.firstOrNull { it.listId == listId && it.cloudItemId == cloudItemId }

    override suspend fun updateCloudItemId(itemId: Long, cloudItemId: String) {
        items.value = items.value.map { if (it.id == itemId) it.copy(cloudItemId = cloudItemId) else it }
    }

    override suspend fun setCheckedWithAuthor(
        itemId: Long,
        checked: Boolean,
        checkedByName: String?,
        updatedAt: Long
    ) {
        items.value = items.value.map {
            if (it.id == itemId) it.copy(isChecked = checked, checkedByName = checkedByName, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun getMaxSortOrder(listId: Long): Int =
        items.value.filter { it.listId == listId }.maxOfOrNull { it.sortOrder } ?: -1

    override suspend fun insert(entity: ShoppingItemEntity): Long {
        val id = if (entity.id == 0L) nextId++ else entity.id
        items.value = items.value.filterNot { it.id == id } + entity.copy(id = id)
        return id
    }

    override suspend fun insertAll(entities: List<ShoppingItemEntity>): List<Long> =
        entities.map { insert(it) }

    override suspend fun update(entity: ShoppingItemEntity) {
        items.value = items.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun setChecked(itemId: Long, checked: Boolean, updatedAt: Long) {
        items.value = items.value.map {
            if (it.id == itemId) it.copy(isChecked = checked, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun updateQuantity(itemId: Long, quantity: Double, updatedAt: Long) {
        items.value = items.value.map {
            if (it.id == itemId) it.copy(quantity = quantity, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun updateSortOrder(listId: Long, itemId: Long, sortOrder: Int, updatedAt: Long) {
        items.value = items.value.map {
            if (it.id == itemId && it.listId == listId) it.copy(sortOrder = sortOrder, updatedAtEpochMs = updatedAt) else it
        }
    }

    override suspend fun deleteById(itemId: Long) {
        items.value = items.value.filterNot { it.id == itemId }
    }

    override suspend fun deleteCheckedByListId(listId: Long): Int {
        val before = items.value.size
        items.value = items.value.filterNot { it.listId == listId && it.isChecked }
        return before - items.value.size
    }
}

private class FakeItemHistoryDao : ItemHistoryDao {
    private var nextId = 1L
    private val entries = MutableStateFlow<List<ItemHistoryEntity>>(emptyList())

    override fun observeSuggestions(escapedNormalizedQuery: String, limit: Int): Flow<List<ItemHistoryEntity>> =
        entries.map { all ->
            all.filter { it.normalizedName.contains(escapedNormalizedQuery) }
                .sortedByDescending { it.usageCount }
                .take(limit)
        }

    override fun observeFrequent(limit: Int): Flow<List<ItemHistoryEntity>> =
        entries.map { all -> all.sortedByDescending { it.usageCount }.take(limit) }

    override suspend fun getByNormalizedName(normalizedName: String): ItemHistoryEntity? =
        entries.value.firstOrNull { it.normalizedName == normalizedName }

    override suspend fun insert(entity: ItemHistoryEntity): Long {
        val id = if (entity.id == 0L) nextId++ else entity.id
        entries.value = entries.value.filterNot { it.normalizedName == entity.normalizedName } + entity.copy(id = id)
        return id
    }

    override suspend fun update(entity: ItemHistoryEntity) {
        entries.value = entries.value.map { if (it.id == entity.id) entity else it }
    }

    override suspend fun deleteAll() {
        entries.value = emptyList()
    }
}

private class FakePurchaseHistoryDao : PurchaseHistoryDao {
    private var nextPurchaseId = 1L
    private var nextItemId = 1L
    private val purchases = MutableStateFlow<List<PurchaseHistoryEntity>>(emptyList())
    private val purchaseItems = MutableStateFlow<List<PurchaseHistoryItemEntity>>(emptyList())

    override fun observeAllWithItems(): Flow<List<PurchaseHistoryWithItems>> =
        purchases.map { all ->
            all.sortedByDescending { it.purchasedAtEpochMs }.map { p ->
                PurchaseHistoryWithItems(p, purchaseItems.value.filter { it.purchaseId == p.id })
            }
        }

    override suspend fun insertPurchase(entity: PurchaseHistoryEntity): Long {
        val id = if (entity.id == 0L) nextPurchaseId++ else entity.id
        purchases.value = purchases.value + entity.copy(id = id)
        return id
    }

    override suspend fun insertPurchaseItems(entities: List<PurchaseHistoryItemEntity>) {
        val saved = entities.map { item ->
            val id = if (item.id == 0L) nextItemId++ else item.id
            item.copy(id = id)
        }
        purchaseItems.value = purchaseItems.value + saved
    }

    override suspend fun deleteById(purchaseId: Long) {
        purchases.value = purchases.value.filterNot { it.id == purchaseId }
        purchaseItems.value = purchaseItems.value.filterNot { it.purchaseId == purchaseId }
    }
}

private class FakePriceHistoryDao : PriceHistoryDao {
    private var nextId = 1L
    private val entries = MutableStateFlow<List<PriceHistoryEntity>>(emptyList())

    override suspend fun insert(entity: PriceHistoryEntity): Long {
        val id = if (entity.id == 0L) nextId++ else entity.id
        entries.value = entries.value + entity.copy(id = id)
        return id
    }

    override suspend fun getByNormalizedName(normalizedName: String): List<PriceHistoryEntity> =
        entries.value.filter { it.normalizedName == normalizedName }
            .sortedByDescending { it.recordedAtEpochMs }

    override suspend fun getLatestForItem(normalizedName: String): PriceHistoryEntity? =
        getByNormalizedName(normalizedName).firstOrNull()

    override fun observeAll(): Flow<List<PriceHistoryEntity>> =
        entries.map { all -> all.sortedByDescending { it.recordedAtEpochMs } }
}
