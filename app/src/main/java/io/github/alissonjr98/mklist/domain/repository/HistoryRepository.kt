package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeAutocompleteSuggestions(query: String, limit: Int = 8): Flow<List<ItemHistoryEntry>>
    fun observeFrequentItems(limit: Int = 30): Flow<List<ItemHistoryEntry>>
    fun observePurchaseHistory(): Flow<List<PurchaseRecord>>
    fun observeAllPriceHistory(): Flow<List<PriceHistoryEntry>>
    fun observeLatestPricesByNormalizedName(): Flow<Map<String, PriceHistoryEntry>>
    suspend fun getPriceHistoryForItem(rawItemName: String): List<PriceHistoryEntry>
    suspend fun getPriceComparison(rawItemName: String): PriceComparison?
    suspend fun getItemHistoryByName(rawItemName: String): ItemHistoryEntry?
    suspend fun deletePurchaseRecord(purchaseId: Long)
    suspend fun clearItemHistory()
}
