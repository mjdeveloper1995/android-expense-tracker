package dev.mayurjain.pocketledger.core.database.entity

import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import java.time.Instant
import java.time.LocalDate

fun CategoryEntity.asModel() = Category(
    id = id,
    name = name,
    type = EntryType.valueOf(type),
    iconKey = iconKey,
    colorArgb = colorArgb,
)

fun EntryEntity.asModel() = LedgerEntry(
    id = id,
    type = EntryType.valueOf(type),
    amountMinor = amountMinor,
    categoryId = categoryId,
    note = note,
    date = LocalDate.ofEpochDay(epochDay),
    createdAt = Instant.ofEpochMilli(createdAtMillis),
)

fun LedgerEntry.asEntity() = EntryEntity(
    id = id,
    type = type.name,
    amountMinor = amountMinor,
    categoryId = categoryId,
    note = note,
    epochDay = date.toEpochDay(),
    createdAtMillis = createdAt.toEpochMilli(),
)

fun EntryWithCategoryRow.asModel() = EntryWithCategory(entry.asModel(), category.asModel())

fun BudgetEntity.asModel() = Budget(categoryId, monthlyLimitMinor)
