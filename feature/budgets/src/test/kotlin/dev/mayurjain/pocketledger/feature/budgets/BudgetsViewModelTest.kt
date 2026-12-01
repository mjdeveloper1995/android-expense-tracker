package dev.mayurjain.pocketledger.feature.budgets

import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.database.DefaultCategories
import dev.mayurjain.pocketledger.core.testing.FakeBudgetRepository
import dev.mayurjain.pocketledger.core.testing.FakeDemoDataSource
import dev.mayurjain.pocketledger.core.testing.FakeLedgerRepository
import dev.mayurjain.pocketledger.core.testing.FakePreferencesRepository
import dev.mayurjain.pocketledger.core.testing.MainDispatcherRule
import dev.mayurjain.pocketledger.core.testing.TestClock
import dev.mayurjain.pocketledger.core.testing.TestToday
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BudgetsViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val ledger = FakeLedgerRepository()
    private val budgets = FakeBudgetRepository()

    @Test fun overviewForCurrentMonth_andEditing() = runTest {
        FakeDemoDataSource(ledger, budgets).load(TestToday)
        val vm = BudgetsViewModel(ledger, budgets, FakePreferencesRepository(), TestClock)

        vm.uiState.test {
            val ready = expectMostRecentItem() as BudgetsUiState.Ready
            assertEquals(16, ready.daysLeft) // 15 Dec -> 31 Dec
            assertEquals(6, ready.overview.statuses.size)
            assertTrue(ready.overview.statuses.all { it.spentMinor >= 0 })

            assertFalse(vm.setBudget(DefaultCategories.HEALTH, "abc"))
            assertTrue(vm.setBudget(DefaultCategories.HEALTH, "2,000"))
            val withHealth = expectMostRecentItem() as BudgetsUiState.Ready
            assertEquals(2_000_00L, withHealth.overview.statuses.first { it.category.id == DefaultCategories.HEALTH }.limitMinor)

            vm.removeBudget(DefaultCategories.HEALTH)
            val removed = expectMostRecentItem() as BudgetsUiState.Ready
            assertTrue(removed.overview.unbudgeted.any { it.id == DefaultCategories.HEALTH })
        }
    }
}
