package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit

@Entity(
    tableName = "item_history",
    indices = [
        Index(value = ["normalized_name"], unique = true),
        Index(value = ["usage_count"])
    ]
)
data class ItemHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "normalized_name")
    val normalizedName: String,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "last_category")
    val lastCategory: ItemCategory,

    @ColumnInfo(name = "last_unit")
    val lastUnit: ItemUnit,

    @ColumnInfo(name = "last_price_cents")
    val lastPriceCents: Long? = null,

    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null,

    @ColumnInfo(name = "usage_count")
    val usageCount: Int = 1,

    @ColumnInfo(name = "last_used_epoch_ms")
    val lastUsedEpochMs: Long
)
