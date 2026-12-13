package io.github.alissonjr98.mklist.ui.components

import java.text.DateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

object Formatters {

    fun formatDateTime(epochMs: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        return formatter.format(Date(epochMs))
    }

    fun formatCurrencyCents(cents: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = NumberFormat.getCurrencyInstance(locale)
        return formatter.format(cents / 100.0)
    }

    fun formatQuantity(quantity: Double, locale: Locale = Locale.getDefault()): String {
        if (!quantity.isFinite()) return "1"
        val symbols = DecimalFormatSymbols(locale)
        val formatter = DecimalFormat("#,##0.###", symbols)
        return formatter.format(quantity)
    }

    fun formatPriceForInput(cents: Long?, locale: Locale = Locale.getDefault()): String {
        if (cents == null || cents <= 0L) return ""
        val symbols = DecimalFormatSymbols(locale)
        val formatter = DecimalFormat("0.00", symbols)
        return formatter.format(cents / 100.0)
    }

    fun currencySymbol(locale: Locale = Locale.getDefault()): String {
        return runCatching { NumberFormat.getCurrencyInstance(locale).currency?.getSymbol(locale) }
            .getOrNull()
            ?: "$"
    }
}
