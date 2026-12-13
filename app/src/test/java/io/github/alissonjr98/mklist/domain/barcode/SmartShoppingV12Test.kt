package io.github.alissonjr98.mklist.domain.barcode

import io.github.alissonjr98.mklist.data.location.SupermarketLocator
import io.github.alissonjr98.mklist.ui.listdetail.UnitPriceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartShoppingV12Test {

    @Test
    fun scaleBarcodeParser_decodesValidBrazilianScaleLabel() {
        // Monta um EAN-13 de balanca brasileira valido: 2 + PLU(01234) + 0 + preco(02490 = R$ 24,90) + digito verificador
        val base12 = "201234002490"
        val checkDigit = computeEan13CheckDigit(base12)
        val ean13 = base12 + checkDigit

        val parsed = ScaleBarcodeParser.parse(ean13)
        assertNotNull(parsed)
        assertEquals("01234", parsed!!.pluCode)
        assertEquals(2490L, parsed.totalPriceCents)
        assertEquals(2.490, parsed.weightKg!!, 0.0001)
    }

    @Test
    fun scaleBarcodeParser_rejectsStandardRetailBarcode() {
        // Codigo brasileiro normal comecando com 789 (nao e balanca)
        assertNull(ScaleBarcodeParser.parse("7891000100103"))
    }

    @Test
    fun scaleBarcodeParser_rejectsInvalidCheckDigit() {
        assertNull(ScaleBarcodeParser.parse("2012340024900"))
    }

    @Test
    fun unitPriceCalculator_identifiesCheaperPackageAcrossGramsAndKilograms() {
        // Opcao A: 800g por R$ 12,00 (= R$ 15,00/kg)
        // Opcao B: 1,6kg por R$ 20,80 (= R$ 13,00/kg) -> B vence economizando ~13,3%
        val result = UnitPriceCalculator.compare(
            priceCentsA = 1200L,
            amountA = 800.0,
            isSubUnitA = true,
            priceCentsB = 2080L,
            amountB = 1.6,
            isSubUnitB = false
        )

        assertNotNull(result)
        assertEquals(1500L, result!!.unitPriceCentsA)
        assertEquals(1300L, result.unitPriceCentsB)
        assertEquals(2, result.winner)
        assertTrue(result.savingsPercent > 13.0 && result.savingsPercent < 14.0)
    }

    @Test
    fun unitPriceCalculator_detectsExactTie() {
        val result = UnitPriceCalculator.compare(
            priceCentsA = 500L,
            amountA = 500.0,
            isSubUnitA = true,
            priceCentsB = 1000L,
            amountB = 1.0,
            isSubUnitB = false
        )

        assertNotNull(result)
        assertEquals(0, result!!.winner)
    }

    @Test
    fun supermarketLocator_haversineComputesAccurateShortDistance() {
        // ~111 metros de diferenca em 0.001 grau de latitude
        val meters = SupermarketLocator.haversineMeters(
            lat1 = -23.5505,
            lon1 = -46.6333,
            lat2 = -23.5515,
            lon2 = -46.6333
        )
        assertTrue("Expected ~111m but got $meters", meters in 105..118)
    }

    private fun computeEan13CheckDigit(first12: String): Int {
        var sum = 0
        for (i in 0 until 12) {
            val d = first12[i] - '0'
            sum += if (i % 2 == 0) d else d * 3
        }
        return (10 - (sum % 10)) % 10
    }
}
