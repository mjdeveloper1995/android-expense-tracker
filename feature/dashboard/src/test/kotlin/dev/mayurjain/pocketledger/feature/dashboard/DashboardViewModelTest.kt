package dev.mayurjain.pocketledger.feature.dashboard

import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.UserPreferences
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
import java.time.YearMonth

class DashboardViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val ledger = FakeLedgerRepository()
    private val budgets = FakeBudgetRepository()
    private val demo = FakeDemoDataSource(ledger, budgets)
    private val prefs = FakePreferencesRepository(UserPreferences(currency = AppCurrency.USD))
    private fun viewModel() = DashboardViewModel(ledger, prefs, demo, TestClock)

    @Test fun emptyLedgerShowsOnboarding_thenDemoDataFillsDashboard() = runTest {
        val vm = viewModel()
        vm.uiState.test {
            assertEquals(DashboardUiState.Empty, awaitItem())
            vm.loadDemoData()
            val ready = expectMostRecentItem() as DashboardUiState.Ready
            assertEquals(TestToday, demo.loadedFor)
            assertEquals(YearMonth.from(TestToday), ready.month)
            assertEquals(AppCurrency.USD, ready.currency)
            assertFalse(ready.canGoForward)
            assertEquals(6, ready.trend.size)
            assertTrue(ready.summary.incomeMinor > 0)
            assertEquals(DashboardUiState.RECENT_COUNT, ready.recent.size)
        }
    }

    @Test fun monthNavigationStopsAtCurrentMonth() = runTest {
        demo.load(TestToday)
        val vm = viewModel()
        vm.uiState.test {
            skipItems(1)
            vm.nextMonth()
            vm.previousMonth()
            val previous = expectMostRecentItem() as DashboardUiState.Ready
            assertEquals(YearMonth.from(TestToday).minusMonths(1), previous.month)
            assertTrue(previous.canGoForward)
            assertTrue(previous.recent.all { YearMonth.from(it.entry.date) == previous.month })
            vm.nextMonth()
            vm.nextMonth()
            assertEquals(YearMonth.from(TestToday), (expectMostRecentItem() as DashboardUiState.Ready).month)
        }
    }
}
