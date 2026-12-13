package io.github.alissonjr98.mklist.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.PurchaseHistoryWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchaseHistoryDao {

    @Transaction
    @Query("SELECT * FROM purchase_history ORDER BY purchased_at_epoch_ms DESC")
    fun observeAllWithItems(): Flow<List<PurchaseHistoryWithItems>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchase(entity: PurchaseHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPurchaseItems(entities: List<PurchaseHistoryItemEntity>)

    @Query("DELETE FROM purchase_history WHERE id = :purchaseId")
    suspend fun deleteById(purchaseId: Long)
}
