package io.github.alissonjr98.mklist.domain.analytics

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PriceHistoryEntry
import io.github.alissonjr98.mklist.domain.model.PurchaseRecord
import java.util.Calendar
import javax.inject.Inject
import kotlin.math.abs

data class MonthlySpendPoint(
    val year: Int,
    val monthZeroBased: Int,
    val label: String,
    val totalCents: Long,
    val tripsCount: Int
)

data class CategorySpendSlice(
    val category: ItemCategory,
    val totalCents: Long,
    val shareFraction: Float
)

data class SupermarketSpendStat(
    val supermarketName: String,
    val totalRecords: Int,
    val avgPriceCents: Long,
    val lowestWinsCount: Int
)

data class ProductInflationEntry(
    val normalizedName: String,
    val displayName: String,
    val firstPriceCents: Long,
    val latestPriceCents: Long,
    val diffCents: Long,
    val percentChange: Double,
    val latestSupermarketName: String?,
    val recordsCount: Int
)

data class RestockSuggestion(
    val entry: ItemHistoryEntry,
    val daysSinceLastPurchase: Int,
    val estimatedCycleDays: Int
)

data class SpendingAnalyticsSummary(
    val currentMonthSpentCents: Long = 0L,
    val totalTrackedSpentCents: Long = 0L,
    val totalTripsCount: Int = 0,
    val monthlySeries: List<MonthlySpendPoint> = emptyList(),
    val categoryBreakdown: List<CategorySpendSlice> = emptyList(),
    val supermarketStats: List<SupermarketSpendStat> = emptyList(),
    val topPriceIncreases: List<ProductInflationEntry> = emptyList(),
    val topPriceDrops: List<ProductInflationEntry> = emptyList(),
    val trackedProductsCount: Int = 0
)

class SpendingAnalyticsUseCase @Inject constructor() {

