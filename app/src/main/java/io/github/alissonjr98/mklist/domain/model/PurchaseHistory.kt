package io.github.alissonjr98.mklist.domain.model

data class PurchaseRecord(
    val id: Long = 0L,
    val listName: String,
    val purchasedAtEpochMs: Long,
    val totalItemsCount: Int,
    val totalSpentCents: Long,
    val items: List<PurchaseRecordItem> = emptyList()
)

data class PurchaseRecordItem(
    val id: Long = 0L,
    val purchaseId: Long = 0L,
    val name: String,
    val quantity: Double,
    val unit: ItemUnit,
    val category: ItemCategory,
    val priceCents: Long?
)
