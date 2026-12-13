package io.github.alissonjr98.mklist.data.local.mapper

import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingItemEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListEntity
import io.github.alissonjr98.mklist.data.local.db.entity.ShoppingListWithItems
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Test

class EntityMappersTest {

    @Test
    fun toSummary_computesCountsProgressAndTotalsCorrectly() {
        val listEntity = ShoppingListEntity(
            id = 1L,
            name = "Mercado do mês",
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 2000L
        )
        val items = listOf(
            ShoppingItemEntity(
                id = 10L,
                listId = 1L,
                name = "Arroz",
                quantity = 2.0,
                unit = ItemUnit.PACK,
                category = ItemCategory.GROCERY,
                estimatedPriceCents = 2500L,
                isChecked = true,
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L
            ),
            ShoppingItemEntity(
                id = 11L,
                listId = 1L,
                name = "Tomate",
                quantity = 1.5,
                unit = ItemUnit.KG,
                category = ItemCategory.PRODUCE,
                estimatedPriceCents = 800L,
                isChecked = false,
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L
            ),
            ShoppingItemEntity(
                id = 12L,
                listId = 1L,
                name = "Sal",
                quantity = 1.0,
                unit = ItemUnit.UNIT,
                category = ItemCategory.GROCERY,
                estimatedPriceCents = null,
                isChecked = true,
                createdAtEpochMs = 1000L,
                updatedAtEpochMs = 1000L
            )
        )

        val summary = ShoppingListWithItems(listEntity, items).toSummary()

        assertEquals(3, summary.totalItemsCount)
        assertEquals(2, summary.checkedItemsCount)
        assertEquals(6200L, summary.estimatedTotalCents) // 5000 + 1200 + 0
        assertEquals(5000L, summary.checkedTotalCents)   // 5000 + 0
        assertEquals(2f / 3f, summary.progress, 0.001f)
    }

    @Test
    fun enumFallback_handlesUnknownStorageKeysSafely() {
        assertEquals(ItemUnit.UNIT, ItemUnit.fromStorageKey("DESCONHECIDO"))
        assertEquals(ItemUnit.KG, ItemUnit.fromStorageKey("kg"))
        assertEquals(ItemCategory.OTHER, ItemCategory.fromStorageKey(null))
        assertEquals(ItemCategory.PRODUCE, ItemCategory.fromStorageKey("PRODUCE"))
    }

    @Test
    fun safeAddCents_clampsAtMaxWithoutOverflow() {
        assertEquals(
            ShoppingItem.MAX_SAFE_TOTAL_CENTS,
            safeAddCents(ShoppingItem.MAX_SAFE_TOTAL_CENTS - 10L, 500L)
        )
    }
}
