package dev.mayurjain.pocketledger.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.pocketledger.core.domain.export.CsvExporter
import dev.mayurjain.pocketledger.core.domain.repository.DemoDataSource
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.model.UserPreferences
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

sealed interface SettingsEvent {
    /** The screen hands this to the share sheet. */
    data class ExportReady(val fileName: String, val csv: String) : SettingsEvent
    data object NothingToExport : SettingsEvent
    data object DemoLoaded : SettingsEvent
    data object Cleared : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    private val ledger: LedgerRepository,
    private val demoData: DemoDataSource,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<UserPreferences> = preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val events = Channel<SettingsEvent>(Channel.BUFFERED)
    val eventFlow: Flow<SettingsEvent> = events.receiveAsFlow()

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { preferences.setTheme(theme) }
    }

    fun setCurrency(currency: AppCurrency) {
        viewModelScope.launch { preferences.setCurrency(currency) }
    }

    fun exportCsv() {
        viewModelScope.launch {
            val entries = ledger.observeEntries().first()
            if (entries.isEmpty()) {
                events.send(SettingsEvent.NothingToExport)
                return@launch
            }
            val currency = preferences.preferences.first().currency
            events.send(
                SettingsEvent.ExportReady(
                    fileName = "pocket-ledger-${LocalDate.now(clock)}.csv",
                    csv = CsvExporter.export(entries, currency.code),
                ),
            )
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            demoData.load(LocalDate.now(clock))
            events.send(SettingsEvent.DemoLoaded)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            ledger.clearAll()
            events.send(SettingsEvent.Cleared)
        }
    }
}
