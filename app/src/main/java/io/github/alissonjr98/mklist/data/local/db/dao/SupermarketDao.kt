package io.github.alissonjr98.mklist.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.github.alissonjr98.mklist.data.local.db.entity.SupermarketEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SupermarketDao {

    @Query("SELECT * FROM supermarkets ORDER BY last_used_epoch_ms DESC, usage_count DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<SupermarketEntity>>

    @Query("SELECT * FROM supermarkets WHERE latitude IS NOT NULL AND longitude IS NOT NULL")
    suspend fun getAllWithCoordinates(): List<SupermarketEntity>

    @Query("SELECT * FROM supermarkets WHERE normalized_name = :normalizedName LIMIT 1")
    suspend fun getByNormalizedName(normalizedName: String): SupermarketEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: SupermarketEntity): Long

    @Update
    suspend fun update(entity: SupermarketEntity)
}
