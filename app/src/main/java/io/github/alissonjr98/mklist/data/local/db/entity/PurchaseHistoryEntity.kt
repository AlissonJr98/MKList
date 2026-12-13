package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "purchase_history",
    indices = [
        Index(value = ["purchased_at_epoch_ms"])
    ]
)
data class PurchaseHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "list_name")
    val listName: String,

    @ColumnInfo(name = "purchased_at_epoch_ms")
    val purchasedAtEpochMs: Long,

    @ColumnInfo(name = "total_items_count")
    val totalItemsCount: Int,

    @ColumnInfo(name = "total_spent_cents")
    val totalSpentCents: Long
)
