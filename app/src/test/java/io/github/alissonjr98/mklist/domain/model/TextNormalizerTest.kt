package io.github.alissonjr98.mklist.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun normalizeItemName_removesAccentsSpacesAndLowercases() {
        assertEquals("arroz integral", TextNormalizer.normalizeItemName("  Árroz   Integral  "))
        assertEquals("acucar cristal", TextNormalizer.normalizeItemName("Açúcar Cristal"))
        assertEquals("pao frances", TextNormalizer.normalizeItemName("PÃO\tFrancês\n"))
        assertEquals("", TextNormalizer.normalizeItemName("    "))
    }

    @Test
    fun escapeSqlLike_escapesWildcardsAndBackslash() {
        assertEquals("50\\% off", TextNormalizer.escapeSqlLike("50% off"))
        assertEquals("item\\_1", TextNormalizer.escapeSqlLike("item_1"))
        assertEquals("a\\\\b\\%c\\_d", TextNormalizer.escapeSqlLike("a\\b%c_d"))
    }
}
