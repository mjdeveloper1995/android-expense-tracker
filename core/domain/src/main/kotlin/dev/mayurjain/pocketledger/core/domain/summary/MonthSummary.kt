package dev.mayurjain.pocketledger.core.domain.summary

import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import java.time.YearMonth

data class CategoryShare(
    val category: Category,
    val totalMinor: Long,
    /** 0f..1f share of the month's spending. */
    val share: Float,
)

data class MonthSummary(
    val month: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long,
    /** Expense categories, biggest first. */
    val spendingByCategory: List<CategoryShare>,
    val entryCount: Int,
) {
    val balanceMinor: Long get() = incomeMinor - expenseMinor

    /** Share of income kept this month, or null without income. */
    val savingsRate: Float?
        get() = if (incomeMinor <= 0) null else (balanceMinor.toFloat() / incomeMinor).coerceIn(-1f, 1f)

    companion object {
        fun empty(month: YearMonth) = MonthSummary(month, 0, 0, emptyList(), 0)
    }
}

data class MonthTotals(
    val month: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

object LedgerMath {

    /** Totals and category breakdown for the entries that fall in [month]. */
    fun summarize(entries: List<EntryWithCategory>, month: YearMonth): MonthSummary {
        val inMonth = entries.filter { YearMonth.from(it.entry.date) == month }
        val income = inMonth.filter { it.entry.type == EntryType.INCOME }.sumOf { it.entry.amountMinor }
        val expenses = inMonth.filter { it.entry.type == EntryType.EXPENSE }
        val expenseTotal = expenses.sumOf { it.entry.amountMinor }
        val byCategory = expenses
            .groupBy { it.category }
            .map { (category, items) ->
                val total = items.sumOf { it.entry.amountMinor }
                CategoryShare(category, total, if (expenseTotal == 0L) 0f else total.toFloat() / expenseTotal)
            }
            .sortedWith(compareByDescending<CategoryShare> { it.totalMinor }.thenBy { it.category.name })
        return MonthSummary(month, income, expenseTotal, byCategory, inMonth.size)
    }

    /** Income and expense per month for the [count] months ending with [endMonth], oldest first. */
    fun monthlyTrend(entries: List<EntryWithCategory>, endMonth: YearMonth, count: Int = 6): List<MonthTotals> {
        require(count > 0)
        val months = (count - 1 downTo 0).map { endMonth.minusMonths(it.toLong()) }
        val byMonth = entries.groupBy { YearMonth.from(it.entry.date) }
        return months.map { month ->
            val items = byMonth[month].orEmpty()
            MonthTotals(
                month = month,
                incomeMinor = items.filter { it.entry.type == EntryType.INCOME }.sumOf { it.entry.amountMinor },
                expenseMinor = items.filter { it.entry.type == EntryType.EXPENSE }.sumOf { it.entry.amountMinor },
            )
        }
    }
}
