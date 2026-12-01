package dev.mayurjain.pocketledger.feature.settings

import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.testing.FakeBudgetRepository
import dev.mayurjain.pocketledger.core.testing.FakeDemoDataSource
import dev.mayurjain.pocketledger.core.testing.FakeLedgerRepository
import dev.mayurjain.pocketledger.core.testing.FakePreferencesRepository
import dev.mayurjain.pocketledger.core.testing.MainDispatcherRule
import dev.mayurjain.pocketledger.core.testing.TestClock
import dev.mayurjain.pocketledger.core.testing.TestToday
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val ledger = FakeLedgerRepository()
    private val budgets = FakeBudgetRepository()
    private val prefs = FakePreferencesRepository()
    private val vm by lazy { SettingsViewModel(prefs, ledger, FakeDemoDataSource(ledger, budgets), TestClock) }

    @Test fun preferencesUpdate() = runTest {
        vm.uiState.test {
            awaitItem()
            vm.setTheme(ThemePreference.DARK)
            vm.setCurrency(AppCurrency.EUR)
            val latest = expectMostRecentItem()
            assertEquals(ThemePreference.DARK, latest.theme)
            assertEquals(AppCurrency.EUR, latest.currency)
        }
    }

    @Test fun exportDemoAndClear() = runTest {
        vm.eventFlow.test {
            vm.exportCsv()
            assertEquals(SettingsEvent.NothingToExport, awaitItem())

            vm.loadDemoData()
            assertEquals(SettingsEvent.DemoLoaded, awaitItem())

            vm.exportCsv()
            val export = awaitItem() as SettingsEvent.ExportReady
            assertEquals("pocket-ledger-$TestToday.csv", export.fileName)
            assertEquals(ledger.entries.value.size + 1, export.csv.trimEnd().lines().size)
            assertTrue(export.csv.contains(",INR,"))

            vm.clearAll()
            assertEquals(SettingsEvent.Cleared, awaitItem())
            assertTrue(ledger.entries.value.isEmpty())
        }
    }
}
