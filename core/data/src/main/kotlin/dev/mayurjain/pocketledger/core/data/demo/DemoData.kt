package dev.mayurjain.pocketledger.core.data.demo

import dev.mayurjain.pocketledger.core.database.DefaultCategories
import dev.mayurjain.pocketledger.core.database.DefaultCategories as C
import dev.mayurjain.pocketledger.core.database.entity.asModel
import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * Six months of believable personal finances: salary, rent, bills, food,
 * a weekend trip, some freelance work. Seeded, so every run is identical
 * (screenshots and tests rely on that).
 */
object DemoData {

    val categories: List<Category> = DefaultCategories.all.map { it.asModel() }

    val budgets = listOf(
        Budget(C.FOOD, 6_000_00),
        Budget(C.GROCERIES, 7_000_00),
        Budget(C.SHOPPING, 5_000_00),
        Budget(C.TRANSPORT, 3_500_00),
        Budget(C.ENTERTAINMENT, 1_500_00),
        Budget(C.BILLS, 4_500_00),
    )

    private val foodNotes = listOf(
        "Lunch with team", "Pizza night", "Dinner order", "Coffee & sandwich",
        "Biryani", "Breakfast cafe", "Street food", "Ice cream",
    )
    private val transportNotes = listOf("Cab to office", "Metro recharge", "Fuel", "Auto ride", "Airport cab")
    private val shoppingNotes = listOf("Online order", "New shoes", "T-shirts", "Headphones", "Home decor")

    fun entries(today: LocalDate): List<LedgerEntry> {
        val random = Random(seed = 2026)
        val out = mutableListOf<LedgerEntry>()
        var id = 1L

        fun add(category: Long, type: EntryType, rupees: Int, date: LocalDate, note: String) {
            if (date.isAfter(today)) return
            out += LedgerEntry(
                id = id,
                type = type,
                amountMinor = rupees * 100L,
                categoryId = category,
                note = note,
                date = date,
                createdAt = date.atTime(9, 0).plusMinutes(id).toInstant(ZoneOffset.UTC),
            )
            id++
        }
        fun spend(category: Long, rupees: Int, date: LocalDate, note: String) =
            add(category, EntryType.EXPENSE, rupees, date, note)
        fun earn(category: Long, rupees: Int, date: LocalDate, note: String) =
            add(category, EntryType.INCOME, rupees, date, note)
        fun between(from: Int, to: Int) = from + random.nextInt((to - from) / 10 + 1) * 10

        for (monthsBack in 5 downTo 0) {
            val month = today.withDayOfMonth(1).minusMonths(monthsBack.toLong())
            val days = month.lengthOfMonth()
            fun day(d: Int): LocalDate = month.withDayOfMonth(d.coerceAtMost(days))

            earn(C.SALARY, if (monthsBack <= 2) 92_000 else 85_000, day(1), "Monthly salary")
            spend(C.RENT, 22_000, day(3), "House rent")
            spend(C.BILLS, between(1_600, 2_600), day(5), "Electricity bill")
            spend(C.BILLS, 999, day(6), "Broadband")
            spend(C.BILLS, 499, day(8), "Mobile recharge")
            spend(C.HEALTH, 1_500, day(7), "Gym membership")
            spend(C.ENTERTAINMENT, 649, day(12), "Streaming subscription")

            listOf(2, 9, 16, 23, 30).forEach { spend(C.GROCERIES, between(1_100, 2_200), day(it), "Weekly groceries") }
            repeat(9) {
                spend(C.FOOD, between(150, 1_100), day(1 + random.nextInt(days)), foodNotes.random(random))
            }
            repeat(7) {
                spend(C.TRANSPORT, between(90, 650), day(1 + random.nextInt(days)), transportNotes.random(random))
            }
            repeat(2) {
                spend(C.SHOPPING, between(600, 2_400), day(1 + random.nextInt(days)), shoppingNotes.random(random))
            }
            if (monthsBack % 2 == 0) spend(C.ENTERTAINMENT, between(400, 900), day(20), "Movie tickets")
            if (monthsBack % 2 == 1) earn(C.FREELANCE, between(18_000, 40_000), day(18), "Freelance app milestone")
            if (monthsBack == 3) earn(C.INVESTMENTS, 3_200, day(25), "Mutual fund dividend")
            if (monthsBack == 2) {
                spend(C.TRAVEL, 8_400, day(10), "Flights to Goa")
                spend(C.TRAVEL, 11_800, day(11), "Beach resort, 3 nights")
                spend(C.FOOD, 2_350, day(12), "Seafood dinner in Goa")
            }
            if (monthsBack == 4) spend(C.EDUCATION, 499, day(14), "Online Kotlin course")
            if (monthsBack == 1) earn(C.GIFTS, 5_000, day(22), "Birthday gift")
            if (monthsBack == 1) spend(C.HEALTH, 860, day(15), "Pharmacy")
        }
        // A few fresh entries close to "today" so the current month never looks empty.
        spend(C.FOOD, 2_650, today, "Team dinner")
        spend(C.SHOPPING, 3_299, today.minusDays(1), "Winter jacket")
        spend(C.FOOD, 420, today.minusDays(1), "Coffee & sandwich")
        earn(C.FREELANCE, 24_000, today.minusDays(2), "Compose UI audit for a client")
        return out
    }

    /** [entries] joined with [categories], newest first. Handy for previews and tests. */
    fun entriesWithCategories(today: LocalDate): List<EntryWithCategory> {
        val byId = categories.associateBy { it.id }
        return entries(today)
            .map { EntryWithCategory(it, byId.getValue(it.categoryId)) }
            .sortedWith(compareByDescending<EntryWithCategory> { it.entry.date }.thenByDescending { it.entry.createdAt })
    }
}
