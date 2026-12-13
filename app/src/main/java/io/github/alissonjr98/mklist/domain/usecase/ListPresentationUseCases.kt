package io.github.alissonjr98.mklist.domain.usecase

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.ShoppingItem
import javax.inject.Inject

data class ListTotals(
    val totalItemsCount: Int = 0,
    val checkedItemsCount: Int = 0,
    val estimatedTotalCents: Long = 0L,
    val checkedTotalCents: Long = 0L
) {
    val remainingItemsCount: Int
        get() = (totalItemsCount - checkedItemsCount).coerceAtLeast(0)
}

data class CategorySection(
    val category: ItemCategory,
    val items: List<ShoppingItem>
)

class CalculateListTotalsUseCase @Inject constructor() {

    operator fun invoke(items: List<ShoppingItem>): ListTotals {
        var checkedCount = 0
        var estimatedTotal = 0L
        var checkedTotal = 0L

        for (item in items) {
            val subtotal = item.subtotalCents() ?: 0L
            estimatedTotal = ShoppingItem.safeAddCents(estimatedTotal, subtotal)
            if (item.isChecked) {
                checkedCount++
                checkedTotal = ShoppingItem.safeAddCents(checkedTotal, subtotal)
            }
        }

        return ListTotals(
            totalItemsCount = items.size,
            checkedItemsCount = checkedCount,
            estimatedTotalCents = estimatedTotal,
            checkedTotalCents = checkedTotal
        )
    }

    fun groupByCategory(items: List<ShoppingItem>): List<CategorySection> {
        return items
            .groupBy { it.category }
            .entries
            .sortedBy { it.key.defaultAisleOrder }
            .map { (category, categoryItems) ->
                CategorySection(
                    category = category,
                    items = categoryItems.sortedWith(compareBy<ShoppingItem> { it.sortOrder }.thenBy { it.id })
                )
            }
    }
}

class FormatShareListTextUseCase @Inject constructor(
    private val calculateTotals: CalculateListTotalsUseCase
) {
    data class Labels(
        val checkedSectionTitle: String,
        val estimatedTotalLabel: String,
        val checkedTotalLabel: String,
        val categoryLabel: (ItemCategory) -> String,
        val unitLabel: (ItemUnit) -> String,
        val formatQuantity: (Double) -> String,
        val formatCurrency: (Long) -> String
    )

    operator fun invoke(
        listName: String,
        items: List<ShoppingItem>,
        groupByCategory: Boolean,
        labels: Labels
    ): String = buildString {
        appendLine("🛒 $listName")
        appendLine()

        val unchecked = items.filterNot { it.isChecked }
        val checked = items.filter { it.isChecked }

        if (groupByCategory) {
            val sections = calculateTotals.groupByCategory(unchecked)
            sections.forEach { section ->
                appendLine("▸ ${labels.categoryLabel(section.category)}")
                section.items.forEach { item ->
                    appendLine(formatItemLine(item, labels))
                }
                appendLine()
            }
        } else {
            unchecked.forEach { item ->
                appendLine(formatItemLine(item, labels))
            }
            if (unchecked.isNotEmpty()) appendLine()
        }

        if (checked.isNotEmpty()) {
            appendLine("✅ ${labels.checkedSectionTitle} (${checked.size})")
            checked.forEach { item ->
                appendLine(formatItemLine(item, labels))
            }
            appendLine()
        }

        val totals = calculateTotals(items)
        if (totals.estimatedTotalCents > 0L) {
            appendLine("${labels.estimatedTotalLabel}: ${labels.formatCurrency(totals.estimatedTotalCents)}")
            if (totals.checkedTotalCents > 0L) {
                appendLine("${labels.checkedTotalLabel}: ${labels.formatCurrency(totals.checkedTotalCents)}")
            }
        }
    }.trimEnd()

    private fun formatItemLine(item: ShoppingItem, labels: Labels): String {
        val checkbox = if (item.isChecked) "[x]" else "[ ]"
        val qty = labels.formatQuantity(item.quantity)
        val unit = labels.unitLabel(item.unit)
        val pricePart = item.subtotalCents()?.let { " — ${labels.formatCurrency(it)}" } ?: ""
        val notePart = if (item.note.isNotBlank()) " (${item.note})" else ""
        return "$checkbox ${item.name} ($qty $unit)$pricePart$notePart"
    }
}
