package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.summary.BudgetHealth
import dev.mayurjain.pocketledger.core.domain.summary.BudgetMath
import dev.mayurjain.pocketledger.core.model.Budget
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BudgetMathTest {

    private val month = YearMonth.of(2026, 12)

    @Test fun `statuses are sorted by urgency and health is computed`() {
        val overview = BudgetMath.overview(
            month = month,
            budgets = listOf(Budget(food.id, 5_000_00), Budget(rent.id, 20_000_00), Budget(travel.id, 10_000_00)),
            categories = listOf(food, rent, travel, salary),
            entries = listOf(
                entry(food, 6_000_00, LocalDate.of(2026, 12, 4)),
                entry(rent, 17_000_00, LocalDate.of(2026, 12, 1)),
                entry(travel, 9_000_00, LocalDate.of(2026, 11, 30)), // other month: ignored
            ),
        )
        assertEquals(listOf("Food", "Rent", "Travel"), overview.statuses.map { it.category.name })
        assertEquals(
            listOf(BudgetHealth.OVER, BudgetHealth.WARNING, BudgetHealth.ON_TRACK),
            overview.statuses.map { it.health },
        )
        assertEquals(-1_000_00, overview.statuses[0].remainingMinor)
        assertEquals(35_000_00, overview.totalLimitMinor)
        assertEquals(23_000_00, overview.totalSpentMinor)
    }

    @Test fun `income categories are never budgetable`() {
        val overview = BudgetMath.overview(month, emptyList(), listOf(food, salary), emptyList())
        assertEquals(listOf(food), overview.unbudgeted)
    }
}
