package io.github.alissonjr98.mklist.domain.usecase

import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.DomainError
import kotlin.math.roundToLong

object InputValidators {
    const val MAX_LIST_NAME_LENGTH = 80
    const val MAX_ITEM_NAME_LENGTH = 120
    const val MAX_NOTE_LENGTH = 300
    const val MIN_QUANTITY = 0.001
    const val MAX_QUANTITY = 99_999.0
    const val MAX_UNIT_PRICE_CENTS = 99_999_999L // R$ 999.999,99

    private val whitespaceCollapseRegex = Regex("\\s+")

    fun sanitizeSingleLine(raw: String): String =
        raw.trim().replace(whitespaceCollapseRegex, " ")

    fun validateListName(raw: String): AppResult<String> {
        val clean = sanitizeSingleLine(raw)
        return when {
            clean.isEmpty() -> AppResult.Error(DomainError.ListNameEmpty)
            clean.length > MAX_LIST_NAME_LENGTH ->
                AppResult.Error(DomainError.ListNameTooLong(MAX_LIST_NAME_LENGTH))
            else -> AppResult.Success(clean)
        }
    }

    fun validateItemName(raw: String): AppResult<String> {
        val clean = sanitizeSingleLine(raw)
        return when {
            clean.isEmpty() -> AppResult.Error(DomainError.ItemNameEmpty)
            clean.length > MAX_ITEM_NAME_LENGTH ->
                AppResult.Error(DomainError.ItemNameTooLong(MAX_ITEM_NAME_LENGTH))
            else -> AppResult.Success(clean)
        }
    }

    fun validateQuantity(quantity: Double): AppResult<Double> {
        return if (!quantity.isFinite() || quantity < MIN_QUANTITY || quantity > MAX_QUANTITY) {
            AppResult.Error(DomainError.InvalidQuantity(MIN_QUANTITY, MAX_QUANTITY))
        } else {
            AppResult.Success(quantity)
        }
    }

    fun validateUnitPriceCents(priceCents: Long?): AppResult<Long?> {
        if (priceCents == null) return AppResult.Success(null)
        return if (priceCents < 0L || priceCents > MAX_UNIT_PRICE_CENTS) {
            AppResult.Error(DomainError.InvalidPrice)
        } else {
            AppResult.Success(priceCents)
        }
    }

    fun validateNote(raw: String): AppResult<String> {
        val clean = raw.trim()
        return if (clean.length > MAX_NOTE_LENGTH) {
            AppResult.Error(DomainError.NoteTooLong(MAX_NOTE_LENGTH))
        } else {
            AppResult.Success(clean)
        }
    }

    /**
     * Converte quantidade digitada aceitando virgula ou ponto decimal (ex.: "1,5" ou "1.5").
     */
    fun parseQuantity(raw: String): Double? {
        val clean = raw.trim().replace(",", ".")
        if (clean.isEmpty()) return null
        val value = clean.toDoubleOrNull() ?: return null
        return if (value.isFinite()) value else null
    }

    /**
     * Converte preco digitado pelo usuario para centavos (Long), aceitando formatos PT-BR e EN
     * (ex.: "12,50", "12.50", "1.250,90", "R$ 9,90"). Retorna null se o texto estiver vazio.
     */
    fun parsePriceToCents(raw: String): AppResult<Long?> {
        val stripped = raw.trim()
            .replace("R$", "")
            .replace("$", "")
            .replace("€", "")
            .replace(" ", "")
        if (stripped.isEmpty()) return AppResult.Success(null)

        val normalized = normalizeDecimalSeparator(stripped)
            ?: return AppResult.Error(DomainError.InvalidPrice)
        val value = normalized.toDoubleOrNull()
            ?: return AppResult.Error(DomainError.InvalidPrice)
        if (!value.isFinite() || value < 0.0) {
            return AppResult.Error(DomainError.InvalidPrice)
        }
        val cents = (value * 100.0).roundToLong()
        return validateUnitPriceCents(cents)
    }

    private fun normalizeDecimalSeparator(input: String): String? {
        if (!input.all { it.isDigit() || it == '.' || it == ',' }) return null
        val lastComma = input.lastIndexOf(',')
        val lastDot = input.lastIndexOf('.')

        return when {
            lastComma == -1 && lastDot == -1 -> input
            lastComma > lastDot -> {
                // Formato brasileiro/europeu: 1.250,50 -> 1250.50
                val withoutThousands = input.substring(0, lastComma).replace(".", "").replace(",", "")
                val fraction = input.substring(lastComma + 1)
                "$withoutThousands.$fraction"
            }
            else -> {
                // Formato americano: 1,250.50 -> 1250.50
                val withoutThousands = input.substring(0, lastDot).replace(",", "").replace(".", "")
                val fraction = input.substring(lastDot + 1)
                "$withoutThousands.$fraction"
            }
        }
    }
}
