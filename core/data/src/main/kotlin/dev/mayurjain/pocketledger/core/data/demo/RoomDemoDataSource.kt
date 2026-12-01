package dev.mayurjain.pocketledger.core.data.demo

import androidx.room.withTransaction
import dev.mayurjain.pocketledger.core.database.PocketLedgerDatabase
import dev.mayurjain.pocketledger.core.database.entity.BudgetEntity
import dev.mayurjain.pocketledger.core.database.entity.asEntity
import dev.mayurjain.pocketledger.core.domain.repository.DemoDataSource
import java.time.LocalDate
import javax.inject.Inject

/** Replaces everything in the database with [DemoData]. */
class RoomDemoDataSource @Inject constructor(
    private val db: PocketLedgerDatabase,
) : DemoDataSource {

    override suspend fun load(today: LocalDate) = db.withTransaction {
        db.ensureDefaultCategories()
        db.budgetDao().deleteAll()
        db.entryDao().deleteAll()
        db.entryDao().insertAll(DemoData.entries(today).map { it.asEntity() })
        db.budgetDao().upsertAll(DemoData.budgets.map { BudgetEntity(it.categoryId, it.monthlyLimitMinor) })
    }
}
