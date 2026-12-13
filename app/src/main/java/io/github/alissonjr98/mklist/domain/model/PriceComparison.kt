package io.github.alissonjr98.mklist.domain.model

import kotlin.math.abs

enum class PriceTrend {
    UP,
    DOWN,
    SAME
}

data class PriceDelta(
    val diffCents: Long,
    val percentChange: Double,
    val trend: PriceTrend
)

data class PriceHistoryEntry(
    val id: Long = 0L,
    val normalizedName: String,
    val displayName: String,
    val priceCents: Long,
    val listName: String,
    val supermarketName: String? = null,
    val recordedAtEpochMs: Long
)

data class PriceComparison(
    val normalizedName: String,
    val displayName: String,
    val lastPriceCents: Long,
    val lastRecordedAtEpochMs: Long,
    val lastListName: String,
    val lastSupermarketName: String? = null,
    val lowestPriceCents: Long,
    val lowestSupermarketName: String? = null,
    val lowestRecordedAtEpochMs: Long = lastRecordedAtEpochMs,
    val highestPriceCents: Long,
    val recordsCount: Int
) {
    fun compareWith(newPriceCents: Long): PriceDelta {
        val diff = newPriceCents - lastPriceCents
        val trend = when {
            diff > 0L -> PriceTrend.UP
            diff < 0L -> PriceTrend.DOWN
            else -> PriceTrend.SAME
        }
        val percent = if (lastPriceCents > 0L) {
            (abs(diff).toDouble() / lastPriceCents.toDouble()) * 100.0
        } else {
            0.0
        }
        return PriceDelta(
            diffCents = diff,
            percentChange = percent,
            trend = trend
        )
    }
}
