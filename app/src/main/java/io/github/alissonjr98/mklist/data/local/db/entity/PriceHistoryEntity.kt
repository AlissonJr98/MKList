package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "price_history",
    indices = [
        Index(value = ["normalized_name", "recorded_at_epoch_ms"])
    ]
)
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "normalized_name")
    val normalizedName: String,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "price_cents")
    val priceCents: Long,

    @ColumnInfo(name = "list_name")
    val listName: String,

    @ColumnInfo(name = "supermarket_name")
    val supermarketName: String? = null,

    @ColumnInfo(name = "recorded_at_epoch_ms")
    val recordedAtEpochMs: Long
)
