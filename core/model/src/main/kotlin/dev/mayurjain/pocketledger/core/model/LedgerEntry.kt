package dev.mayurjain.pocketledger.core.model

import java.time.Instant
import java.time.LocalDate

/**
 * One transaction in the ledger.
 *
 * Amounts are kept in minor units (paise, cents) as [Long] so sums never
 * suffer floating-point rounding.
 */
data class LedgerEntry(
    val id: Long = 0,
    val type: EntryType,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String,
    val date: LocalDate,
    val createdAt: Instant,
) {
    init {
        require(amountMinor > 0) { "amountMinor must be positive, was $amountMinor" }
    }

    /** Positive for income, negative for expenses. */
    val signedAmountMinor: Long get() = if (type == EntryType.INCOME) amountMinor else -amountMinor
}

/** An entry joined with its category, which is what every list and chart needs. */
data class EntryWithCategory(
    val entry: LedgerEntry,
    val category: Category,
)
