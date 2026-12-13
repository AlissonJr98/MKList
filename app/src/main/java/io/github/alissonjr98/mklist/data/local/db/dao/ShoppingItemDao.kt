package io.github.alissonjr98.mklist.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingItemDao {

    @Query(
        """
        SELECT * FROM shopping_items
        WHERE list_id = :listId
        ORDER BY is_checked ASC, sort_order ASC, id ASC
        """
    )
    fun observeByListId(listId: Long): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE list_id = :listId ORDER BY sort_order ASC, id ASC")
    suspend fun getByListId(listId: Long): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_items WHERE list_id = :listId AND is_checked = 1 ORDER BY sort_order ASC, id ASC")
    suspend fun getCheckedByListId(listId: Long): List<ShoppingItemEntity>

    @Query("SELECT * FROM shopping_items WHERE id = :itemId")
    suspend fun getById(itemId: Long): ShoppingItemEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM shopping_items WHERE list_id = :listId")
    suspend fun getMaxSortOrder(listId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ShoppingItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ShoppingItemEntity>): List<Long>

    @Update
    suspend fun update(entity: ShoppingItemEntity)

    @Query("UPDATE shopping_items SET is_checked = :checked, updated_at_epoch_ms = :updatedAt WHERE id = :itemId")
    suspend fun setChecked(itemId: Long, checked: Boolean, updatedAt: Long)

    @Query("UPDATE shopping_items SET quantity = :quantity, updated_at_epoch_ms = :updatedAt WHERE id = :itemId")
    suspend fun updateQuantity(itemId: Long, quantity: Double, updatedAt: Long)

    @Query("UPDATE shopping_items SET sort_order = :sortOrder, updated_at_epoch_ms = :updatedAt WHERE id = :itemId AND list_id = :listId")
    suspend fun updateSortOrder(listId: Long, itemId: Long, sortOrder: Int, updatedAt: Long)

    @Query("DELETE FROM shopping_items WHERE id = :itemId")
    suspend fun deleteById(itemId: Long)

    @Query("DELETE FROM shopping_items WHERE list_id = :listId AND is_checked = 1")
    suspend fun deleteCheckedByListId(listId: Long): Int
}
