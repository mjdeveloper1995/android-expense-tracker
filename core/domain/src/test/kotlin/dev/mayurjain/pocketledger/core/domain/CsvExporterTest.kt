package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.export.CsvExporter
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CsvExporterTest {

    @Test fun `exports oldest first with header`() {
        val csv = CsvExporter.export(
            listOf(
                entry(food, 450_50, LocalDate.of(2026, 12, 2), note = "Lunch, with \"team\""),
                entry(salary, 50_000_00, LocalDate.of(2026, 12, 1)),
            ),
            currencyCode = "INR",
        )
        assertEquals(
            "Date,Type,Category,Amount,Currency,Note\r\n" +
                "2026-12-01,Income,Salary,50000.00,INR,\r\n" +
                "2026-12-02,Expense,Food,450.50,INR,\"Lunch, with \"\"team\"\"\"\r\n",
            csv,
        )
    }

    @Test fun `neutralises formula injection`() {
        assertEquals("'=HYPERLINK(\"x\")".let { "\"" + it.replace("\"", "\"\"") + "\"" }, CsvExporter.escape("=HYPERLINK(\"x\")"))
        assertEquals("'+1", CsvExporter.escape("+1"))
        assertEquals("plain", CsvExporter.escape("plain"))
    }
}
