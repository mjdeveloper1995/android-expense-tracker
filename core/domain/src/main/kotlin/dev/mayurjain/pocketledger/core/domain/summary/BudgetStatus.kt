package dev.mayurjain.pocketledger.core.domain.summary

import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import java.time.YearMonth

enum class BudgetHealth { ON_TRACK, WARNING, OVER }

data class BudgetStatus(
    val category: Category,
    val limitMinor: Long,
    val spentMinor: Long,
) {
    val remainingMinor: Long get() = limitMinor - spentMinor

    /** Spent / limit. Can go above 1f. */
    val progress: Float get() = if (limitMinor == 0L) 0f else spentMinor.toFloat() / limitMinor

    val health: BudgetHealth
        get() = when {
            spentMinor > limitMinor -> BudgetHealth.OVER
            progress >= WARNING_THRESHOLD -> BudgetHealth.WARNING
            else -> BudgetHealth.ON_TRACK
        }

    companion object {
        const val WARNING_THRESHOLD = 0.8f
    }
}

data class BudgetOverview(
    val month: YearMonth,
    val statuses: List<BudgetStatus>,
    /** Expense categories that have no budget yet. */
    val unbudgeted: List<Category>,
) {
    val totalLimitMinor: Long get() = statuses.sumOf { it.limitMinor }
    val totalSpentMinor: Long get() = statuses.sumOf { it.spentMinor }
}

object BudgetMath {

    fun overview(
        month: YearMonth,
        budgets: List<Budget>,
        categories: List<Category>,
        entries: List<EntryWithCategory>,
    ): BudgetOverview {
        val expenseCategories = categories.filter { it.type == EntryType.EXPENSE }
        val spentByCategory = entries
            .filter { it.entry.type == EntryType.EXPENSE && YearMonth.from(it.entry.date) == month }
            .groupBy { it.entry.categoryId }
            .mapValues { (_, items) -> items.sumOf { it.entry.amountMinor } }
        val limits = budgets.associateBy { it.categoryId }

        val statuses = expenseCategories
            .mapNotNull { category ->
                limits[category.id]?.let {
                    BudgetStatus(category, it.monthlyLimitMinor, spentByCategory[category.id] ?: 0L)
                }
            }
            // Most urgent first: over budget, then closest to the limit.
            .sortedWith(compareByDescending<BudgetStatus> { it.progress }.thenBy { it.category.name })

        return BudgetOverview(
            month = month,
            statuses = statuses,
            unbudgeted = expenseCategories.filter { it.id !in limits },
        )
    }
}
