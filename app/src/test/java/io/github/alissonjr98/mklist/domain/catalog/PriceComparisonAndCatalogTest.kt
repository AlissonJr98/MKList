package io.github.alissonjr98.mklist.domain.catalog

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.PriceComparison
import io.github.alissonjr98.mklist.domain.model.PriceTrend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceComparisonAndCatalogTest {

    @Test
    fun productCatalog_searchesAccentInsensitiveAndMatchesProducts() {
        val riceResults = ProductCatalog.search("arroz")
        assertTrue(riceResults.isNotEmpty())
        assertEquals(ItemCategory.GROCERY, riceResults.first().category)

        val coffeeResults = ProductCatalog.search("cafe")
        assertTrue(coffeeResults.any { it.id == "cafe" })

        val match = ProductCatalog.findBestMatch("Banana prata")
        assertNotNull(match)
        assertEquals("🍌", match?.badgeEmoji)
    }

    @Test
    fun priceComparison_computesUpDownAndSameDeltasAccurately() {
        val comparison = PriceComparison(
            normalizedName = "arroz 5kg",
            displayName = "Arroz 5kg",
            lastPriceCents = 2500L,
            lastRecordedAtEpochMs = 1_000L,
            lastListName = "Mercado",
            lowestPriceCents = 2200L,
            highestPriceCents = 2800L,
            recordsCount = 3
        )

        val higher = comparison.compareWith(2750L)
        assertEquals(PriceTrend.UP, higher.trend)
        assertEquals(250L, higher.diffCents)
        assertEquals(10.0, higher.percentChange, 0.01)

        val lower = comparison.compareWith(2000L)
        assertEquals(PriceTrend.DOWN, lower.trend)
        assertEquals(-500L, lower.diffCents)
        assertEquals(20.0, lower.percentChange, 0.01)

        val same = comparison.compareWith(2500L)
        assertEquals(PriceTrend.SAME, same.trend)
        assertEquals(0L, same.diffCents)
    }
}
