package dev.mayurjain.pocketledger.core.data.repository

import dev.mayurjain.pocketledger.core.database.dao.BudgetDao
import dev.mayurjain.pocketledger.core.database.entity.BudgetEntity
import dev.mayurjain.pocketledger.core.database.entity.asModel
import dev.mayurjain.pocketledger.core.domain.repository.BudgetRepository
import dev.mayurjain.pocketledger.core.model.Budget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomBudgetRepository @Inject constructor(
    private val dao: BudgetDao,
) : BudgetRepository {

    override fun observeBudgets(): Flow<List<Budget>> = dao.observeAll().map { rows -> rows.map { it.asModel() } }

    override suspend fun setBudget(categoryId: Long, monthlyLimitMinor: Long) {
        require(monthlyLimitMinor > 0) { "A budget must be positive" }
        dao.upsert(BudgetEntity(categoryId, monthlyLimitMinor))
    }

    override suspend fun removeBudget(categoryId: Long) = dao.delete(categoryId)
}
