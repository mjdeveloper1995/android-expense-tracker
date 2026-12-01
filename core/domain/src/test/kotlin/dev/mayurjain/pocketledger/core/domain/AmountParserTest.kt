package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.money.AmountParser
import dev.mayurjain.pocketledger.core.domain.money.AmountParser.Result
import org.junit.Assert.assertEquals
import org.junit.Test

class AmountParserTest {

    @Test fun `valid amounts become minor units`() {
        assertEquals(Result.Valid(1_250_00), AmountParser.parse("1250"))
        assertEquals(Result.Valid(1_234_50), AmountParser.parse(" 1,234.5 "))
        assertEquals(Result.Valid(5), AmountParser.parse(".05"))
        assertEquals(Result.Valid(1_000), AmountParser.parse("10."))
    }

    @Test fun `invalid input is explained`() {
        assertEquals(Result.Empty, AmountParser.parse("  "))
        assertEquals(Result.NotANumber, AmountParser.parse("12a"))
        assertEquals(Result.NotANumber, AmountParser.parse("."))
        assertEquals(Result.NotANumber, AmountParser.parse("-5"))
        assertEquals(Result.NotPositive, AmountParser.parse("0.00"))
        assertEquals(Result.TooManyDecimals, AmountParser.parse("1.234"))
        assertEquals(Result.TooLarge, AmountParser.parse("100000001"))
    }

    @Test fun `round trips back to an editable string`() {
        assertEquals("123.45", AmountParser.toInput(12_345))
        assertEquals("12", AmountParser.toInput(1_200))
        assertEquals("12.5", AmountParser.toInput(1_250))
    }
}
