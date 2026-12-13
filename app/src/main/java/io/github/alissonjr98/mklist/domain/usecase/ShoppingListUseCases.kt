package io.github.alissonjr98.mklist.domain.usecase

import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.DomainError
import io.github.alissonjr98.mklist.domain.model.runDomainAction
import io.github.alissonjr98.mklist.domain.repository.ShoppingListRepository
import javax.inject.Inject

class CreateShoppingListUseCase @Inject constructor(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(
        rawName: String,
        supermarketName: String? = null,
        shoppingDateEpochMs: Long? = null,
        copyFromListId: Long? = null
    ): AppResult<Long> {
        val validName = when (val validation = InputValidators.validateListName(rawName)) {
            is AppResult.Error -> return validation
            is AppResult.Success -> validation.data
        }
        return runDomainAction {
            repository.createList(
                name = validName,
                supermarketName = supermarketName,
                shoppingDateEpochMs = shoppingDateEpochMs,
                copyFromListId = copyFromListId
            )
        }
    }
}

class RenameShoppingListUseCase @Inject constructor(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(listId: Long, rawNewName: String): AppResult<Unit> {
        val validName = when (val validation = InputValidators.validateListName(rawNewName)) {
            is AppResult.Error -> return validation
            is AppResult.Success -> validation.data
        }
        return runDomainAction {
            repository.getListById(listId) ?: return AppResult.Error(DomainError.ListNotFound)
            repository.renameList(listId, validName)
        }
    }
}

class DuplicateShoppingListUseCase @Inject constructor(
    private val repository: ShoppingListRepository
) {
    suspend operator fun invoke(sourceListId: Long, rawNewName: String): AppResult<Long> {
        val validName = when (val validation = InputValidators.validateListName(rawNewName)) {
            is AppResult.Error -> return validation
            is AppResult.Success -> validation.data
        }
        return runDomainAction {
            repository.getListById(sourceListId) ?: return AppResult.Error(DomainError.ListNotFound)
            repository.duplicateList(sourceListId, validName)
        }
    }
}
