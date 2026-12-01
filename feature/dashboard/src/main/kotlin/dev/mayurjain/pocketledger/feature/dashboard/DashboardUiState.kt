package dev.mayurjain.pocketledger.feature.dashboard

import dev.mayurjain.pocketledger.core.domain.summary.LedgerMath
import dev.mayurjain.pocketledger.core.domain.summary.MonthSummary
import dev.mayurjain.pocketledger.core.domain.summary.MonthTotals
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import java.time.YearMonth

sealed interface DashboardUiState {
    data object Loading : DashboardUiState

    /** Nothing recorded at all: show onboarding instead of empty charts. */
    data object Empty : DashboardUiState

    data class Ready(
        val month: YearMonth,
        val canGoForward: Boolean,
        val currency: AppCurrency,
        val summary: MonthSummary,
        val trend: List<MonthTotals>,
        val recent: List<EntryWithCategory>,
    ) : DashboardUiState

    companion object {
        const val TREND_MONTHS = 6
        const val RECENT_COUNT = 5

        /** Pure mapping, shared by the ViewModel, previews and screenshot tests. */
        fun ready(
            month: YearMonth,
            currentMonth: YearMonth,
            currency: AppCurrency,
            entries: List<EntryWithCategory>,
        ) = Ready(
            month = month,
            canGoForward = month < currentMonth,
            currency = currency,
            summary = LedgerMath.summarize(entries, month),
            trend = LedgerMath.monthlyTrend(entries, month, TREND_MONTHS),
            recent = entries.filter { YearMonth.from(it.entry.date) == month }.take(RECENT_COUNT),
        )
    }
}
