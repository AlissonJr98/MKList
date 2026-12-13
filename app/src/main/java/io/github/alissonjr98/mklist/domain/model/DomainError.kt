package io.github.alissonjr98.mklist.domain.model

import kotlinx.coroutines.CancellationException

sealed interface DomainError {
    data object ListNameEmpty : DomainError
    data class ListNameTooLong(val maxLength: Int) : DomainError
    data object ItemNameEmpty : DomainError
    data class ItemNameTooLong(val maxLength: Int) : DomainError
    data class InvalidQuantity(val min: Double, val max: Double) : DomainError
    data object InvalidPrice : DomainError
    data class NoteTooLong(val maxLength: Int) : DomainError
    data object ListNotFound : DomainError
    data class Unexpected(val cause: Throwable? = null) : DomainError
}

sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: DomainError) : AppResult<Nothing>
}

inline fun <T> runDomainAction(block: () -> T): AppResult<T> {
    return try {
        AppResult.Success(block())
    } catch (cancelled: CancellationException) {
        // Nunca engolir CancellationException em coroutines
        throw cancelled
    } catch (throwable: Throwable) {
        AppResult.Error(DomainError.Unexpected(throwable))
    }
}
