package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.money.MoneyFormatter
import dev.mayurjain.pocketledger.core.model.AppCurrency
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyFormatterTest {

    @Test fun `INR uses lakh grouping`() {
        assertEquals("₹12,34,567.89", MoneyFormatter.format(123_456_789, AppCurrency.INR))
        assertEquals("₹1,00,00,000.00", MoneyFormatter.format(1_000_000_000, AppCurrency.INR))
    }

    @Test fun `USD uses groups of three`() {
        assertEquals("$1,234,567.89", MoneyFormatter.format(123_456_789, AppCurrency.USD))
    }

    @Test fun `small amounts and padding`() {
        assertEquals("₹0.05", MoneyFormatter.format(5, AppCurrency.INR))
        assertEquals("€999.10", MoneyFormatter.format(99_910, AppCurrency.EUR))
    }

    @Test fun `signs`() {
        assertEquals("−₹250.00", MoneyFormatter.format(-25_000, AppCurrency.INR))
        assertEquals("+₹250.00", MoneyFormatter.format(25_000, AppCurrency.INR, showSign = true))
        assertEquals("₹0.00", MoneyFormatter.format(0, AppCurrency.INR, showSign = true))
    }

    @Test fun `whole and compact`() {
        assertEquals("₹1,25,000", MoneyFormatter.formatWhole(12_500_099, AppCurrency.INR))
        assertEquals("₹950", MoneyFormatter.formatCompact(95_000, AppCurrency.INR))
        assertEquals("$1.5K", MoneyFormatter.formatCompact(150_000, AppCurrency.USD))
        assertEquals("$12K", MoneyFormatter.formatCompact(1_240_000, AppCurrency.USD))
        assertEquals("£2.5M", MoneyFormatter.formatCompact(250_000_000, AppCurrency.GBP))
    }
}
