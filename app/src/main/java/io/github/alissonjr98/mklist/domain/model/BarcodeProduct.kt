package io.github.alissonjr98.mklist.domain.model

data class BarcodeProduct(
    val barcode: String,
    val name: String,
    val brand: String = "",
    val category: ItemCategory = ItemCategory.OTHER,
    val unit: ItemUnit = ItemUnit.UNIT,
    val defaultQuantity: Double = 1.0,
    val photoPath: String? = null,
    val updatedAtEpochMs: Long = 0L
)

/**
 * Informacoes decodificadas de etiquetas de balanca brasileira (EAN-13 iniciando com "2"),
 * muito comuns em acougue, padaria e hortifruti.
 */
data class ScaleBarcodeInfo(
    val barcode: String,
    val pluCode: String,
    val totalPriceCents: Long? = null,
    val weightKg: Double? = null
)
