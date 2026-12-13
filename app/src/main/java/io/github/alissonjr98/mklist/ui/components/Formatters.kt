package io.github.alissonjr98.mklist.ui.components

import java.text.DateFormat
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {

    fun formatDateTime(epochMs: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, locale)
        return formatter.format(Date(epochMs))
    }

    fun formatShortDate(epochMs: Long, locale: Locale = Locale.getDefault()): String {
        val formatter = DateFormat.getDateInstance(DateFormat.SHORT, locale)
        return formatter.format(Date(epochMs))
    }

    /**
     * Converte o timestamp UTC da meia-noite devolvido pelo DatePicker do Material 3
     * para meio-dia local do mesmo dia, evitando erro de fuso horario (-3h virar o dia anterior).
     */
    fun utcDatePickerMillisToLocalNoon(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val localCal = Calendar.getInstance().apply {
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                12,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun localMillisToUtcDatePickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    fun formatDistanceMeters(meters: Int): String =
        if (meters < 1000) "${meters} m" else String.format(Locale.US, "%.1f km", meters / 1000.0)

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
