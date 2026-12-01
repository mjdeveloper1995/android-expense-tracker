package dev.mayurjain.pocketledger.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.data.demo.DemoData
import dev.mayurjain.pocketledger.core.data.demo.RoomDemoDataSource
import dev.mayurjain.pocketledger.core.data.repository.RoomBudgetRepository
import dev.mayurjain.pocketledger.core.data.repository.RoomLedgerRepository
import dev.mayurjain.pocketledger.core.database.DefaultCategories
import dev.mayurjain.pocketledger.core.database.PocketLedgerDatabase
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class RoomLedgerRepositoryTest {

    private lateinit var db: PocketLedgerDatabase
    private lateinit var repo: RoomLedgerRepository
    private val today = LocalDate.of(2026, 12, 15)

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Context>(),
            PocketLedgerDatabase::class.java,
        ).allowMainThreadQueries().build()
        repo = RoomLedgerRepository(db)
    }

    @After fun tearDown() = db.close()

    private fun lunch(id: Long = 0) = LedgerEntry(
        id = id,
        type = EntryType.EXPENSE,
        amountMinor = 450_00,
        categoryId = DefaultCategories.FOOD,
        note = "Lunch",
        date = today,
        createdAt = Instant.parse("2026-12-15T12:00:00Z"),
    )

    @Test fun categoriesAreSeededOnFirstRead() = runTest {
        val categories = repo.observeCategories().first()
        assertEquals(DefaultCategories.all.size, categories.size)
        assertEquals(EntryType.INCOME, categories.first().type)
    }

    @Test fun saveUpdateDeleteRestore() = runTest {
        repo.observeCategories().first()
        val id = repo.saveEntry(lunch())
        assertEquals(id, repo.saveEntry(lunch(id).copy(amountMinor = 500_00)))
        assertEquals(500_00L, repo.getEntry(id)?.amountMinor)

        repo.observeEntries().test {
            assertEquals(1, awaitItem().size)
            val removed = repo.deleteEntry(id)!!
            assertTrue(awaitItem().isEmpty())
            repo.restoreEntry(removed)
            assertEquals(id, awaitItem().single().entry.id)
        }
        assertNull(repo.deleteEntry(9_999))
    }

    @Test fun demoDataLoadsAndClearKeepsCategories() = runTest {
        RoomDemoDataSource(db).load(today)
        val all = repo.observeEntries().first()
        assertEquals(DemoData.entries(today).size, all.size)
        assertTrue(all.all { !it.entry.date.isAfter(today) })
        assertEquals(DemoData.budgets.size, RoomBudgetRepository(db.budgetDao()).observeBudgets().first().size)

        val december = repo.observeEntriesBetween(LocalDate.of(2026, 12, 1), today).first()
        assertTrue(december.isNotEmpty())
        assertTrue(december.all { it.entry.date.monthValue == 12 })

        repo.clearAll()
        assertTrue(repo.observeEntries().first().isEmpty())
        assertEquals(DefaultCategories.all.size, repo.observeCategories().first().size)
    }
}
