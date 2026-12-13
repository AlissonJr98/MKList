package io.github.alissonjr98.mklist.domain.parser

import io.github.alissonjr98.mklist.domain.catalog.ProductCatalog
import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import io.github.alissonjr98.mklist.domain.usecase.InputValidators
import java.util.Locale

data class ParsedShoppingItem(
    val name: String,
    val quantity: Double,
    val unit: ItemUnit,
    val category: ItemCategory,
    val catalogProductId: String? = null
)

/**
 * Interpreta listas de compras coladas do WhatsApp ou ditadas por voz.
 * Ex.: "traz pao, 2 litros de leite, 500g de mussarela, 3 detergentes e esponja"
 */
object SmartTextListParser {

    private val leadingFillerRegex = Regex(
        """^(?:oi+|ol[aá]|bom dia|boa tarde|boa noite|amor|pfv|por favor|precis[ao](?:\s+de)?|compr(?:a|ar)|traz(?:er)?|peg(?:a|ar)|falt(?:a|ou)|lista(?:\s+de\s+compras)?)\b[\s:,-]*""",
        RegexOption.IGNORE_CASE
    )

    // Ex.: "2 litros de leite", "500g de mussarela", "1,5 kg carne", "3x arroz", "2 pct cafe"
    // IMPORTANTE: tokens mais longos ANTES dos curtos + \b para "litros" nao casar apenas "l"
    private val qtyUnitRegex = Regex(
        """^(\d+(?:[.,]\d+)?)\s*(?:x\s*)?(?:(quilos?|kilos?|kg|gramas?|g|mililitros?|ml|litros?|l|pacotes?|pcts?|caixas?|cxs?|unidades?|unid|un)\b)?\s*(?:(?:de|da|do)\s+)?(.+)$""",
        RegexOption.IGNORE_CASE
    )

    private val trailingQtyRegex = Regex(
        """^(.+?)\s*[-–:]\s*(\d+(?:[.,]\d+)?)\s*(kg|g|ml|l|pct|cx|un)?$""",
        RegexOption.IGNORE_CASE
    )

    private val spokenNumbers = mapOf(
        "um" to "1",
        "uma" to "1",
        "dois" to "2",
        "duas" to "2",
        "três" to "3",
        "tres" to "3",
        "quatro" to "4",
        "cinco" to "5",
        "seis" to "6",
        "meia duzia" to "6",
        "meia dúzia" to "6",
        "sete" to "7",
        "oito" to "8",
        "nove" to "9",
        "dez" to "10",
        "uma duzia" to "12",
        "uma dúzia" to "12"
    )

    fun parse(rawText: String, maxItems: Int = 60): List<ParsedShoppingItem> {
        if (rawText.isBlank()) return emptyList()

        // Divide por quebras de linha, ponto-e-virgula ou virgula que NAO seja decimal (ex.: preserva "1,5 kg")
        val rawSegments = rawText
            .replace("\r\n", "\n")
            .split(Regex("""[\n;]+|,(?!\d)"""))
            .flatMap { segment ->
                // Divide " e " apenas quando nao fizer parte de nomes compostos como "coxa e sobrecoxa" ou "pao de queijo"
                splitByConjunction(segment)
            }

        val results = mutableListOf<ParsedShoppingItem>()
        val seenNames = HashSet<String>()

        for (rawSegment in rawSegments) {
            if (results.size >= maxItems) break
            val parsed = parseSingleSegment(rawSegment) ?: continue
            val normKey = TextNormalizer.normalizeItemName(parsed.name)
            if (normKey.isEmpty() || !seenNames.add(normKey)) continue
            results.add(parsed)
        }
        return results
    }

    private fun splitByConjunction(segment: String): List<String> {
        val trimmed = segment.trim()
        if (trimmed.isEmpty()) return emptyList()
        val lower = trimmed.lowercase(Locale.ROOT)
        // Mantem nomes compostos conhecidos do catalogo intactos
        if (lower.contains("coxa e sobrecoxa") || lower.contains("sal e pimenta")) {
            return listOf(trimmed)
        }
        return trimmed.split(Regex("""\s+(?:e|and)\s+""", RegexOption.IGNORE_CASE))
    }

