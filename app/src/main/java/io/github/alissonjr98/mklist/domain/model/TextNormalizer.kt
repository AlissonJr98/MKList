package io.github.alissonjr98.mklist.domain.model

import java.text.Normalizer
import java.util.Locale

object TextNormalizer {

    private val combiningMarksRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val multipleSpacesRegex = Regex("\\s+")

    /**
     * Normaliza o nome de um item para evitar duplicatas no historico
     * (ex.: "  Arroz  Integral " e "árroz integral" viram "arroz integral").
     */
    fun normalizeItemName(raw: String): String {
        val collapsed = raw.trim().replace(multipleSpacesRegex, " ")
        if (collapsed.isEmpty()) return ""
        val decomposed = Normalizer.normalize(collapsed, Normalizer.Form.NFD)
        return combiningMarksRegex.replace(decomposed, "").lowercase(Locale.ROOT)
    }

    /**
     * Escapa caracteres especiais do operador SQL LIKE (%, _ e \)
     * para que a busca trate a entrada do usuario sempre como texto literal.
     */
    fun escapeSqlLike(raw: String): String {
        return raw
            .replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }
}
