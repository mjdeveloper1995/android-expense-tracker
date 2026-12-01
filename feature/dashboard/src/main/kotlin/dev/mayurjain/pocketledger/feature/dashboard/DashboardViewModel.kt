package dev.mayurjain.pocketledger.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.pocketledger.core.domain.repository.DemoDataSource
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val ledger: LedgerRepository,
    preferences: PreferencesRepository,
    private val demoData: DemoDataSource,
    private val clock: Clock,
) : ViewModel() {

    private val currentMonth get() = YearMonth.now(clock)
    private val selectedMonth = MutableStateFlow(currentMonth)

    /** Only the rows the screen needs: the selected month and the five before it. */
    private val windowEntries = selectedMonth.flatMapLatest { month ->
        val from = month.minusMonths(DashboardUiState.TREND_MONTHS - 1L).atDay(1)
        ledger.observeEntriesBetween(from, month.atEndOfMonth())
    }

    private val hasAnyEntries = ledger.observeEntries().map { it.isNotEmpty() }.distinctUntilChanged()

    val uiState: StateFlow<DashboardUiState> = combine(
        selectedMonth,
        windowEntries,
        hasAnyEntries,
        preferences.preferences,
    ) { month, entries, hasAny, prefs ->
        if (!hasAny) {
            DashboardUiState.Empty
        } else {
            DashboardUiState.ready(month, currentMonth, prefs.currency, entries)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState.Loading)

    fun previousMonth() = selectedMonth.update { it.minusMonths(1) }

    fun nextMonth() = selectedMonth.update { if (it < currentMonth) it.plusMonths(1) else it }

    fun loadDemoData() {
        viewModelScope.launch {
            demoData.load(LocalDate.now(clock))
            selectedMonth.value = currentMonth
        }
    }
}
