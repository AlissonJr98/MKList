package io.github.alissonjr98.mklist.domain.model

data class ItemHistoryEntry(
    val id: Long = 0L,
    val normalizedName: String,
    val displayName: String,
    val lastCategory: ItemCategory,
    val lastUnit: ItemUnit,
    val lastPriceCents: Long?,
    val photoPath: String? = null,
    val usageCount: Int,
    val lastUsedEpochMs: Long
)
