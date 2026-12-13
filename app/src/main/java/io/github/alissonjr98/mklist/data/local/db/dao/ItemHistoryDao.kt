package io.github.alissonjr98.mklist.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.alissonjr98.mklist.data.local.db.entity.ItemHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemHistoryDao {

    @Query(
        """
        SELECT * FROM item_history
        WHERE normalized_name LIKE '%' || :escapedNormalizedQuery || '%' ESCAPE '\'
        ORDER BY
            CASE WHEN normalized_name LIKE :escapedNormalizedQuery || '%' ESCAPE '\' THEN 0 ELSE 1 END,
            usage_count DESC,
            last_used_epoch_ms DESC
        LIMIT :limit
        """
    )
    fun observeSuggestions(escapedNormalizedQuery: String, limit: Int): Flow<List<ItemHistoryEntity>>

    @Query(
        """
        SELECT * FROM item_history
        ORDER BY usage_count DESC, last_used_epoch_ms DESC
        LIMIT :limit
        """
    )
    fun observeFrequent(limit: Int): Flow<List<ItemHistoryEntity>>

    @Query("SELECT * FROM item_history WHERE normalized_name = :normalizedName LIMIT 1")
    suspend fun getByNormalizedName(normalizedName: String): ItemHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ItemHistoryEntity): Long

    @Update
    suspend fun update(entity: ItemHistoryEntity)

    @Query("DELETE FROM item_history")
    suspend fun deleteAll()
}
