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
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.mapper.safeAddCents
import io.github.alissonjr98.mklist.data.local.mapper.toDomain
import io.github.alissonjr98.mklist.data.local.mapper.toEntity
import io.github.alissonjr98.mklist.data.local.mapper.toSummary
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import io.github.alissonjr98.mklist.domain.repository.WidgetRefresher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomShoppingListRepository @Inject constructor(
    private val listDao: ShoppingListDao,
    private val itemDao: ShoppingItemDao,
    private val itemHistoryDao: ItemHistoryDao,
    private val purchaseHistoryDao: PurchaseHistoryDao,
    private val priceHistoryDao: PriceHistoryDao,
    private val transactionRunner: TransactionRunner,
    private val timeProvider: TimeProvider,
    private val widgetRefresher: WidgetRefresher
) : ShoppingListRepository {

    override fun observeListsWithSummary(archived: Boolean): Flow<List<ShoppingListSummary>> =
        listDao.observeListsWithItems(archived).map { lists ->
            lists.map { it.toSummary() }
        }

    override fun observeListById(listId: Long): Flow<ShoppingList?> =
        listDao.observeById(listId).map { it?.toDomain() }

    override suspend fun getListById(listId: Long): ShoppingList? =
        listDao.getById(listId)?.toDomain()

    override suspend fun getLatestListForSupermarket(supermarketName: String): ShoppingList? =
        listDao.getLatestBySupermarketName(supermarketName.trim())?.toDomain()

    override suspend fun createList(
        name: String,
        supermarketName: String?,
        shoppingDateEpochMs: Long?,
        copyFromListId: Long?
    ): Long = transactionRunner.runInTransaction {
        val now = timeProvider.nowEpochMs()
        val nextSortOrder = listDao.getMaxSortOrder() + 1
        val newListId = listDao.insert(
            ShoppingListEntity(
                name = name.trim(),
                isArchived = false,
                sortOrder = nextSortOrder,
                supermarketName = supermarketName?.trim()?.takeIf { it.isNotEmpty() },
                shoppingDateEpochMs = shoppingDateEpochMs,
                reminderAtEpochMs = null,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
        )
        if (copyFromListId != null) {
            val sourceItems = itemDao.getByListId(copyFromListId)
            if (sourceItems.isNotEmpty()) {
                val copied = sourceItems.mapIndexed { index, item ->
                    item.copy(
                        id = 0L,
                        listId = newListId,
                        isChecked = false,
                        sortOrder = index,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now
                    )
                }
                itemDao.insertAll(copied)
            }
        }
        newListId
    }.also { widgetRefresher.refreshWidgets() }

    override suspend fun renameList(listId: Long, newName: String) {
        listDao.rename(
            listId = listId,
            newName = newName.trim(),
            updatedAt = timeProvider.nowEpochMs()
        )
    }

    override suspend fun duplicateList(listId: Long, newName: String): Long =
        transactionRunner.runInTransaction {
            val now = timeProvider.nowEpochMs()
            val sourceItems = itemDao.getByListId(listId)
            val nextSortOrder = listDao.getMaxSortOrder() + 1

            val newListId = listDao.insert(
                ShoppingListEntity(
                    name = newName.trim(),
                    isArchived = false,
                    sortOrder = nextSortOrder,
                    reminderAtEpochMs = null,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now
                )
            )

            if (sourceItems.isNotEmpty()) {
                val copiedItems = sourceItems.mapIndexed { index, item ->
                    item.copy(
                        id = 0L,
                        listId = newListId,
                        isChecked = false,
                        sortOrder = index,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now
                    )
                }
                itemDao.insertAll(copiedItems)
            }
            newListId
        }

    override suspend fun setArchived(listId: Long, archived: Boolean) {
        listDao.setArchived(
            listId = listId,
            archived = archived,
            updatedAt = timeProvider.nowEpochMs()
        )
    }

    override suspend fun updateBudget(listId: Long, budgetCents: Long?) {
        listDao.updateBudget(
            listId = listId,
            budgetCents = budgetCents,
            updatedAt = timeProvider.nowEpochMs()
        )
    }

    override suspend fun updateDiscount(listId: Long, discountCents: Long) {
        listDao.updateDiscount(
            listId = listId,
            discountCents = discountCents.coerceAtLeast(0L),
            updatedAt = timeProvider.nowEpochMs()
        )
    }

    override suspend fun updateReminder(listId: Long, reminderAtEpochMs: Long?) {
        listDao.updateReminder(
            listId = listId,
            reminderAtEpochMs = reminderAtEpochMs,
            updatedAt = timeProvider.nowEpochMs()
        )
    }

    override suspend fun deleteList(listId: Long) {
        listDao.deleteById(listId)
    }

    override fun observeItemsForList(listId: Long): Flow<List<ShoppingItem>> =
        itemDao.observeByListId(listId).map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getItemById(itemId: Long): ShoppingItem? =
        itemDao.getById(itemId)?.toDomain()

    override suspend fun upsertItem(item: ShoppingItem): Long = transactionRunner.runInTransaction {
        val now = timeProvider.nowEpochMs()
        val isNew = item.id == 0L
        val sanitizedName = item.name.trim()
        val sanitizedNote = item.note.trim()

        val savedId = if (isNew) {
            val nextSortOrder = itemDao.getMaxSortOrder(item.listId) + 1
            itemDao.insert(
                item.copy(
                    name = sanitizedName,
                    note = sanitizedNote,
                    sortOrder = nextSortOrder,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now
                ).toEntity()
            )
        } else {
            val existing = itemDao.getById(item.id)
            val createdAt = existing?.createdAtEpochMs ?: now
            itemDao.update(
                item.copy(
                    name = sanitizedName,
                    note = sanitizedNote,
                    createdAtEpochMs = createdAt,
                    updatedAtEpochMs = now
                ).toEntity()
            )
            item.id
        }

        recordItemHistory(
            displayName = sanitizedName,
            item = item,
            nowEpochMs = now,
            incrementUsage = isNew
        )
        if (item.estimatedPriceCents != null && item.estimatedPriceCents > 0L) {
            val listEntity = listDao.getById(item.listId)
            recordPriceSnapshot(
                displayName = sanitizedName,
                priceCents = item.estimatedPriceCents,
                listName = listEntity?.name.orEmpty(),
                supermarketName = listEntity?.supermarketName,
                nowEpochMs = now
            )
        }
        listDao.touchUpdatedAt(item.listId, now)
        savedId
    }.also { widgetRefresher.refreshWidgets() }

    override suspend fun setItemChecked(itemId: Long, checked: Boolean) =
        transactionRunner.runInTransaction {
            val now = timeProvider.nowEpochMs()
            val item = itemDao.getById(itemId) ?: return@runInTransaction
            itemDao.setChecked(itemId = itemId, checked = checked, updatedAt = now)
            listDao.touchUpdatedAt(item.listId, now)
        }.also { widgetRefresher.refreshWidgets() }

    override suspend fun updateItemQuantity(itemId: Long, quantity: Double) =
        transactionRunner.runInTransaction {
            val now = timeProvider.nowEpochMs()
            val item = itemDao.getById(itemId) ?: return@runInTransaction
            itemDao.updateQuantity(itemId = itemId, quantity = quantity, updatedAt = now)
            listDao.touchUpdatedAt(item.listId, now)
        }.also { widgetRefresher.refreshWidgets() }

    override suspend fun deleteItem(itemId: Long) = transactionRunner.runInTransaction {
        val item = itemDao.getById(itemId) ?: return@runInTransaction
        itemDao.deleteById(itemId)
        listDao.touchUpdatedAt(item.listId, timeProvider.nowEpochMs())
    }.also { widgetRefresher.refreshWidgets() }

    override suspend fun restoreItem(item: ShoppingItem): Long = transactionRunner.runInTransaction {
        val now = timeProvider.nowEpochMs()
        val id = itemDao.insert(item.copy(updatedAtEpochMs = now).toEntity())
        listDao.touchUpdatedAt(item.listId, now)
        id
    }

    override suspend fun reorderItems(listId: Long, orderedItemIds: List<Long>) =
        transactionRunner.runInTransaction {
            val now = timeProvider.nowEpochMs()
            orderedItemIds.forEachIndexed { index, itemId ->
                itemDao.updateSortOrder(
                    listId = listId,
                    itemId = itemId,
                    sortOrder = index,
                    updatedAt = now
                )
            }
            listDao.touchUpdatedAt(listId, now)
        }

    override suspend fun clearCheckedItemsAndRecordHistory(listId: Long): Int =
        transactionRunner.runInTransaction {
            val list = listDao.getById(listId) ?: return@runInTransaction 0
            val checkedItems = itemDao.getCheckedByListId(listId)
            if (checkedItems.isEmpty()) return@runInTransaction 0

            val now = timeProvider.nowEpochMs()
            var totalSpentCents = 0L
            for (entity in checkedItems) {
                val subtotal = entity.toDomain().subtotalCents() ?: 0L
                totalSpentCents = safeAddCents(totalSpentCents, subtotal)
            }

            val purchaseId = purchaseHistoryDao.insertPurchase(
                PurchaseHistoryEntity(
                    listName = list.name,
                    purchasedAtEpochMs = now,
                    totalItemsCount = checkedItems.size,
                    totalSpentCents = totalSpentCents
                )
            )

            purchaseHistoryDao.insertPurchaseItems(
                checkedItems.map { item ->
                    PurchaseHistoryItemEntity(
                        purchaseId = purchaseId,
                        name = item.name,
                        quantity = item.quantity,
                        unit = item.unit,
                        category = item.category,
                        priceCents = item.estimatedPriceCents
                    )
                }
            )

            val deletedCount = itemDao.deleteCheckedByListId(listId)
            listDao.touchUpdatedAt(listId, now)
            deletedCount
        }.also { widgetRefresher.refreshWidgets() }

    override suspend fun getAllListsWithItems(): List<Pair<ShoppingList, List<ShoppingItem>>> =
        listDao.getAllListsWithItems().map { entry ->
            entry.list.toDomain() to entry.items.map { it.toDomain() }
        }

    override suspend fun replaceAllListsWithItems(data: List<Pair<ShoppingList, List<ShoppingItem>>>) =
        transactionRunner.runInTransaction {
            listDao.deleteAll()
            val now = timeProvider.nowEpochMs()
            data.forEachIndexed { listIndex, (list, items) ->
                val newListId = listDao.insert(
                    list.copy(
                        id = 0L,
                        sortOrder = listIndex,
                        createdAtEpochMs = if (list.createdAtEpochMs > 0L) list.createdAtEpochMs else now,
                        updatedAtEpochMs = if (list.updatedAtEpochMs > 0L) list.updatedAtEpochMs else now
                    ).toEntity()
                )
                if (items.isNotEmpty()) {
                    itemDao.insertAll(
                        items.mapIndexed { itemIndex, item ->
                            item.copy(
                                id = 0L,
                                listId = newListId,
                                sortOrder = itemIndex,
                                createdAtEpochMs = if (item.createdAtEpochMs > 0L) item.createdAtEpochMs else now,
                                updatedAtEpochMs = if (item.updatedAtEpochMs > 0L) item.updatedAtEpochMs else now
                            ).toEntity()
                        }
                    )
                }
            }
        }

    private suspend fun recordItemHistory(
        displayName: String,
        item: ShoppingItem,
        nowEpochMs: Long,
        incrementUsage: Boolean
    ) {
        val normalized = TextNormalizer.normalizeItemName(displayName)
        if (normalized.isEmpty()) return

        val existing = itemHistoryDao.getByNormalizedName(normalized)
        if (existing == null) {
            itemHistoryDao.insert(
                ItemHistoryEntity(
                    normalizedName = normalized,
                    displayName = displayName,
                    lastCategory = item.category,
                    lastUnit = item.unit,
                    lastPriceCents = item.estimatedPriceCents,
                    photoPath = item.photoPath,
                    usageCount = 1,
                    lastUsedEpochMs = nowEpochMs
                )
            )
        } else {
            itemHistoryDao.update(
                existing.copy(
                    displayName = displayName,
                    lastCategory = item.category,
                    lastUnit = item.unit,
                    lastPriceCents = item.estimatedPriceCents ?: existing.lastPriceCents,
                    photoPath = item.photoPath ?: existing.photoPath,
                    usageCount = if (incrementUsage) existing.usageCount + 1 else existing.usageCount,
                    lastUsedEpochMs = nowEpochMs
                )
            )
        }
    }

    private suspend fun recordPriceSnapshot(
        displayName: String,
        priceCents: Long,
        listName: String,
        supermarketName: String?,
        nowEpochMs: Long
    ) {
        val normalized = TextNormalizer.normalizeItemName(displayName)
        if (normalized.isEmpty() || priceCents <= 0L) return

        val latest = priceHistoryDao.getLatestForItem(normalized)
        val samePriceRecently = latest != null &&
            latest.priceCents == priceCents &&
            latest.listName == listName &&
            latest.supermarketName == supermarketName &&
            (nowEpochMs - latest.recordedAtEpochMs) < DUPLICATE_PRICE_WINDOW_MS

        if (!samePriceRecently) {
            priceHistoryDao.insert(
                PriceHistoryEntity(
                    normalizedName = normalized,
                    displayName = displayName,
                    priceCents = priceCents,
                    listName = listName,
                    supermarketName = supermarketName,
                    recordedAtEpochMs = nowEpochMs
                )
            )
        }
    }

    companion object {
        private const val DUPLICATE_PRICE_WINDOW_MS = 60L * 60L * 1000L // 1 hora
    }
}
