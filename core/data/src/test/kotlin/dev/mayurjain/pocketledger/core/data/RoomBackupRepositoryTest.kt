package dev.mayurjain.pocketledger.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.mayurjain.pocketledger.core.data.demo.DemoData
import dev.mayurjain.pocketledger.core.data.demo.RoomDemoDataSource
import dev.mayurjain.pocketledger.core.data.repository.RoomBackupRepository
import dev.mayurjain.pocketledger.core.data.repository.RoomBudgetRepository
import dev.mayurjain.pocketledger.core.data.repository.RoomLedgerRepository
import dev.mayurjain.pocketledger.core.database.DefaultCategories
import dev.mayurjain.pocketledger.core.database.PocketLedgerDatabase
import dev.mayurjain.pocketledger.core.domain.backup.BackupCipher
import dev.mayurjain.pocketledger.core.domain.backup.BackupCodec
import dev.mayurjain.pocketledger.core.domain.backup.BackupData
import dev.mayurjain.pocketledger.core.domain.backup.BackupFailureReason
import dev.mayurjain.pocketledger.core.domain.backup.BackupRestoreResult
import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomBackupRepositoryTest {

    private lateinit var db: PocketLedgerDatabase
    private lateinit var ledger: RoomLedgerRepository
    private lateinit var budgets: RoomBudgetRepository
    private lateinit var backup: RoomBackupRepository
    private val today = LocalDate.of(2026, 12, 15)
    private val clock = Clock.fixed(today.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val passphrase = "strong-passphrase".toCharArray()

    /**
     * In-memory codec for Robolectric DB transaction tests: avoids JDK JarVerifier failing
     * against Robolectric's Conscrypt provider. Real AES-GCM crypto is tested in BackupCodecTest.
     */
    private class InMemoryTestCodec : BackupCodec {
        private var stored: Pair<String, BackupData>? = null
        private val marker = "TESTBK".encodeToByteArray()

        override fun encode(
            entries: List<LedgerEntry>,
            budgets: List<Budget>,
            exportedAt: Instant,
            passphrase: CharArray,
            iterations: Int,
        ): ByteArray {
            stored = passphrase.concatToString() to BackupData(entries, budgets, exportedAt)
            return marker
        }

        override fun decode(
            envelope: ByteArray,
            passphrase: CharArray,
            categoriesById: Map<Long, Category>,
        ): BackupCodec.DecodeResult {
            if (passphrase.isEmpty()) return BackupCodec.DecodeResult.Failure(BackupFailureReason.EMPTY_PASSPHRASE)
            if (!envelope.contentEquals(marker)) return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_FORMAT)
            val (expectedPass, data) = stored ?: return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            if (passphrase.concatToString() != expectedPass) {
                return BackupCodec.DecodeResult.Failure(BackupFailureReason.AUTHENTICATION_FAILED)
            }
            val cleanEntries = data.entries.map { it.copy(id = 0) }
            return BackupCodec.DecodeResult.Success(data.copy(entries = cleanEntries))
        }
    }

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            PocketLedgerDatabase::class.java,
        ).allowMainThreadQueries().build()
        ledger = RoomLedgerRepository(db)
        budgets = RoomBudgetRepository(db.budgetDao())
        backup = RoomBackupRepository(db, clock, InMemoryTestCodec(), BackupCipher.MIN_ITERATIONS)
    }

    @After fun tearDown() = db.close()

    @Test fun exportClearAndRestoreRestoresEntriesAndBudgets() = runTest {
        RoomDemoDataSource(db).load(today)
        val expectedEntries = ledger.observeEntries().first().size
        val expectedBudgets = budgets.observeBudgets().first().size

        val exported = backup.exportEncryptedBackup(passphrase)
        ledger.clearAll()
        assertTrue(ledger.observeEntries().first().isEmpty())
        assertTrue(budgets.observeBudgets().first().isEmpty())

        val result = backup.restoreEncryptedBackup(exported, passphrase)
        assertEquals(BackupRestoreResult.Success(expectedEntries, expectedBudgets), result)
        assertEquals(DemoData.entries(today).size, ledger.observeEntries().first().size)
        assertEquals(DemoData.budgets.size, budgets.observeBudgets().first().size)
    }

    @Test fun failedRestoreLeavesExistingDataIntact() = runTest {
        RoomDemoDataSource(db).load(today)
        val exported = backup.exportEncryptedBackup(passphrase)

        ledger.clearAll()
        ledger.observeCategories().first()
        ledger.saveEntry(
            LedgerEntry(
                type = EntryType.EXPENSE,
                amountMinor = 250_00,
                categoryId = DefaultCategories.FOOD,
                note = "Existing coffee",
                date = today,
                createdAt = Instant.now(clock),
            ),
        )
        budgets.setBudget(DefaultCategories.FOOD, 5_000_00)

        val wrongPass = backup.restoreEncryptedBackup(exported, "wrong-pass".toCharArray())
        assertEquals(BackupRestoreResult.Failure(BackupFailureReason.AUTHENTICATION_FAILED), wrongPass)
        assertEquals(1, ledger.observeEntries().first().size)
        assertEquals("Existing coffee", ledger.observeEntries().first().single().entry.note)
        assertEquals(1, budgets.observeBudgets().first().size)

        val badBytes = backup.restoreEncryptedBackup("bad".encodeToByteArray(), passphrase)
        assertEquals(BackupRestoreResult.Failure(BackupFailureReason.INVALID_FORMAT), badBytes)
        assertEquals(1, ledger.observeEntries().first().size)
        assertEquals(1, budgets.observeBudgets().first().size)
    }
}
