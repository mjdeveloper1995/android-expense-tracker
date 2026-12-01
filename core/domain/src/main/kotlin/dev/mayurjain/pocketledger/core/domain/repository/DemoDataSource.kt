package dev.mayurjain.pocketledger.core.domain.repository

import java.time.LocalDate

/** Fills the ledger with realistic sample data so the app can be explored in seconds. */
fun interface DemoDataSource {
    suspend fun load(today: LocalDate)
}
