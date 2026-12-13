package io.github.alissonjr98.mklist.data.local.db

import androidx.room.TypeConverter
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit

class MKListTypeConverters {

    @TypeConverter
    fun fromItemUnit(unit: ItemUnit): String = unit.storageKey

    @TypeConverter
    fun toItemUnit(value: String?): ItemUnit = ItemUnit.fromStorageKey(value)

    @TypeConverter
    fun fromItemCategory(category: ItemCategory): String = category.storageKey

    @TypeConverter
    fun toItemCategory(value: String?): ItemCategory = ItemCategory.fromStorageKey(value)
}
