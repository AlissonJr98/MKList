package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.ShoppingList
import io.github.alissonjr98.mklist.domain.model.ShoppingListSummary
import kotlinx.coroutines.flow.Flow

interface ShoppingListRepository {
    fun observeListsWithSummary(archived: Boolean): Flow<List<ShoppingListSummary>>
    fun observeListById(listId: Long): Flow<ShoppingList?>
    suspend fun getListById(listId: Long): ShoppingList?
    suspend fun getLatestListForSupermarket(supermarketName: String): ShoppingList?
    suspend fun createList(
        name: String,
        supermarketName: String? = null,
        shoppingDateEpochMs: Long? = null,
        copyFromListId: Long? = null
    ): Long
    suspend fun renameList(listId: Long, newName: String)
    suspend fun duplicateList(listId: Long, newName: String): Long
    suspend fun setArchived(listId: Long, archived: Boolean)
    suspend fun updateBudget(listId: Long, budgetCents: Long?)
    suspend fun updateDiscount(listId: Long, discountCents: Long)
    suspend fun updateReminder(listId: Long, reminderAtEpochMs: Long?)
    suspend fun deleteList(listId: Long)

    fun observeItemsForList(listId: Long): Flow<List<ShoppingItem>>
    suspend fun getItemById(itemId: Long): ShoppingItem?
    suspend fun upsertItem(item: ShoppingItem): Long
    suspend fun setItemChecked(itemId: Long, checked: Boolean)
    suspend fun updateItemQuantity(itemId: Long, quantity: Double)
    suspend fun deleteItem(itemId: Long)
    suspend fun restoreItem(item: ShoppingItem): Long
    suspend fun reorderItems(listId: Long, orderedItemIds: List<Long>)
    suspend fun clearCheckedItemsAndRecordHistory(listId: Long): Int

    suspend fun getAllListsWithItems(): List<Pair<ShoppingList, List<ShoppingItem>>>
    suspend fun replaceAllListsWithItems(data: List<Pair<ShoppingList, List<ShoppingItem>>>)
}
