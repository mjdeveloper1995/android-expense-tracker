package dev.mayurjain.pocketledger.core.domain.export

import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import java.math.BigDecimal

/** RFC 4180 CSV that opens cleanly in Excel, Numbers and Google Sheets. */
object CsvExporter {

    val HEADER = listOf("Date", "Type", "Category", "Amount", "Currency", "Note")

    fun export(entries: List<EntryWithCategory>, currencyCode: String): String = buildString {
        appendRow(HEADER)
        entries.sortedWith(compareBy({ it.entry.date }, { it.entry.createdAt })).forEach { (entry, category) ->
            appendRow(
                listOf(
                    entry.date.toString(),
                    if (entry.type == EntryType.INCOME) "Income" else "Expense",
                    category.name,
                    BigDecimal.valueOf(entry.amountMinor, 2).toPlainString(),
                    currencyCode,
                    entry.note,
                ),
            )
        }
    }

    private fun StringBuilder.appendRow(cells: List<String>) {
        append(cells.joinToString(",") { escape(it) })
        append("\r\n")
    }

    internal fun escape(cell: String): String {
        // Neutralise spreadsheet formula injection (=, +, -, @ at the start of a cell).
        val safe = if (cell.isNotEmpty() && cell[0] in "=+-@\t\r") "'$cell" else cell
        val needsQuotes = safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }
}
