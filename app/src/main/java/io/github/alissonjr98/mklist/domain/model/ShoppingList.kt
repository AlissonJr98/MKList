package io.github.alissonjr98.mklist.domain.model

data class ShoppingList(
    val id: Long = 0L,
    val name: String,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val budgetCents: Long? = null,
    val discountCents: Long = 0L,
    val supermarketName: String? = null,
    val shoppingDateEpochMs: Long? = null,
    val cloudId: String? = null,
    val inviteCode: String? = null,
    val isShared: Boolean = false,
    val membersSummary: String = "",
    val reminderAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

data class ShoppingListSummary(
    val list: ShoppingList,
    val totalItemsCount: Int,
    val checkedItemsCount: Int,
    val estimatedTotalCents: Long,
    val checkedTotalCents: Long
) {
    val progress: Float
        get() = if (totalItemsCount <= 0) 0f else checkedItemsCount.toFloat() / totalItemsCount.toFloat()
}
