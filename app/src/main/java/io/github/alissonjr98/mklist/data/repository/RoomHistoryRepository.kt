package io.github.alissonjr98.mklist.data.repository

import io.github.alissonjr98.mklist.data.local.db.dao.ItemHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PriceHistoryDao
import io.github.alissonjr98.mklist.data.local.db.dao.PurchaseHistoryDao
import io.github.alissonjr98.mklist.data.local.mapper.toDomain
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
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
    private val purchaseHistoryDao: PurchaseHistoryDao,
    private val priceHistoryDao: PriceHistoryDao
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

    override fun observeAllPriceHistory(): Flow<List<PriceHistoryEntry>> =
        priceHistoryDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getPriceHistoryForItem(rawItemName: String): List<PriceHistoryEntry> {
        val normalized = TextNormalizer.normalizeItemName(rawItemName)
        if (normalized.isEmpty()) return emptyList()
        return priceHistoryDao.getByNormalizedName(normalized).map { it.toDomain() }
    }

    override fun observeLatestPricesByNormalizedName(): Flow<Map<String, PriceHistoryEntry>> =
        priceHistoryDao.observeAll().map { entities ->
            val result = LinkedHashMap<String, PriceHistoryEntry>()
            for (entity in entities) {
                // Lista ja vem ordenada por recorded_at_epoch_ms DESC; primeiro registro e o mais recente
                if (!result.containsKey(entity.normalizedName)) {
                    result[entity.normalizedName] = entity.toDomain()
                }
            }
            result
        }

    override suspend fun getPriceComparison(rawItemName: String): PriceComparison? {
        val normalized = TextNormalizer.normalizeItemName(rawItemName)
        if (normalized.isEmpty()) return null
        val records = priceHistoryDao.getByNormalizedName(normalized)
        if (records.isEmpty()) return null

        val latest = records.first()
        val lowestRecord = records.minBy { it.priceCents }
        val highest = records.maxOf { it.priceCents }
        return PriceComparison(
            normalizedName = normalized,
            displayName = latest.displayName,
            lastPriceCents = latest.priceCents,
            lastRecordedAtEpochMs = latest.recordedAtEpochMs,
            lastListName = latest.listName,
            lastSupermarketName = latest.supermarketName,
            lowestPriceCents = lowestRecord.priceCents,
            lowestSupermarketName = lowestRecord.supermarketName,
            lowestRecordedAtEpochMs = lowestRecord.recordedAtEpochMs,
            highestPriceCents = highest,
            recordsCount = records.size
        )
    }

    override suspend fun getItemHistoryByName(rawItemName: String): ItemHistoryEntry? {
        val normalized = TextNormalizer.normalizeItemName(rawItemName)
        if (normalized.isEmpty()) return null
        return itemHistoryDao.getByNormalizedName(normalized)?.toDomain()
    }

    override suspend fun deletePurchaseRecord(purchaseId: Long) {
        purchaseHistoryDao.deleteById(purchaseId)
    }

    override suspend fun clearItemHistory() {
        itemHistoryDao.deleteAll()
    }
}