    fun buildSummary(
        purchases: List<PurchaseRecord>,
        priceHistory: List<PriceHistoryEntry>,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SpendingAnalyticsSummary {
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)

        var currentMonthSpent = 0L
        var totalSpent = 0L

        val monthBuckets = LinkedHashMap<Pair<Int, Int>, Pair<Long, Int>>()
        // Pre-popula os ultimos 6 meses para manter o grafico de barras sempre alinhado
        for (offset in 5 downTo 0) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowEpochMs
                add(Calendar.MONTH, -offset)
            }
            monthBuckets[cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)] = 0L to 0
        }

        val categoryTotals = LinkedHashMap<ItemCategory, Long>()

        for (purchase in purchases) {
            totalSpent += purchase.totalSpentCents
            val cal = Calendar.getInstance().apply { timeInMillis = purchase.purchasedAtEpochMs }
            val key = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
            if (key.first == currentYear && key.second == currentMonth) {
                currentMonthSpent += purchase.totalSpentCents
            }
            if (monthBuckets.containsKey(key)) {
                val prev = monthBuckets[key] ?: (0L to 0)
                monthBuckets[key] = (prev.first + purchase.totalSpentCents) to (prev.second + 1)
            }
            for (item in purchase.items) {
                val price = item.priceCents ?: continue
                if (price <= 0L) continue
                val subtotal = (price * item.quantity).toLong().coerceAtLeast(0L)
                categoryTotals[item.category] = (categoryTotals[item.category] ?: 0L) + subtotal
            }
        }

        val monthlySeries = monthBuckets.entries.map { (ym, stats) ->
            MonthlySpendPoint(
                year = ym.first,
                monthZeroBased = ym.second,
                label = "%02d/%02d".format(ym.second + 1, ym.first % 100),
                totalCents = stats.first,
                tripsCount = stats.second
            )
        }

        val catTotalSum = categoryTotals.values.sum().coerceAtLeast(1L)
        val categoryBreakdown = categoryTotals.entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
            .map { (cat, cents) ->
                CategorySpendSlice(
                    category = cat,
                    totalCents = cents,
                    shareFraction = (cents.toFloat() / catTotalSum.toFloat()).coerceIn(0f, 1f)
                )
            }

        // Inflacao pessoal + ranking por supermercado a partir do price_history
        val byProduct = priceHistory.groupBy { it.normalizedName }
        val inflationEntries = mutableListOf<ProductInflationEntry>()
        val marketWins = mutableMapOf<String, Int>()
        val marketPrices = mutableMapOf<String, MutableList<Long>>()

        for ((normName, records) in byProduct) {
            val orderedAsc = records.sortedWith(
                compareBy<PriceHistoryEntry> { it.recordedAtEpochMs }.thenBy { it.id }
            )
            // Contabiliza precos por supermercado
            for (r in orderedAsc) {
                val market = r.supermarketName?.trim()?.takeIf { it.isNotEmpty() } ?: continue
                marketPrices.getOrPut(market) { mutableListOf() }.add(r.priceCents)
            }
            // Se o produto foi registrado em 2+ mercados, contabiliza vitoria do menor preco
            val distinctMarkets = orderedAsc.mapNotNull { it.supermarketName?.trim()?.takeIf { m -> m.isNotEmpty() } }.distinct()
            if (distinctMarkets.size >= 2) {
                val cheapestMarket = orderedAsc
                    .filter { !it.supermarketName.isNullOrBlank() }
                    .minByOrNull { it.priceCents }
                    ?.supermarketName?.trim()
                if (!cheapestMarket.isNullOrEmpty()) {
                    marketWins[cheapestMarket] = (marketWins[cheapestMarket] ?: 0) + 1
                }
            }

            if (orderedAsc.size >= 2) {
                val first = orderedAsc.first()
                val latest = orderedAsc.last()
                val diff = latest.priceCents - first.priceCents
                val pct = if (first.priceCents > 0L) {
                    (diff.toDouble() / first.priceCents.toDouble()) * 100.0
                } else {
                    0.0
                }
                inflationEntries.add(
                    ProductInflationEntry(
                        normalizedName = normName,
                        displayName = latest.displayName,
                        firstPriceCents = first.priceCents,
                        latestPriceCents = latest.priceCents,
                        diffCents = diff,
                        percentChange = pct,
                        latestSupermarketName = latest.supermarketName,
                        recordsCount = orderedAsc.size
                    )
                )
            }
        }

        val increases = inflationEntries
            .filter { it.diffCents > 0L }
            .sortedByDescending { it.percentChange }
            .take(10)

        val drops = inflationEntries
            .filter { it.diffCents < 0L }
            .sortedByDescending { abs(it.percentChange) }
            .take(10)

        val supermarketStats = marketPrices.entries
            .map { (market, prices) ->
                SupermarketSpendStat(
                    supermarketName = market,
                    totalRecords = prices.size,
                    avgPriceCents = if (prices.isNotEmpty()) prices.sum() / prices.size else 0L,
                    lowestWinsCount = marketWins[market] ?: 0
                )
            }
            .sortedWith(
                compareByDescending<SupermarketSpendStat> { it.lowestWinsCount }
                    .thenByDescending { it.totalRecords }
            )

        return SpendingAnalyticsSummary(
            currentMonthSpentCents = currentMonthSpent,
            totalTrackedSpentCents = totalSpent,
            totalTripsCount = purchases.size,
            monthlySeries = monthlySeries,
            categoryBreakdown = categoryBreakdown,
            supermarketStats = supermarketStats,
            topPriceIncreases = increases,
            topPriceDrops = drops,
            trackedProductsCount = byProduct.size
        )
    }

    /**
     * Sugere itens recorrentes que "podem estar acabando" com base na frequencia de compra
     * e no tempo decorrido desde a ultima compra (minimo 5 dias, exclui itens ja presentes na lista).
     */
    fun computeRestockSuggestions(
        frequentItems: List<ItemHistoryEntry>,
        priceHistory: List<PriceHistoryEntry>,
        existingNormalizedNames: Set<String>,
        nowEpochMs: Long = System.currentTimeMillis(),
        limit: Int = 8
    ): List<RestockSuggestion> {
        val timestampsByItem = priceHistory.groupBy { it.normalizedName }
            .mapValues { (_, list) -> list.map { it.recordedAtEpochMs }.sorted() }

        val suggestions = mutableListOf<RestockSuggestion>()
        for (entry in frequentItems) {
            if (entry.usageCount < 2) continue
            if (existingNormalizedNames.contains(entry.normalizedName)) continue

            val daysSince = ((nowEpochMs - entry.lastUsedEpochMs) / ONE_DAY_MS).toInt()
            if (daysSince < MIN_DAYS_FOR_RESTOCK) continue

            val historyTimes = timestampsByItem[entry.normalizedName].orEmpty()
            val cycleDays = if (historyTimes.size >= 2) {
                val gaps = historyTimes.zipWithNext { a, b -> ((b - a) / ONE_DAY_MS).toInt() }
                    .filter { it >= 2 }
                if (gaps.isNotEmpty()) gaps.average().toInt().coerceIn(5, 60) else DEFAULT_CYCLE_DAYS
            } else {
                DEFAULT_CYCLE_DAYS
            }

            if (daysSince >= (cycleDays * 0.85).toInt().coerceAtLeast(MIN_DAYS_FOR_RESTOCK)) {
                suggestions.add(
                    RestockSuggestion(
                        entry = entry,
                        daysSinceLastPurchase = daysSince,
                        estimatedCycleDays = cycleDays
                    )
                )
            }
        }

        return suggestions
            .sortedWith(
                compareByDescending<RestockSuggestion> {
                    it.daysSinceLastPurchase.toDouble() / it.estimatedCycleDays.coerceAtLeast(1).toDouble()
                }.thenByDescending { it.entry.usageCount }
            )
            .take(limit)
    }

    companion object {
        private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
        private const val MIN_DAYS_FOR_RESTOCK = 5
        private const val DEFAULT_CYCLE_DAYS = 14
    }
}
