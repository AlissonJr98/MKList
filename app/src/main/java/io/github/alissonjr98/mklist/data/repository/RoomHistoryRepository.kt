package io.github.alissonjr98.mklist.data.repository

import io.github.alissonjr98.mklist.data.local.db.dao.ItemHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PurchaseHistoryDao
import io.github.alissonjr98.mklist.data.local.mapper.toDomain
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomHistoryRepository @Inject constructor(
    private val itemHistoryDao: ItemHistoryDao,
    private val purchaseHistoryDao: PurchaseHistoryDao
) : HistoryRepository {

    override fun observeAutocompleteSuggestions(
        query: String,
        limit: Int
    ): Flow<List<ItemHistoryEntry>> {
        val safeLimit = limit.coerceIn(1, 50)
        val normalized = TextNormalizer.normalizeItemName(query)
        if (normalized.isEmpty()) {
            return flowOf(emptyList())
        }
        val escaped = TextNormalizer.escapeSqlLike(normalized)
        return itemHistoryDao.observeSuggestions(escaped, safeLimit).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeFrequentItems(limit: Int): Flow<List<ItemHistoryEntry>> {
        val safeLimit = limit.coerceIn(1, 100)
        return itemHistoryDao.observeFrequent(safeLimit).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observePurchaseHistory(): Flow<List<PurchaseRecord>> =
        purchaseHistoryDao.observeAllWithItems().map { records ->
            records.map { it.toDomain() }
        }

    override suspend fun deletePurchaseRecord(purchaseId: Long) {
        purchaseHistoryDao.deleteById(purchaseId)
    }

    override suspend fun clearItemHistory() {
        itemHistoryDao.deleteAll()
    }
}
