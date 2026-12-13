package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ShoppingListWithItems(
    @Embedded val list: ShoppingListEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "list_id"
    )
    val items: List<ShoppingItemEntity>
)

data class PurchaseHistoryWithItems(
    @Embedded val purchase: PurchaseHistoryEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "purchase_id"
    )
    val items: List<PurchaseHistoryItemEntity>
)
