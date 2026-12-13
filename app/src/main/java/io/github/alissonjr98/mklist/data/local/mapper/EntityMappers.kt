package io.github.alissonjr98.mklist.data.local.mapper

import io.github.alissonjr98.mklist.data.local.db.entity.ItemHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PriceHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryWithItems
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListWithItems
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.PurchaseRecordItem
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary

fun ShoppingListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    name = name,
    isArchived = isArchived,
    sortOrder = sortOrder,
    budgetCents = budgetCents,
    reminderAtEpochMs = reminderAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun ShoppingList.toEntity(): ShoppingListEntity = ShoppingListEntity(
    id = id,
    name = name,
    isArchived = isArchived,
    sortOrder = sortOrder,
    budgetCents = budgetCents,
    reminderAtEpochMs = reminderAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun ShoppingItemEntity.toDomain(): ShoppingItem = ShoppingItem(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    category = category,
    estimatedPriceCents = estimatedPriceCents,
    note = note,
    photoPath = photoPath,
    isChecked = isChecked,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun ShoppingItem.toEntity(): ShoppingItemEntity = ShoppingItemEntity(
    id = id,
    listId = listId,
    name = name,
    quantity = quantity,
    unit = unit,
    category = category,
    estimatedPriceCents = estimatedPriceCents,
    note = note,
    photoPath = photoPath,
    isChecked = isChecked,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun ShoppingListWithItems.toSummary(): ShoppingListSummary {
    val domainItems = items.map { it.toDomain() }
    var checkedCount = 0
    var estimatedTotal = 0L
    var checkedTotal = 0L

    for (item in domainItems) {
        val subtotal = item.subtotalCents() ?: 0L
        estimatedTotal = safeAddCents(estimatedTotal, subtotal)
        if (item.isChecked) {
            checkedCount++
            checkedTotal = safeAddCents(checkedTotal, subtotal)
        }
    }

    return ShoppingListSummary(
        list = list.toDomain(),
        totalItemsCount = domainItems.size,
        checkedItemsCount = checkedCount,
        estimatedTotalCents = estimatedTotal,
        checkedTotalCents = checkedTotal
    )
}

fun ItemHistoryEntity.toDomain(): ItemHistoryEntry = ItemHistoryEntry(
    id = id,
    normalizedName = normalizedName,
    displayName = displayName,
    lastCategory = lastCategory,
    lastUnit = lastUnit,
    lastPriceCents = lastPriceCents,
    photoPath = photoPath,
    usageCount = usageCount,
    lastUsedEpochMs = lastUsedEpochMs
)

fun PriceHistoryEntity.toDomain(): PriceHistoryEntry = PriceHistoryEntry(
    id = id,
    normalizedName = normalizedName,
    displayName = displayName,
    priceCents = priceCents,
    listName = listName,
    recordedAtEpochMs = recordedAtEpochMs
)

fun PurchaseHistoryWithItems.toDomain(): PurchaseRecord = PurchaseRecord(
    id = purchase.id,
    listName = purchase.listName,
    purchasedAtEpochMs = purchase.purchasedAtEpochMs,
    totalItemsCount = purchase.totalItemsCount,
    totalSpentCents = purchase.totalSpentCents,
    items = items.map { it.toDomain() }
)

fun PurchaseHistoryItemEntity.toDomain(): PurchaseRecordItem = PurchaseRecordItem(
    id = id,
    purchaseId = purchaseId,
    name = name,
    quantity = quantity,
    unit = unit,
    category = category,
    priceCents = priceCents
)

fun safeAddCents(current: Long, delta: Long): Long =
    ShoppingItem.safeAddCents(current, delta)
