package io.github.alissonjr98.mklist.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.alissonjr98.mklist.data.local.db.dao.BarcodeProductDao
import io.github.alissonjr98.mklist.data.local.db.dao.ItemHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PriceHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PurchaseHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingItemDao
import io.github.alissonjr98.mklist.data.local.db.dao.ShoppingListDao
import io.github.alissonjr98.mklist.data.local.db.dao.SupermarketDao
import io.github.alissonjr98.mklist.data.local.db.entity.BarcodeProductEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ItemHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PriceHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.db.entity.SupermarketEntity

@Database(
    entities = [
        ShoppingListEntity::class,
        ShoppingItemEntity::class,
        ItemHistoryEntity::class,
        PurchaseHistoryEntity::class,
        PurchaseHistoryItemEntity::class,
        PriceHistoryEntity::class,
        SupermarketEntity::class,
        BarcodeProductEntity::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(MKListTypeConverters::class)
abstract class MKListDatabase : RoomDatabase() {
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun shoppingItemDao(): ShoppingItemDao
    abstract fun itemHistoryDao(): ItemHistoryDao
    abstract fun purchaseHistoryDao(): PurchaseHistoryDao
    abstract fun priceHistoryDao(): PriceHistoryDao
    abstract fun supermarketDao(): SupermarketDao
    abstract fun barcodeProductDao(): BarcodeProductDao

    companion object {
        const val DATABASE_NAME = "mklist_database"
    }
}
