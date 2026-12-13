package io.github.alissonjr98.mklist.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit

@Entity(tableName = "barcode_products")
data class BarcodeProductEntity(
    @PrimaryKey
    @ColumnInfo(name = "barcode")
    val barcode: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "brand")
    val brand: String = "",

    @ColumnInfo(name = "category")
    val category: ItemCategory = ItemCategory.OTHER,

    @ColumnInfo(name = "unit")
    val unit: ItemUnit = ItemUnit.UNIT,

    @ColumnInfo(name = "default_quantity")
    val defaultQuantity: Double = 1.0,

    @ColumnInfo(name = "photo_path")
    val photoPath: String? = null,

    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long
)
