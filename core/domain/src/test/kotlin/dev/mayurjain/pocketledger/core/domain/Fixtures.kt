package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import java.time.Instant
import java.time.LocalDate

val food = Category(1, "Food", EntryType.EXPENSE, "food", 0xFFF97316)
val rent = Category(2, "Rent", EntryType.EXPENSE, "home", 0xFF6366F1)
val travel = Category(3, "Travel", EntryType.EXPENSE, "travel", 0xFF14B8A6)
val salary = Category(10, "Salary", EntryType.INCOME, "salary", 0xFF22C55E)

private var nextId = 1L

fun entry(
    category: Category,
    amountMinor: Long,
    date: LocalDate,
    note: String = "",
    createdAt: Instant = Instant.parse("2026-01-01T00:00:00Z").plusSeconds(nextId),
) = EntryWithCategory(
    LedgerEntry(
        id = nextId++,
        type = category.type,
        amountMinor = amountMinor,
        categoryId = category.id,
        note = note,
        date = date,
        createdAt = createdAt,
    ),
    category,
)
