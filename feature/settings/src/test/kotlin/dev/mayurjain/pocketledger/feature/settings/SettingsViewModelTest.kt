package dev.mayurjain.pocketledger.feature.settings

import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.domain.backup.BackupFailureReason
import dev.mayurjain.pocketledger.core.domain.backup.BackupRepository
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.testing.FakeBackupRepository
import dev.mayurjain.pocketledger.core.testing.FakeBudgetRepository
import dev.mayurjain.pocketledger.core.testing.FakeDemoDataSource
import dev.mayurjain.pocketledger.core.testing.FakeLedgerRepository
import dev.mayurjain.pocketledger.core.testing.FakePreferencesRepository
import dev.mayurjain.pocketledger.core.testing.MainDispatcherRule
import dev.mayurjain.pocketledger.core.testing.TestClock
import dev.mayurjain.pocketledger.core.testing.TestToday
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class SettingsViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val ledger = FakeLedgerRepository()
    private val budgets = FakeBudgetRepository()
    private val prefs = FakePreferencesRepository()
    private val backup = FakeBackupRepository(ledger, budgets, TestClock)
    private val vm by lazy {
        SettingsViewModel(prefs, ledger, FakeDemoDataSource(ledger, budgets), backup, TestClock)
    }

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

    @Test fun encryptedBackupExportAndRestore() = runTest {
        vm.eventFlow.test {
            vm.loadDemoData()
            assertEquals(SettingsEvent.DemoLoaded, awaitItem())
            val expectedEntries = ledger.entries.value.size
            val expectedBudgets = budgets.budgets.value.size

            vm.exportBackup("my-passphrase".toCharArray())
            val ready = awaitItem() as SettingsEvent.BackupReady
            assertEquals("pocket-ledger-$TestToday.plbackup", ready.fileName)
            assertArrayEquals(ready.bytes, vm.takePendingBackup())
            assertNull("pending backup is handed out once", vm.takePendingBackup())

            vm.clearAll()
            assertEquals(SettingsEvent.Cleared, awaitItem())
            budgets.budgets.value = emptyList()

            vm.restoreBackup(ready.bytes, "wrong-pass".toCharArray())
            assertEquals(
                SettingsEvent.BackupFailed(BackupFailureReason.AUTHENTICATION_FAILED),
                awaitItem(),
            )
            assertTrue(ledger.entries.value.isEmpty())

            vm.restoreBackup(ready.bytes, "my-passphrase".toCharArray())
            assertEquals(
                SettingsEvent.BackupRestored(expectedEntries, expectedBudgets),
                awaitItem(),
            )
            assertEquals(expectedEntries, ledger.entries.value.size)
            assertEquals(expectedBudgets, budgets.budgets.value.size)
        }
    }

    @Test fun unexpectedBackupErrorsAreReportedNotThrown() = runTest {
        val failing = object : BackupRepository {
            override suspend fun exportEncryptedBackup(passphrase: CharArray): ByteArray =
                throw IOException("disk full")

            override suspend fun restoreEncryptedBackup(bytes: ByteArray, passphrase: CharArray) =
                throw IOException("db locked")
        }
        val failingVm = SettingsViewModel(prefs, ledger, FakeDemoDataSource(ledger, budgets), failing, TestClock)
        failingVm.eventFlow.test {
            failingVm.exportBackup("my-passphrase".toCharArray())
            assertEquals(SettingsEvent.BackupError, awaitItem())
            assertFalse(failingVm.isBackupBusy.value)
            assertNull(failingVm.takePendingBackup())

            failingVm.restoreBackup(byteArrayOf(1, 2, 3), "my-passphrase".toCharArray())
            assertEquals(SettingsEvent.BackupError, awaitItem())
            assertFalse(failingVm.isBackupBusy.value)
        }
    }
}
