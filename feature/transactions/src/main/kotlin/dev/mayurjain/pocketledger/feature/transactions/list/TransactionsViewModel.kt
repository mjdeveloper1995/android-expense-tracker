package dev.mayurjain.pocketledger.feature.transactions.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import dev.mayurjain.pocketledger.core.domain.summary.DaySection
import dev.mayurjain.pocketledger.core.domain.summary.EntryFilter
import dev.mayurjain.pocketledger.core.domain.summary.EntryGrouping
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class TransactionsUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val filter: EntryFilter = EntryFilter.ALL,
    val sections: List<DaySection> = emptyList(),
    val currency: AppCurrency = AppCurrency.INR,
    val today: LocalDate = LocalDate.MIN,
    /** True when the ledger has entries but the search/filter hides them all. */
    val hasHiddenResults: Boolean = false,
) {
    val isEmpty: Boolean get() = !isLoading && sections.isEmpty()
    val count: Int get() = sections.sumOf { it.items.size }
}

sealed interface TransactionsEvent {
    data class Deleted(val entry: LedgerEntry) : TransactionsEvent
}

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val ledger: LedgerRepository,
    preferences: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(EntryFilter.ALL)
    private val events = Channel<TransactionsEvent>(Channel.BUFFERED)

    /** One-off events (snackbars). Consumed exactly once. */
    val eventFlow: Flow<TransactionsEvent> = events.receiveAsFlow()

    val uiState: StateFlow<TransactionsUiState> = combine(
        ledger.observeEntries(),
        query,
        filter,
        preferences.preferences,
    ) { entries, q, f, prefs ->
        val sections = EntryGrouping.sections(entries, q, f)
        TransactionsUiState(
            isLoading = false,
            query = q,
            filter = f,
            sections = sections,
            currency = prefs.currency,
            today = LocalDate.now(clock),
            hasHiddenResults = sections.isEmpty() && entries.isNotEmpty(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(value: EntryFilter) {
        filter.value = value
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            ledger.deleteEntry(id)?.let { events.send(TransactionsEvent.Deleted(it)) }
        }
    }

    fun undoDelete(entry: LedgerEntry) {
        viewModelScope.launch { ledger.restoreEntry(entry) }
    }
}
