package dev.mayurjain.pocketledger.core.database

import dev.mayurjain.pocketledger.core.database.entity.CategoryEntity
import dev.mayurjain.pocketledger.core.model.EntryType

/** Categories every new install starts with. Ids are fixed so demo data can refer to them. */
object DefaultCategories {
    const val FOOD = 1L
    const val GROCERIES = 2L
    const val TRANSPORT = 3L
    const val SHOPPING = 4L
    const val BILLS = 5L
    const val RENT = 6L
    const val ENTERTAINMENT = 7L
    const val HEALTH = 8L
    const val TRAVEL = 9L
    const val EDUCATION = 10L
    const val OTHER_EXPENSE = 11L
    const val SALARY = 20L
    const val FREELANCE = 21L
    const val INVESTMENTS = 22L
    const val GIFTS = 23L
    const val OTHER_INCOME = 24L

    val all: List<CategoryEntity> = listOf(
        expense(FOOD, "Food & dining", "food", 0xFFF97316, 0),
        expense(GROCERIES, "Groceries", "groceries", 0xFF84CC16, 1),
        expense(TRANSPORT, "Transport", "transport", 0xFF0EA5E9, 2),
        expense(SHOPPING, "Shopping", "shopping", 0xFFEC4899, 3),
        expense(BILLS, "Bills & utilities", "bills", 0xFFEAB308, 4),
        expense(RENT, "Rent", "home", 0xFF6366F1, 5),
        expense(ENTERTAINMENT, "Entertainment", "entertainment", 0xFFA855F7, 6),
        expense(HEALTH, "Health", "health", 0xFFEF4444, 7),
        expense(TRAVEL, "Travel", "travel", 0xFF14B8A6, 8),
        expense(EDUCATION, "Education", "education", 0xFF8B5CF6, 9),
        expense(OTHER_EXPENSE, "Other", "other", 0xFF64748B, 10),
        income(SALARY, "Salary", "salary", 0xFF22C55E, 0),
        income(FREELANCE, "Freelance", "freelance", 0xFF10B981, 1),
        income(INVESTMENTS, "Investments", "investments", 0xFF06B6D4, 2),
        income(GIFTS, "Gifts", "gift", 0xFFF43F5E, 3),
        income(OTHER_INCOME, "Other income", "other", 0xFF64748B, 4),
    )

    private fun expense(id: Long, name: String, icon: String, color: Long, order: Int) =
        CategoryEntity(id, name, EntryType.EXPENSE.name, icon, color, order)

    private fun income(id: Long, name: String, icon: String, color: Long, order: Int) =
        CategoryEntity(id, name, EntryType.INCOME.name, icon, color, order)
}
