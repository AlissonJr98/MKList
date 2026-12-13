package io.github.alissonjr98.mklist.data.barcode

import io.github.alissonjr98.mklist.data.local.db.dao.BarcodeProductDao
import io.github.alissonjr98.mklist.data.local.mapper.toDomain
import io.github.alissonjr98.mklist.data.local.mapper.toEntity
import io.github.alissonjr98.mklist.data.local.media.ItemPhotoManager
import io.github.alissonjr98.mklist.domain.barcode.ScaleBarcodeParser
import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.BarcodeProduct
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.repository.BarcodeLookupResult
import io.github.alissonjr98.mklist.domain.repository.BarcodeProductRepository
import io.github.alissonjr98.mklist.domain.repository.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OpenFoodFactsBarcodeRepository @Inject constructor(
    private val barcodeDao: BarcodeProductDao,
    private val httpClient: OkHttpClient,
    private val photoManager: ItemPhotoManager,
    private val timeProvider: TimeProvider
) : BarcodeProductRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun lookupBarcode(rawBarcode: String): BarcodeLookupResult {
        val clean = rawBarcode.filter { it.isDigit() }
        if (clean.length < 8 || clean.length > 14) {
            return BarcodeLookupResult.NotFound(rawBarcode.trim())
        }

        // 1) Etiqueta de balanca brasileira (EAN-13 iniciando com 2)
        ScaleBarcodeParser.parse(clean)?.let { scaleInfo ->
            val pluKey = scalePluKey(scaleInfo.pluCode)
            val cachedPlu = barcodeDao.getByBarcode(pluKey)?.toDomain()
            return BarcodeLookupResult.ScaleLabel(
                info = scaleInfo,
                cachedProduct = cachedPlu
            )
        }

        // 2) Cache local offline no Room (instantaneo mesmo sem sinal no mercado!)
        barcodeDao.getByBarcode(clean)?.let { localEntity ->
            return BarcodeLookupResult.FoundLocal(localEntity.toDomain())
        }

        // 3) Consulta gratuita HTTPS no Open Food Facts e fallback no Open Products Facts
        val remote = queryEndpoint(OPEN_FOOD_FACTS_URL, clean)
            ?: queryEndpoint(OPEN_PRODUCTS_FACTS_URL, clean)

        if (remote != null) {
            barcodeDao.upsert(remote.toEntity())
            return BarcodeLookupResult.FoundOnline(remote)
        }

        return BarcodeLookupResult.NotFound(clean)
    }

    override suspend fun saveBarcodeProduct(product: BarcodeProduct) {
        val key = product.barcode.trim()
        if (key.isEmpty() || product.name.isBlank()) return
        barcodeDao.upsert(
            product.copy(
                barcode = key,
                name = product.name.trim(),
                brand = product.brand.trim(),
                updatedAtEpochMs = timeProvider.nowEpochMs()
            ).toEntity()
        )
    }

    private suspend fun queryEndpoint(baseUrl: String, barcode: String): BarcodeProduct? =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "$baseUrl$barcode.json?fields=product_name,product_name_pt,brands,quantity,categories_tags,image_front_small_url,image_small_url"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "MKList-Android/1.2 (https://github.com/AlissonJr98/MKList)")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    val body = response.body.string()
                    parseOpenFoodFactsResponse(barcode, body)
                }
            }.getOrNull()
        }

    internal suspend fun parseOpenFoodFactsResponse(barcode: String, rawJson: String): BarcodeProduct? {
        val root = runCatching { json.parseToJsonElement(rawJson).jsonObject }.getOrNull() ?: return null
        val status = root["status"]?.jsonPrimitive?.intOrNull ?: 0
        if (status != 1) return null

        val productObj = root["product"]?.jsonObject ?: return null
        val namePt = productObj["product_name_pt"]?.jsonPrimitive?.content?.trim().orEmpty()
        val nameGeneric = productObj["product_name"]?.jsonPrimitive?.content?.trim().orEmpty()
        val baseName = namePt.ifEmpty { nameGeneric }
        if (baseName.isEmpty()) return null

        val brand = productObj["brands"]?.jsonPrimitive?.content
            ?.split(",")
            ?.firstOrNull()
            ?.trim()
            .orEmpty()

        val fullName = if (brand.isNotEmpty() && !baseName.contains(brand, ignoreCase = true)) {
            "$baseName $brand".take(80)
        } else {
            baseName.take(80)
        }

        val quantityRaw = productObj["quantity"]?.jsonPrimitive?.content?.trim().orEmpty()
        val (unit, qty) = parseUnitAndQuantity(quantityRaw)

        val categoryTags = productObj["categories_tags"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content }
            .orEmpty()
        val category = inferCategory(fullName, categoryTags)

        val imageUrl = productObj["image_front_small_url"]?.jsonPrimitive?.content?.trim()
            ?.takeIf { it.startsWith("https://") }
            ?: productObj["image_small_url"]?.jsonPrimitive?.content?.trim()
                ?.takeIf { it.startsWith("https://") }

        val localPhotoPath = imageUrl?.let { downloadAndCachePhoto(it) }

        return BarcodeProduct(
            barcode = barcode,
            name = fullName,
            brand = brand,
            category = category,
            unit = unit,
            defaultQuantity = qty,
            photoPath = localPhotoPath,
            updatedAtEpochMs = timeProvider.nowEpochMs()
        )
    }

    private suspend fun downloadAndCachePhoto(httpsUrl: String): String? = withContext(Dispatchers.IO) {
        if (!httpsUrl.startsWith("https://")) return@withContext null
        runCatching {
            val request = Request.Builder()
                .url(httpsUrl)
                .header("User-Agent", "MKList-Android/1.2")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val bytes = response.body.bytes()
                photoManager.savePhotoFromBytes(bytes)
            }
        }.getOrNull()
    }

    companion object {
        private const val OPEN_FOOD_FACTS_URL = "https://world.openfoodfacts.org/api/v2/product/"
        private const val OPEN_PRODUCTS_FACTS_URL = "https://world.openproductsfacts.org/api/v2/product/"

        fun scalePluKey(pluCode: String): String = "PLU_$pluCode"

        fun parseUnitAndQuantity(raw: String): Pair<ItemUnit, Double> {
            val lower = raw.lowercase().replace(",", ".")
            val match = Regex("""(\d+(?:\.\d+)?)\s*(kg|g|ml|l|un|pct|cx)""").find(lower)
                ?: return ItemUnit.UNIT to 1.0
            val unitToken = match.groupValues[2]
            return when (unitToken) {
                "kg" -> ItemUnit.KG to 1.0
                "g" -> ItemUnit.PACK to 1.0
                "l" -> ItemUnit.LITER to 1.0
                "ml" -> ItemUnit.UNIT to 1.0
                "cx" -> ItemUnit.BOX to 1.0
                "pct" -> ItemUnit.PACK to 1.0
                else -> ItemUnit.UNIT to 1.0
            }
        }

        fun inferCategory(name: String, tags: List<String>): ItemCategory {
            // 1) Tenta combinar direto com o catalogo de supermercado brasileiro
            ProductCatalog.findBestMatch(name)?.let { return it.category }

            val joined = (listOf(name) + tags).joinToString(" ") {
                TextNormalizer.normalizeItemName(it)
            }
            return when {
                containsAny(joined, "beverage", "drink", "soda", "juice", "water", "beer", "coffee", "refrigerante", "suco", "cerveja", "agua") ->
                    ItemCategory.BEVERAGES
                containsAny(joined, "dairy", "milk", "cheese", "yogurt", "butter", "leite", "queijo", "iogurte", "manteiga", "requeijao") ->
                    ItemCategory.DAIRY
                containsAny(joined, "meat", "poultry", "beef", "pork", "chicken", "fish", "carne", "frango", "linguica", "salsicha", "peixe") ->
                    ItemCategory.BUTCHER
                containsAny(joined, "bread", "bakery", "cake", "pao", "bolo", "bisnaguinha", "torrada") ->
                    ItemCategory.BAKERY
                containsAny(joined, "fruit", "vegetable", "produce", "fruta", "verdura", "legume", "salada") ->
                    ItemCategory.PRODUCE
                containsAny(joined, "frozen", "ice cream", "congelado", "sorvete", "pizza", "lasanha") ->
                    ItemCategory.FROZEN
                containsAny(joined, "cleaning", "detergent", "bleach", "sponge", "limpeza", "detergente", "sabao", "amaciante", "esponja", "desinfetante") ->
                    ItemCategory.CLEANING
                containsAny(joined, "hygiene", "shampoo", "toothpaste", "soap", "deodorant", "higiene", "sabonete", "creme dental", "papel higienico", "fralda") ->
                    ItemCategory.HYGIENE
                containsAny(joined, "pet", "dog", "cat", "racao", "areia") ->
                    ItemCategory.PET
                containsAny(joined, "rice", "bean", "pasta", "oil", "sugar", "flour", "biscuit", "chocolate", "arroz", "feijao", "macarrao", "oleo", "acucar", "biscoito", "molho") ->
                    ItemCategory.GROCERY
                else -> ItemCategory.OTHER
            }
        }

        private fun containsAny(haystack: String, vararg needles: String): Boolean =
            needles.any { haystack.contains(it) }
    }
}
