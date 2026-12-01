package dev.mayurjain.pocketledger.core.database

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.database.entity.BudgetEntity
import dev.mayurjain.pocketledger.core.database.entity.EntryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PocketLedgerDatabaseTest {

    private lateinit var db: PocketLedgerDatabase

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PocketLedgerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun tearDown() = db.close()

    private fun entry(day: Long, amount: Long, category: Long = DefaultCategories.FOOD, created: Long = day) =
        EntryEntity(type = "EXPENSE", amountMinor = amount, categoryId = category, note = "", epochDay = day, createdAtMillis = created)

    @Test fun defaultCategoriesAreSeededOnce() = runTest {
        db.ensureDefaultCategories()
        db.ensureDefaultCategories()
        assertEquals(DefaultCategories.all.size, db.categoryDao().count())
    }

    @Test fun entriesComeBackNewestFirstWithTheirCategory() = runTest {
        db.ensureDefaultCategories()
        db.entryDao().upsert(entry(day = 100, amount = 500))
        db.entryDao().upsert(entry(day = 102, amount = 700, category = DefaultCategories.RENT))
        db.entryDao().upsert(entry(day = 101, amount = 900))

        val rows = db.entryDao().observeAll().first()
        assertEquals(listOf(102L, 101L, 100L), rows.map { it.entry.epochDay })
        assertEquals("Rent", rows.first().category.name)
    }

    @Test fun rangeQueryIsInclusive() = runTest {
        db.ensureDefaultCategories()
        listOf(9L, 10L, 15L, 20L, 21L).forEach { db.entryDao().upsert(entry(day = it, amount = 100)) }
        db.entryDao().observeBetween(10, 20).test {
            assertEquals(listOf(20L, 15L, 10L), awaitItem().map { it.entry.epochDay })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test fun flowReEmitsOnChange() = runTest {
        db.ensureDefaultCategories()
        db.entryDao().observeAll().test {
            assertTrue(awaitItem().isEmpty())
            val id = db.entryDao().upsert(entry(day = 1, amount = 100))
            assertEquals(1, awaitItem().size)
            db.entryDao().delete(id)
            assertTrue(awaitItem().isEmpty())
        }
    }

    @Test fun upsertUpdatesExistingRow() = runTest {
        db.ensureDefaultCategories()
        val id = db.entryDao().upsert(entry(day = 1, amount = 100))
        db.entryDao().upsert(entry(day = 1, amount = 250).copy(id = id))
        assertEquals(250L, db.entryDao().get(id)?.amountMinor)
        assertEquals(1, db.entryDao().observeAll().first().size)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun entryNeedsAnExistingCategory() = runTest {
        db.entryDao().upsert(entry(day = 1, amount = 100, category = 999))
    }

    @Test fun budgetsUpsertAndDelete() = runTest {
        db.ensureDefaultCategories()
        db.budgetDao().upsert(BudgetEntity(DefaultCategories.FOOD, 5_000_00))
        db.budgetDao().upsert(BudgetEntity(DefaultCategories.FOOD, 6_000_00))
        db.budgetDao().observeAll().test {
            assertEquals(6_000_00L, awaitItem().single().monthlyLimitMinor)
            db.budgetDao().delete(DefaultCategories.FOOD)
            assertTrue(awaitItem().isEmpty())
        }
        assertNull(db.entryDao().get(42))
    }
}
