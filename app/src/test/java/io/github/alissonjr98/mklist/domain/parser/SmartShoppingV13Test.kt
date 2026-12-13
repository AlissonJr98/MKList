package io.github.alissonjr98.mklist.domain.parser

import io.github.alissonjr98.mklist.domain.analytics.SpendingAnalyticsUseCase
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import io.github.alissonjr98.mklist.domain.model.PurchaseRecordItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartShoppingV13Test {

    @Test
    fun smartTextListParser_parsesWhatsAppMessageWithQuantitiesUnitsAndCatalogMatches() {
        val message = "Oi amor, traz 2 litros de leite, 500g de mussarela, pão francês e esponja de louça"
        val items = SmartTextListParser.parse(message)

        assertEquals(4, items.size)

        assertEquals("Leite", items[0].name)
        assertEquals(2.0, items[0].quantity, 0.001)
        assertEquals(ItemUnit.LITER, items[0].unit)
        assertEquals(ItemCategory.DAIRY, items[0].category)

        assertEquals("Mussarela", items[1].name)
        assertEquals(500.0, items[1].quantity, 0.001)
        assertEquals(ItemUnit.GRAM, items[1].unit)
        assertEquals(ItemCategory.DAIRY, items[1].category)

        assertEquals("Pão francês", items[2].name)
        assertEquals(ItemCategory.BAKERY, items[2].category)

        assertEquals("Esponja de louça", items[3].name)
        assertEquals(ItemCategory.CLEANING, items[3].category)
        assertEquals("esponja", items[3].catalogProductId)
    }

    @Test
    fun smartTextListParser_parsesSpokenNumbersAndMultilineBullets() {
        val spoken = """
            - dois pacotes de arroz
            - 1,5 kg carne moída
            - três detergentes
        """.trimIndent()
        val items = SmartTextListParser.parse(spoken)

        assertEquals(3, items.size)
        assertEquals(2.0, items[0].quantity, 0.001)
        assertEquals(ItemUnit.PACK, items[0].unit)
        assertEquals(1.5, items[1].quantity, 0.001)
        assertEquals(ItemUnit.KG, items[1].unit)
        assertEquals(3.0, items[2].quantity, 0.001)
    }

    @Test
    fun spendingAnalytics_computesMonthlyTotalsInflationAndSupermarketWins() {
        val now = 1_797_000_000_000L
        val useCase = SpendingAnalyticsUseCase()

        val purchases = listOf(
            PurchaseRecord(
                id = 1L,
                listName = "Atacadão • 01/12",
                purchasedAtEpochMs = now - 2 * 24 * 60 * 60 * 1000L,
                totalItemsCount = 2,
                totalSpentCents = 5500L,
                items = listOf(
                    PurchaseRecordItem(name = "Arroz", quantity = 1.0, unit = ItemUnit.PACK, category = ItemCategory.GROCERY, priceCents = 2500L),
                    PurchaseRecordItem(name = "Picanha", quantity = 1.0, unit = ItemUnit.KG, category = ItemCategory.BUTCHER, priceCents = 3000L)
                )
            )
        )

        val prices = listOf(
            PriceHistoryEntry(1L, "arroz", "Arroz 5kg", 2200L, "L1", "Atacadão", now - 30L * 86_400_000L),
            PriceHistoryEntry(2L, "arroz", "Arroz 5kg", 2750L, "L2", "Carrefour", now - 2L * 86_400_000L),
            PriceHistoryEntry(3L, "cafe", "Café", 2000L, "L1", "Carrefour", now - 30L * 86_400_000L),
            PriceHistoryEntry(4L, "cafe", "Café", 1600L, "L2", "Atacadão", now - 2L * 86_400_000L)
        )

        val summary = useCase.buildSummary(purchases, prices, nowEpochMs = now)

        assertEquals(5500L, summary.totalTrackedSpentCents)
        assertEquals(1, summary.topPriceIncreases.size)
        assertEquals("Arroz 5kg", summary.topPriceIncreases.first().displayName)
        assertEquals(25.0, summary.topPriceIncreases.first().percentChange, 0.1)

        assertEquals(1, summary.topPriceDrops.size)
        assertEquals("Café", summary.topPriceDrops.first().displayName)
        assertEquals(-20.0, summary.topPriceDrops.first().percentChange, 0.1)

        // Atacadao teve o menor preco tanto no Arroz quanto no Cafe -> 2 vitorias!
        val topMarket = summary.supermarketStats.first()
        assertEquals("Atacadão", topMarket.supermarketName)
        assertEquals(2, topMarket.lowestWinsCount)
    }

    @Test
    fun spendingAnalytics_suggestsRestockForOverdueFrequentItems() {
        val now = 1_797_000_000_000L
        val dayMs = 86_400_000L
        val useCase = SpendingAnalyticsUseCase()

        val frequent = listOf(
            ItemHistoryEntry(1L, "cafe", "Café em pó", ItemCategory.GROCERY, ItemUnit.PACK, 1800L, null, 5, now - 16 * dayMs),
            ItemHistoryEntry(2L, "arroz", "Arroz 5kg", ItemCategory.GROCERY, ItemUnit.PACK, 2500L, null, 4, now - 2 * dayMs)
        )
        val suggestions = useCase.computeRestockSuggestions(
            frequentItems = frequent,
            priceHistory = emptyList(),
            existingNormalizedNames = emptySet(),
            nowEpochMs = now
        )

        assertEquals(1, suggestions.size)
        assertEquals("Café em pó", suggestions.first().entry.displayName)
        assertTrue(suggestions.first().daysSinceLastPurchase >= 15)
    }
}
