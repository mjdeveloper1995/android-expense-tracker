package dev.mayurjain.pocketledger.core.domain.repository

import dev.mayurjain.pocketledger.core.model.Budget
import kotlinx.coroutines.flow.Flow

interface BudgetRepository {
    fun observeBudgets(): Flow<List<Budget>>
    suspend fun setBudget(categoryId: Long, monthlyLimitMinor: Long)
    suspend fun removeBudget(categoryId: Long)
}
