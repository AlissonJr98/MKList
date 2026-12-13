package io.github.alissonjr98.mklist.ui.components

import android.content.Context
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.DomainError

fun DomainError.toLocalizedMessage(context: Context): String = when (this) {
    DomainError.ListNameEmpty -> context.getString(R.string.error_list_name_empty)
    is DomainError.ListNameTooLong -> context.getString(R.string.error_list_name_too_long, maxLength)
    DomainError.ItemNameEmpty -> context.getString(R.string.error_item_name_empty)
    is DomainError.ItemNameTooLong -> context.getString(R.string.error_item_name_too_long, maxLength)
    is DomainError.InvalidQuantity -> context.getString(R.string.error_invalid_quantity)
    DomainError.InvalidPrice -> context.getString(R.string.error_invalid_price)
    is DomainError.NoteTooLong -> context.getString(R.string.error_note_too_long, maxLength)
    DomainError.ListNotFound -> context.getString(R.string.error_list_not_found)
    is DomainError.Unexpected -> context.getString(R.string.error_unexpected)
}
