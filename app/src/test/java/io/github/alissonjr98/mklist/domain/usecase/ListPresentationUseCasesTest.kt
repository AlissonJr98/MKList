package io.github.alissonjr98.mklist.domain.usecase

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListPresentationUseCasesTest {

    private val calculateTotals = CalculateListTotalsUseCase()
    private val formatShareText = FormatShareListTextUseCase(calculateTotals)

    @Test
    fun groupByCategory_sortsByDefaultAisleOrder() {
        val items = listOf(
            ShoppingItem(id = 1, listId = 1, name = "Detergente", category = ItemCategory.CLEANING),
            ShoppingItem(id = 2, listId = 1, name = "Banana", category = ItemCategory.PRODUCE),
            ShoppingItem(id = 3, listId = 1, name = "Pão", category = ItemCategory.BAKERY)
        )

        val sections = calculateTotals.groupByCategory(items)

        assertEquals(
            listOf(ItemCategory.PRODUCE, ItemCategory.BAKERY, ItemCategory.CLEANING),
            sections.map { it.category }
        )
    }

    @Test
    fun formatShareListText_includesCategoriesNotesCheckedAndTotals() {
        val items = listOf(
            ShoppingItem(
                id = 1,
                listId = 1,
                name = "Tomate",
                quantity = 1.5,
                unit = ItemUnit.KG,
                category = ItemCategory.PRODUCE,
                estimatedPriceCents = 800L,
                note = "maduro"
            ),
            ShoppingItem(
                id = 2,
                listId = 1,
                name = "Leite",
                quantity = 2.0,
                unit = ItemUnit.LITER,
                category = ItemCategory.DAIRY,
                estimatedPriceCents = 500L,
                isChecked = true
            )
        )

        val text = formatShareText(
            listName = "Mercado",
            items = items,
            groupByCategory = true,
            labels = FormatShareListTextUseCase.Labels(
                checkedSectionTitle = "Comprados",
                estimatedTotalLabel = "Total estimado",
                checkedTotalLabel = "Já no carrinho",
                categoryLabel = { it.storageKey },
                unitLabel = { it.storageKey.lowercase() },
                formatQuantity = { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() },
                formatCurrency = { cents -> "R$ %.2f".format(cents / 100.0) }
            )
        )

        assertTrue(text.contains("Mercado"))
        assertTrue(text.contains("▸ PRODUCE"))
        assertTrue(text.contains("[ ] Tomate (1.5 kg)"))
        assertTrue(text.contains("(maduro)"))
        assertTrue(text.contains("Comprados (1)"))
        assertTrue(text.contains("[x] Leite (2 liter)"))
        assertTrue(text.contains("Total estimado"))
    }
}
