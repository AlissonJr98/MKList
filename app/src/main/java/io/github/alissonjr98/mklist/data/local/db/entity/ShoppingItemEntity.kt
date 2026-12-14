package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListEntity::class,
            parentColumns = ["id"],
            childColumns = ["list_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["list_id"]),
        Index(value = ["list_id", "is_checked", "sort_order"])
    ]
)
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "list_id")
    val listId: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "quantity")
    val quantity: Double = 1.0,

    @ColumnInfo(name = "unit")
    val unit: ItemUnit = ItemUnit.UNIT,

    @ColumnInfo(name = "category")
    val category: ItemCategory = ItemCategory.OTHER,

    @ColumnInfo(name = "estimated_price_cents")
    val estimatedPriceCents: Long? = null,

    @ColumnInfo(name = "note")
    val note: String = "",

    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null,

    @ColumnInfo(name = "is_checked")
    val isChecked: Boolean = false,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,

    @ColumnInfo(name = "cloud_item_id")
    val cloudItemId: String? = null,

    @ColumnInfo(name = "added_by_name")
    val addedByName: String? = null,

    @ColumnInfo(name = "checked_by_name")
    val checkedByName: String? = null,

    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,

    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
