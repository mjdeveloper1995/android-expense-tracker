package dev.mayurjain.pocketledger.core.domain.repository

import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Single source of truth for transactions and categories.
 *
 * Everything is local, so every read is a [Flow] that re-emits whenever the
 * underlying table changes: the UI never has to refresh by hand.
 */
interface LedgerRepository {
    fun observeCategories(): Flow<List<Category>>

    /** All entries, newest first. */
    fun observeEntries(): Flow<List<EntryWithCategory>>

    /** Entries with `from <= date <= to`, newest first. */
    fun observeEntriesBetween(from: LocalDate, to: LocalDate): Flow<List<EntryWithCategory>>

    suspend fun getEntry(id: Long): LedgerEntry?

    /** Inserts when `entry.id == 0`, updates otherwise. Returns the row id. */
    suspend fun saveEntry(entry: LedgerEntry): Long

    /** Deletes and returns the removed entry so the caller can offer "Undo". */
    suspend fun deleteEntry(id: Long): LedgerEntry?

    /** Puts a deleted entry back with its original id. */
    suspend fun restoreEntry(entry: LedgerEntry)

    /** Removes every entry and budget. Categories stay. */
    suspend fun clearAll()
}
