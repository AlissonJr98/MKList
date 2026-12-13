package io.github.alissonjr98.mklist.domain.usecase

import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import io.github.alissonjr98.mklist.domain.model.runDomainAction
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import javax.inject.Inject

class SaveShoppingItemUseCase @Inject constructor(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(
        itemId: Long = 0L,
        listId: Long,
        rawName: String,
        quantity: Double,
        unit: ItemUnit,
        category: ItemCategory,
        estimatedPriceCents: Long?,
        rawNote: String,
        photoPath: String? = null,
        isChecked: Boolean = false,
        sortOrder: Int = 0
    ): AppResult<Long> {
        val validName = when (val res = InputValidators.validateItemName(rawName)) {
            is AppResult.Error -> return res
            is AppResult.Success -> res.data
        }
        val validQuantity = when (val res = InputValidators.validateQuantity(quantity)) {
            is AppResult.Error -> return res
            is AppResult.Success -> res.data
        }
        val validPrice = when (val res = InputValidators.validateUnitPriceCents(estimatedPriceCents)) {
            is AppResult.Error -> return res
            is AppResult.Success -> res.data
        }
        val validNote = when (val res = InputValidators.validateNote(rawNote)) {
            is AppResult.Error -> return res
            is AppResult.Success -> res.data
        }

        return runDomainAction {
            repository.upsertItem(
                ShoppingItem(
                    id = itemId,
                    listId = listId,
                    name = validName,
                    quantity = validQuantity,
                    unit = unit,
                    category = category,
                    estimatedPriceCents = validPrice,
                    note = validNote,
                    photoPath = photoPath,
                    isChecked = isChecked,
                    sortOrder = sortOrder
                )
            )
        }
    }
}

class RecreateListFromPurchaseUseCase @Inject constructor(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(
        record: PurchaseRecord,
        rawNewName: String
    ): AppResult<Long> {
        val validName = when (val res = InputValidators.validateListName(rawNewName)) {
            is AppResult.Error -> return res
            is AppResult.Success -> res.data
        }
        return runDomainAction {
            val newListId = repository.createList(validName)
            record.items.forEachIndexed { index, item ->
                repository.upsertItem(
                    ShoppingItem(
                        listId = newListId,
                        name = item.name,
                        quantity = item.quantity,
                        unit = item.unit,
                        category = item.category,
                        estimatedPriceCents = item.priceCents,
                        isChecked = false,
                        sortOrder = index
                    )
                )
            }
            newListId
        }
    }
}
