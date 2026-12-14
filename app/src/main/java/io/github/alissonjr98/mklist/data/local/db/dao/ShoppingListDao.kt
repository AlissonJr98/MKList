package io.github.alissonjr98.mklist.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListWithItems
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {

    @Transaction
    @Query(
        """
        SELECT * FROM shopping_lists
        WHERE is_archived = :archived
        ORDER BY sort_order ASC, updated_at_epoch_ms DESC
        """
    )
    fun observeListsWithItems(archived: Boolean): Flow<List<ShoppingListWithItems>>

    @Transaction
    @Query("SELECT * FROM shopping_lists ORDER BY sort_order ASC, id ASC")
    suspend fun getAllListsWithItems(): List<ShoppingListWithItems>

    @Query("SELECT * FROM shopping_lists WHERE id = :listId")
    fun observeById(listId: Long): Flow<ShoppingListEntity?>

    @Query("SELECT * FROM shopping_lists WHERE id = :listId")
    suspend fun getById(listId: Long): ShoppingListEntity?

    @Query("SELECT * FROM shopping_lists WHERE cloud_id = :cloudId LIMIT 1")
    suspend fun getByCloudId(cloudId: String): ShoppingListEntity?

    @Query(
        """
        UPDATE shopping_lists
        SET cloud_id = :cloudId,
            invite_code = :inviteCode,
            is_shared = :isShared,
            members_summary = :membersSummary,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :listId
        """
    )
    suspend fun updateCloudMetadata(
        listId: Long,
        cloudId: String?,
        inviteCode: String?,
        isShared: Boolean,
        membersSummary: String,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE shopping_lists
        SET name = :name,
            budget_cents = :budgetCents,
            discount_cents = :discountCents,
            supermarket_name = :supermarketName,
            shopping_date_epoch_ms = :shoppingDateEpochMs,
            is_archived = :isArchived,
            invite_code = :inviteCode,
            is_shared = :isShared,
            members_summary = :membersSummary,
            updated_at_epoch_ms = :updatedAt
        WHERE id = :listId
        """
    )
    suspend fun applyCloudListUpdate(
        listId: Long,
        name: String,
        budgetCents: Long?,
        discountCents: Long,
        supermarketName: String?,
        shoppingDateEpochMs: Long?,
        isArchived: Boolean,
        inviteCode: String?,
        isShared: Boolean,
        membersSummary: String,
        updatedAt: Long
    )

    @Query(
        """
        SELECT * FROM shopping_lists
        WHERE LOWER(TRIM(supermarket_name)) = LOWER(TRIM(:supermarketName))
        ORDER BY updated_at_epoch_ms DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestBySupermarketName(supermarketName: String): ShoppingListEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM shopping_lists")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ShoppingListEntity): Long

    @Query("UPDATE shopping_lists SET name = :newName, updated_at_epoch_ms = :updatedAt WHERE id = :listId")
    suspend fun rename(listId: Long, newName: String, updatedAt: Long)

    @Query("UPDATE shopping_lists SET is_archived = :archived, updated_at_epoch_ms = :updatedAt WHERE id = :listId")
    suspend fun setArchived(listId: Long, archived: Boolean, updatedAt: Long)

    @Query("UPDATE shopping_lists SET budget_cents = :budgetCents, updated_at_epoch_ms = :updatedAt WHERE id = :listId")
    suspend fun updateBudget(listId: Long, budgetCents: Long?, updatedAt: Long)

    @Query("UPDATE shopping_lists SET discount_cents = :discountCents, updated_at_epoch_ms = :updatedAt WHERE id = :listId")
    suspend fun updateDiscount(listId: Long, discountCents: Long, updatedAt: Long)

    @Query("SELECT * FROM shopping_lists WHERE is_archived = 0 ORDER BY updated_at_epoch_ms DESC, id DESC LIMIT 1")
    suspend fun getMostRecentActiveList(): ShoppingListEntity?

    @Query("UPDATE shopping_lists SET reminder_at_epoch_ms = :reminderAtEpochMs, updated_at_epoch_ms = :updatedAt WHERE id = :listId")
    suspend fun updateReminder(listId: Long, reminderAtEpochMs: Long?, updatedAt: Long)

    @Query("UPDATE shopping_lists SET updated_at_epoch_ms = :updatedAt WHERE id = :listId")
    suspend fun touchUpdatedAt(listId: Long, updatedAt: Long)

    @Query("DELETE FROM shopping_lists WHERE id = :listId")
    suspend fun deleteById(listId: Long)

    @Query("DELETE FROM shopping_lists")
    suspend fun deleteAll()
}
