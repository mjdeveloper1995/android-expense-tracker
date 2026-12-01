package dev.mayurjain.pocketledger.core.data.repository

import androidx.room.withTransaction
import dev.mayurjain.pocketledger.core.database.PocketLedgerDatabase
import dev.mayurjain.pocketledger.core.database.entity.asEntity
import dev.mayurjain.pocketledger.core.database.entity.asModel
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomLedgerRepository @Inject constructor(
    private val db: PocketLedgerDatabase,
) : LedgerRepository {

    private val categoryDao = db.categoryDao()
    private val entryDao = db.entryDao()

    override fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAll()
            .onStart { db.ensureDefaultCategories() }
            .map { rows -> rows.map { it.asModel() } }
            .distinctUntilChanged()

    override fun observeEntries(): Flow<List<EntryWithCategory>> =
        entryDao.observeAll().map { rows -> rows.map { it.asModel() } }.distinctUntilChanged()

    override fun observeEntriesBetween(from: LocalDate, to: LocalDate): Flow<List<EntryWithCategory>> =
        entryDao.observeBetween(from.toEpochDay(), to.toEpochDay())
            .map { rows -> rows.map { it.asModel() } }
            .distinctUntilChanged()

    override suspend fun getEntry(id: Long): LedgerEntry? = entryDao.get(id)?.asModel()

    override suspend fun saveEntry(entry: LedgerEntry): Long {
        val rowId = entryDao.upsert(entry.asEntity())
        // @Upsert returns -1 when it updated an existing row.
        return if (rowId == -1L) entry.id else rowId
    }

    override suspend fun deleteEntry(id: Long): LedgerEntry? = db.withTransaction {
        val existing = entryDao.get(id) ?: return@withTransaction null
        entryDao.delete(id)
        existing.asModel()
    }

    override suspend fun restoreEntry(entry: LedgerEntry) {
        entryDao.upsert(entry.asEntity())
    }

    override suspend fun clearAll() = db.withTransaction {
        db.budgetDao().deleteAll()
        entryDao.deleteAll()
    }
}
