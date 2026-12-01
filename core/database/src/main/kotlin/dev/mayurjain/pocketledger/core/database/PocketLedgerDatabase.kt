package dev.mayurjain.pocketledger.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import dev.mayurjain.pocketledger.core.database.dao.BudgetDao
import dev.mayurjain.pocketledger.core.database.dao.CategoryDao
import dev.mayurjain.pocketledger.core.database.dao.EntryDao
import dev.mayurjain.pocketledger.core.database.entity.BudgetEntity
import dev.mayurjain.pocketledger.core.database.entity.CategoryEntity
import dev.mayurjain.pocketledger.core.database.entity.EntryEntity

@Database(
    entities = [CategoryEntity::class, EntryEntity::class, BudgetEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class PocketLedgerDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun entryDao(): EntryDao
    abstract fun budgetDao(): BudgetDao

    /** Inserts [DefaultCategories] the first time the app opens. Safe to call repeatedly. */
    suspend fun ensureDefaultCategories() = withTransaction {
        if (categoryDao().count() == 0) categoryDao().insertAll(DefaultCategories.all)
    }

    companion object {
        const val NAME = "pocket-ledger.db"
    }
}
