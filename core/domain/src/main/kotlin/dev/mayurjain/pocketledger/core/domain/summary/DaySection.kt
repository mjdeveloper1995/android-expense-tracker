package dev.mayurjain.pocketledger.core.domain.summary

import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import java.time.LocalDate

data class DaySection(
    val date: LocalDate,
    val items: List<EntryWithCategory>,
) {
    /** Income minus expenses for the day. */
    val netMinor: Long get() = items.sumOf { it.entry.signedAmountMinor }
}

enum class EntryFilter { ALL, EXPENSES, INCOME }

object EntryGrouping {

    /** Filters by [query] (note or category name) and [filter], then groups by day, newest first. */
    fun sections(
        entries: List<EntryWithCategory>,
        query: String = "",
        filter: EntryFilter = EntryFilter.ALL,
    ): List<DaySection> {
        val q = query.trim()
        return entries
            .asSequence()
            .filter {
                when (filter) {
                    EntryFilter.ALL -> true
                    EntryFilter.EXPENSES -> it.entry.type == EntryType.EXPENSE
                    EntryFilter.INCOME -> it.entry.type == EntryType.INCOME
                }
            }
            .filter {
                q.isEmpty() ||
                    it.entry.note.contains(q, ignoreCase = true) ||
                    it.category.name.contains(q, ignoreCase = true)
            }
            .sortedWith(compareByDescending<EntryWithCategory> { it.entry.date }.thenByDescending { it.entry.createdAt })
            .groupBy { it.entry.date }
            .map { (date, items) -> DaySection(date, items) }
    }
}
