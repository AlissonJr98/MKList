package io.github.alissonjr98.mklist.ui.components

import android.content.res.Resources
import io.github.alissonjr98.mklist.R
import io.github.alissonjr98.mklist.domain.model.DomainError

fun DomainError.toLocalizedMessage(resources: Resources): String = when (this) {
    DomainError.ListNameEmpty -> resources.getString(R.string.error_list_name_empty)
    is DomainError.ListNameTooLong -> resources.getString(R.string.error_list_name_too_long, maxLength)
    DomainError.ItemNameEmpty -> resources.getString(R.string.error_item_name_empty)
    is DomainError.ItemNameTooLong -> resources.getString(R.string.error_item_name_too_long, maxLength)
    is DomainError.InvalidQuantity -> resources.getString(R.string.error_invalid_quantity)
    DomainError.InvalidPrice -> resources.getString(R.string.error_invalid_price)
    is DomainError.NoteTooLong -> resources.getString(R.string.error_note_too_long, maxLength)
    DomainError.ListNotFound -> resources.getString(R.string.error_list_not_found)
    is DomainError.Unexpected -> resources.getString(R.string.error_unexpected)
}
