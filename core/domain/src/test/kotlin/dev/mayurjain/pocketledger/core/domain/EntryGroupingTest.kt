package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.summary.EntryFilter
import dev.mayurjain.pocketledger.core.domain.summary.EntryGrouping
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class EntryGroupingTest {

    private val d1 = LocalDate.of(2026, 12, 1)
    private val d2 = LocalDate.of(2026, 12, 2)
    private val entries = listOf(
        entry(salary, 50_000_00, d1, note = "December pay"),
        entry(food, 450_00, d1, note = "Pizza night"),
        entry(food, 120_00, d2, note = "Coffee"),
    )

    @Test fun `groups by day newest first with net totals`() {
        val sections = EntryGrouping.sections(entries)
        assertEquals(listOf(d2, d1), sections.map { it.date })
        assertEquals(-120_00, sections[0].netMinor)
        assertEquals(49_550_00, sections[1].netMinor)
    }

    @Test fun `filters by type and searches note and category`() {
        assertEquals(1, EntryGrouping.sections(entries, filter = EntryFilter.INCOME).single().items.size)
        assertEquals(2, EntryGrouping.sections(entries, query = "food").sumOf { it.items.size })
        assertEquals("Coffee", EntryGrouping.sections(entries, query = "COF").single().items.single().entry.note)
        assertEquals(0, EntryGrouping.sections(entries, query = "pizza", filter = EntryFilter.INCOME).size)
    }
}