    private fun parseSingleSegment(rawSegment: String): ParsedShoppingItem? {
        var cleaned = rawSegment.trim()
        if (cleaned.isEmpty()) return null

        // Remove prefixos conversacionais do WhatsApp (pode repetir 2x ex: "oi amor, traz ...")
        repeat(3) {
            val next = leadingFillerRegex.replaceFirst(cleaned, "").trim()
            if (next == cleaned) return@repeat
            cleaned = next
        }

        // Remove marcadores de lista (-, *, •, checkboxes) sem tocar em quantidades numericas
        cleaned = cleaned.replaceFirst(Regex("""^[\s•\-*✓✔✅☐☑]+\s*"""), "").trim()
        // Remove numeracao de lista apenas quando houver separador explicito ("1) ", "2. ", "3] ")
        cleaned = cleaned.replaceFirst(Regex("""^\d+[.)\]]\s+"""), "").trim()

        if (cleaned.isEmpty()) return null

        // Converte numeros falados por extenso no inicio ("dois litros de leite" -> "2 litros de leite")
        cleaned = replaceLeadingSpokenNumber(cleaned)

        var quantity = 1.0
        var parsedUnit: ItemUnit? = null
        var itemName = cleaned

        val leadMatch = qtyUnitRegex.matchEntire(cleaned)
        if (leadMatch != null) {
            val numStr = leadMatch.groupValues[1].replace(",", ".")
            val unitToken = leadMatch.groupValues[2].trim()
            val restName = leadMatch.groupValues[3].trim()
            val parsedNum = numStr.toDoubleOrNull()
            if (parsedNum != null && parsedNum > 0.0 && restName.length >= 2) {
                quantity = parsedNum.coerceAtMost(InputValidators.MAX_QUANTITY)
                parsedUnit = mapUnitToken(unitToken)
                itemName = restName
            }
        } else {
            val trailMatch = trailingQtyRegex.matchEntire(cleaned)
            if (trailMatch != null) {
                val baseName = trailMatch.groupValues[1].trim()
                val numStr = trailMatch.groupValues[2].replace(",", ".")
                val unitToken = trailMatch.groupValues[3].trim()
                val parsedNum = numStr.toDoubleOrNull()
                if (parsedNum != null && parsedNum > 0.0 && baseName.length >= 2) {
                    quantity = parsedNum.coerceAtMost(InputValidators.MAX_QUANTITY)
                    parsedUnit = mapUnitToken(unitToken)
                    itemName = baseName
                }
            }
        }

        itemName = InputValidators.sanitizeSingleLine(itemName)
            .trim('.', '!', '?', '-', ':')
            .take(InputValidators.MAX_ITEM_NAME_LENGTH)
        if (itemName.length < 2) return null

        val capitalized = itemName.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }

        val catalogMatch = ProductCatalog.findBestMatch(capitalized)
        return ParsedShoppingItem(
            name = capitalized,
            quantity = quantity,
            unit = parsedUnit ?: catalogMatch?.defaultUnit ?: ItemUnit.UNIT,
            category = catalogMatch?.category ?: ItemCategory.OTHER,
            catalogProductId = catalogMatch?.id
        )
    }

    private fun replaceLeadingSpokenNumber(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        for ((word, digit) in spokenNumbers) {
            if (lower.startsWith("$word ")) {
                return digit + text.substring(word.length)
            }
        }
        return text
    }

    private fun mapUnitToken(token: String): ItemUnit? {
        if (token.isEmpty()) return null
        return when (token.lowercase(Locale.ROOT)) {
            "kg", "quilo", "quilos", "kilo", "kilos" -> ItemUnit.KG
            "g", "grama", "gramas" -> ItemUnit.GRAM
            "l", "litro", "litros" -> ItemUnit.LITER
            "ml", "mililitro", "mililitros" -> ItemUnit.ML
            "pct", "pcts", "pacote", "pacotes" -> ItemUnit.PACK
            "cx", "cxs", "caixa", "caixas" -> ItemUnit.BOX
            "un", "unid", "unidade", "unidades" -> ItemUnit.UNIT
            else -> null
        }
    }
}
