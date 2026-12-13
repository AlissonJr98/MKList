package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeAutocompleteSuggestions(query: String, limit: Int = 8): Flow<List<ItemHistoryEntry>>
    fun observeFrequentItems(limit: Int = 30): Flow<List<ItemHistoryEntry>>
    fun observePurchaseHistory(): Flow<List<PurchaseRecord>>
    suspend fun deletePurchaseRecord(purchaseId: Long)
    suspend fun clearItemHistory()
}
