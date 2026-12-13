package io.github.alissonjr98.mklist.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ShoppingItemCalculationTest {

    @Test
    fun subtotalCents_returnsNullWhenNoPrice() {
        val item = ShoppingItem(listId = 1L, name = "Banana", quantity = 2.0, estimatedPriceCents = null)
        assertNull(item.subtotalCents())
    }

    @Test
    fun subtotalCents_calculatesFractionalAndIntegerQuantitiesAccurately() {
        val item1 = ShoppingItem(listId = 1L, name = "Queijo", quantity = 0.5, estimatedPriceCents = 4990L)
        assertEquals(2495L, item1.subtotalCents())

        val item2 = ShoppingItem(listId = 1L, name = "Leite", quantity = 3.0, estimatedPriceCents = 589L)
        assertEquals(1767L, item2.subtotalCents())
    }

    @Test
    fun subtotalCents_guardsAgainstInvalidValuesAndOverflow() {
        val negativePrice = ShoppingItem(listId = 1L, name = "X", quantity = 2.0, estimatedPriceCents = -100L)
        assertEquals(0L, negativePrice.subtotalCents())

        val nanQty = ShoppingItem(listId = 1L, name = "X", quantity = Double.NaN, estimatedPriceCents = 500L)
        assertEquals(0L, nanQty.subtotalCents())

        val infQty = ShoppingItem(listId = 1L, name = "X", quantity = Double.POSITIVE_INFINITY, estimatedPriceCents = 500L)
        assertEquals(0L, infQty.subtotalCents())

        val hugeTotal = ShoppingItem(listId = 1L, name = "X", quantity = 10_000_000.0, estimatedPriceCents = 999_999_999L)
        assertEquals(ShoppingItem.MAX_SAFE_TOTAL_CENTS, hugeTotal.subtotalCents())
    }
}
