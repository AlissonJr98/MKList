package io.github.alissonjr98.mklist.domain.model

import kotlin.math.roundToLong

data class ShoppingItem(
    val id: Long = 0L,
    val listId: Long,
    val name: String,
    val quantity: Double = 1.0,
    val unit: ItemUnit = ItemUnit.UNIT,
    val category: ItemCategory = ItemCategory.OTHER,
    val estimatedPriceCents: Long? = null,
    val note: String = "",
    val photoPath: String? = null,
    val isChecked: Boolean = false,
    val sortOrder: Int = 0,
    val cloudItemId: String? = null,
    val addedByName: String? = null,
    val checkedByName: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    /**
     * Calcula o subtotal do item (quantidade * preco unitario em centavos) com protecao
     * contra valores invalidos (NaN, infinito, negativos ou overflow de Long).
     */
    fun subtotalCents(): Long? {
        val unitPrice = estimatedPriceCents ?: return null
        if (unitPrice < 0L || !quantity.isFinite() || quantity <= 0.0) return 0L
        val raw = unitPrice.toDouble() * quantity
        if (!raw.isFinite() || raw >= MAX_SAFE_TOTAL_CENTS.toDouble()) {
            return MAX_SAFE_TOTAL_CENTS
        }
        return raw.roundToLong().coerceAtLeast(0L)
    }

    companion object {
        const val MAX_SAFE_TOTAL_CENTS: Long = 999_999_999_99L // ~R$ 999 milhoes

        fun safeAddCents(current: Long, delta: Long): Long {
            val safeDelta = delta.coerceAtLeast(0L)
            return if (current >= MAX_SAFE_TOTAL_CENTS - safeDelta) {
                MAX_SAFE_TOTAL_CENTS
            } else {
                current + safeDelta
            }
        }
    }
}
