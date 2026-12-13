package io.github.alissonjr98.mklist.domain.repository

import io.github.alissonjr98.mklist.domain.model.BarcodeProduct
import io.github.alissonjr98.mklist.domain.model.ScaleBarcodeInfo

sealed interface BarcodeLookupResult {
    data class FoundLocal(val product: BarcodeProduct) : BarcodeLookupResult
    data class FoundOnline(val product: BarcodeProduct) : BarcodeLookupResult
    data class ScaleLabel(
        val info: ScaleBarcodeInfo,
        val cachedProduct: BarcodeProduct?
    ) : BarcodeLookupResult
    data class NotFound(val barcode: String) : BarcodeLookupResult
}

interface BarcodeProductRepository {
    suspend fun lookupBarcode(rawBarcode: String): BarcodeLookupResult
    suspend fun saveBarcodeProduct(product: BarcodeProduct)
}
