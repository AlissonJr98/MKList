package io.github.alissonjr98.mklist.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.alissonjr98.mklist.data.local.db.entity.PriceHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceHistoryDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PriceHistoryEntity): Long

    @Query(
        """
        SELECT * FROM price_history
        WHERE normalized_name = :normalizedName
        ORDER BY recorded_at_epoch_ms DESC, id DESC
        """
    )
    suspend fun getByNormalizedName(normalizedName: String): List<PriceHistoryEntity>

    @Query(
        """
        SELECT * FROM price_history
        WHERE normalized_name = :normalizedName
        ORDER BY recorded_at_epoch_ms DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestForItem(normalizedName: String): PriceHistoryEntity?

    @Query("SELECT * FROM price_history ORDER BY recorded_at_epoch_ms DESC, id DESC")
    fun observeAll(): Flow<List<PriceHistoryEntity>>
}
