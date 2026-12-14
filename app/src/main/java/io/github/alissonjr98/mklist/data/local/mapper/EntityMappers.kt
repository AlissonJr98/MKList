package io.github.alissonjr98.mklist.data.local.mapper

import io.github.alissonjr98.mklist.data.local.db.entity.BarcodeProductEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ItemHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PriceHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryWithItems
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListWithItems
import io.github.alissonjr98.mklist.data.local.db.entity.SupermarketEntity
import io.github.alissonjr98.mklist.domain.model.BarcodeProduct
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.PurchaseRecordItem
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import io.github.alissonjr98.mklist.domain.model.Supermarket

fun ShoppingListEntity.toDomain(): ShoppingList = ShoppingList(
    id = id,
    name = name,
    isArchived = isArchived,
    sortOrder = sortOrder,
    budgetCents = budgetCents,
    discountCents = discountCents,
    supermarketName = supermarketName,
    shoppingDateEpochMs = shoppingDateEpochMs,
    cloudId = cloudId,
    inviteCode = inviteCode,
    isShared = isShared,
    membersSummary = membersSummary,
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
    discountCents = discountCents,
    supermarketName = supermarketName,
    shoppingDateEpochMs = shoppingDateEpochMs,
    cloudId = cloudId,
    inviteCode = inviteCode,
    isShared = isShared,
    membersSummary = membersSummary,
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
    cloudItemId = cloudItemId,
    addedByName = addedByName,
    checkedByName = checkedByName,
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
    cloudItemId = cloudItemId,
    addedByName = addedByName,
    checkedByName = checkedByName,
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
    supermarketName = supermarketName,
    recordedAtEpochMs = recordedAtEpochMs
)

fun SupermarketEntity.toDomain(): Supermarket = Supermarket(
    id = id,
    normalizedName = normalizedName,
    displayName = displayName,
    latitude = latitude,
    longitude = longitude,
    address = address,
    usageCount = usageCount,
    lastUsedEpochMs = lastUsedEpochMs
)

fun BarcodeProductEntity.toDomain(): BarcodeProduct = BarcodeProduct(
    barcode = barcode,
    name = name,
    brand = brand,
    category = category,
    unit = unit,
    defaultQuantity = defaultQuantity,
    photoPath = photoPath,
    updatedAtEpochMs = updatedAtEpochMs
)

fun BarcodeProduct.toEntity(): BarcodeProductEntity = BarcodeProductEntity(
    barcode = barcode,
    name = name,
    brand = brand,
    category = category,
    unit = unit,
    defaultQuantity = defaultQuantity,
    photoPath = photoPath,
    updatedAtEpochMs = updatedAtEpochMs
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
