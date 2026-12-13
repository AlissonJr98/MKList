package io.github.alissonjr98.mklist.domain.usecase

import io.github.alissonjr98.mklist.domain.model.AppResult
import io.github.alissonjr98.mklist.domain.model.DomainError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputValidatorsTest {

    @Test
    fun validateListName_rejectsBlankAndTooLongAndSanitizesSpaces() {
        assertEquals(
            AppResult.Error(DomainError.ListNameEmpty),
            InputValidators.validateListName("   ")
        )
        assertEquals(
            AppResult.Error(DomainError.ListNameTooLong(InputValidators.MAX_LIST_NAME_LENGTH)),
            InputValidators.validateListName("a".repeat(81))
        )
        assertEquals(
            AppResult.Success("Mercado do mês"),
            InputValidators.validateListName("  Mercado   do  mês ")
        )
    }

    @Test
    fun validateQuantity_acceptsValidRangeAndRejectsInvalid() {
        assertEquals(AppResult.Success(1.5), InputValidators.validateQuantity(1.5))
        assertTrue(InputValidators.validateQuantity(0.0) is AppResult.Error)
        assertTrue(InputValidators.validateQuantity(-2.0) is AppResult.Error)
        assertTrue(InputValidators.validateQuantity(Double.NaN) is AppResult.Error)
        assertTrue(InputValidators.validateQuantity(100_000.0) is AppResult.Error)
    }

    @Test
    fun parseQuantity_acceptsCommaAndDot() {
        assertEquals(1.5, InputValidators.parseQuantity("1,5")!!, 0.0001)
        assertEquals(2.75, InputValidators.parseQuantity("2.75")!!, 0.0001)
        assertNull(InputValidators.parseQuantity("abc"))
        assertNull(InputValidators.parseQuantity("   "))
    }

    @Test
    fun parsePriceToCents_handlesBrazilianAndUsFormatsAndRejectsGarbage() {
        assertEquals(AppResult.Success(null), InputValidators.parsePriceToCents(""))
        assertEquals(AppResult.Success(1250L), InputValidators.parsePriceToCents("12,50"))
        assertEquals(AppResult.Success(1250L), InputValidators.parsePriceToCents("12.50"))
        assertEquals(AppResult.Success(125090L), InputValidators.parsePriceToCents("R$ 1.250,90"))
        assertEquals(AppResult.Success(125090L), InputValidators.parsePriceToCents("$1,250.90"))
        assertEquals(AppResult.Error(DomainError.InvalidPrice), InputValidators.parsePriceToCents("-10"))
        assertEquals(AppResult.Error(DomainError.InvalidPrice), InputValidators.parsePriceToCents("12,ab"))
    }
}
