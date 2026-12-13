package io.github.alissonjr98.mklist.domain.barcode

import io.github.alissonjr98.mklist.domain.model.ScaleBarcodeInfo

/**
 * Decodificador de etiquetas de balanca brasileira (padrao GS1 Brasil EAN-13 iniciando com "2"),
 * usadas em acougue, padaria, frios e hortifruti (Toledo / Filizola).
 *
 * Formato mais comum no Brasil:
 * - Digito 0: '2' (codigo de uso interno / peso ou preco variavel)
 * - Digitos 1..5 (5 digitos) ou 1..6 (6 digitos): codigo PLU do produto no mercado
 * - Digitos 7..11 (5 digitos antes do verificador): valor total em centavos (ex: 01590 = R$ 15,90)
 *   ou peso em gramas (ex: 00450 = 0,450 kg)
 * - Digito 12: digito verificador EAN-13
 */
object ScaleBarcodeParser {

    fun parse(rawBarcode: String): ScaleBarcodeInfo? {
        val digits = rawBarcode.filter { it.isDigit() }
        if (digits.length != 13) return null
        if (!digits.startsWith("2")) return null
        if (!isValidEan13CheckDigit(digits)) return null

        val plu = digits.substring(1, 6)
        val rawValue = digits.substring(7, 12).toLongOrNull() ?: return null
        if (rawValue <= 0L) return null

        // No varejo brasileiro, o campo de 5 digitos quase sempre traz o preco total em centavos
        // (ex: 02490 = R$ 24,90), mas tambem calculamos o equivalente em kg (gramas / 1000)
        // caso a balanca do mercado imprima peso em vez de valor.
        val priceCents = rawValue.takeIf { it in 1L..99_999L }
        val weightKg = rawValue / 1000.0

        return ScaleBarcodeInfo(
            barcode = digits,
            pluCode = plu,
            totalPriceCents = priceCents,
            weightKg = weightKg
        )
    }

    fun isValidEan13CheckDigit(digits: String): Boolean {
        if (digits.length != 13 || digits.any { !it.isDigit() }) return false
        var sum = 0
        for (i in 0 until 12) {
            val digit = digits[i] - '0'
            sum += if (i % 2 == 0) digit else digit * 3
        }
        val expected = (10 - (sum % 10)) % 10
        val actual = digits[12] - '0'
        return expected == actual
    }
}
