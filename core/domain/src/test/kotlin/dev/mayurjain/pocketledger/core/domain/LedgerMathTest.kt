package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.summary.LedgerMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LedgerMathTest {

    private val dec = YearMonth.of(2026, 12)
    private val entries = listOf(
        entry(salary, 80_000_00, LocalDate.of(2026, 12, 1)),
        entry(rent, 20_000_00, LocalDate.of(2026, 12, 2)),
        entry(food, 3_000_00, LocalDate.of(2026, 12, 3)),
        entry(food, 2_000_00, LocalDate.of(2026, 12, 10)),
        entry(travel, 5_000_00, LocalDate.of(2026, 11, 20)), // previous month
    )

    @Test fun `summarize counts only the month`() {
        val s = LedgerMath.summarize(entries, dec)
        assertEquals(80_000_00, s.incomeMinor)
        assertEquals(25_000_00, s.expenseMinor)
        assertEquals(55_000_00, s.balanceMinor)
        assertEquals(4, s.entryCount)
        assertEquals(0.6875f, s.savingsRate!!, 0.0001f)
    }

    @Test fun `category breakdown is sorted with shares`() {
        val shares = LedgerMath.summarize(entries, dec).spendingByCategory
        assertEquals(listOf("Rent", "Food"), shares.map { it.category.name })
        assertEquals(0.8f, shares[0].share, 0.0001f)
        assertEquals(5_000_00, shares[1].totalMinor)
    }

    @Test fun `empty month has no savings rate`() {
        val s = LedgerMath.summarize(entries, YearMonth.of(2025, 1))
        assertEquals(0, s.expenseMinor)
        assertNull(s.savingsRate)
    }

    @Test fun `trend fills missing months with zero, oldest first`() {
        val trend = LedgerMath.monthlyTrend(entries, dec, count = 3)
        assertEquals(listOf(YearMonth.of(2026, 10), YearMonth.of(2026, 11), dec), trend.map { it.month })
        assertEquals(0, trend[0].expenseMinor)
        assertEquals(5_000_00, trend[1].expenseMinor)
        assertEquals(80_000_00, trend[2].incomeMinor)
    }
}
