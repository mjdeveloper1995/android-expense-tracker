package dev.mayurjain.pocketledger.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.pocketledger.core.domain.backup.BackupFailureReason
import dev.mayurjain.pocketledger.core.domain.backup.BackupRepository
import dev.mayurjain.pocketledger.core.domain.backup.BackupRestoreResult
import dev.mayurjain.pocketledger.core.domain.export.CsvExporter
import dev.mayurjain.pocketledger.core.domain.repository.DemoDataSource
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.model.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    data class BackupReady(val fileName: String, val bytes: ByteArray) : SettingsEvent {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is BackupReady) return false
            return fileName == other.fileName && bytes.contentEquals(other.bytes)
        }

        override fun hashCode(): Int = 31 * fileName.hashCode() + bytes.contentHashCode()
    }
    data class BackupRestored(val entryCount: Int, val budgetCount: Int) : SettingsEvent
    data class BackupFailed(val reason: BackupFailureReason) : SettingsEvent
    /** An unexpected IO/DB error during export or restore. Restore is transactional, so data is unchanged. */
    data object BackupError : SettingsEvent
    data object DemoLoaded : SettingsEvent
    data object Cleared : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    private val ledger: LedgerRepository,
    private val demoData: DemoDataSource,
    private val backup: BackupRepository,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<UserPreferences> = preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    /**
     * Encrypted bytes waiting for the SAF "create document" result. Held here rather than in
     * Compose state so they survive rotation while the system picker is open.
     */
    private var pendingBackupBytes: ByteArray? = null

    /** Returns and clears the export waiting to be written, or null if there is none. */
    fun takePendingBackup(): ByteArray? = pendingBackupBytes.also { pendingBackupBytes = null }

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

    fun exportBackup(passphrase: CharArray) {
        if (_isBackupBusy.value) {
            passphrase.fill('\u0000')
            return
        }
        if (passphrase.isEmpty()) {
            viewModelScope.launch { events.send(SettingsEvent.BackupFailed(BackupFailureReason.EMPTY_PASSPHRASE)) }
            return
        }
        val copy = passphrase.copyOf()
        passphrase.fill('\u0000')
        _isBackupBusy.value = true
        viewModelScope.launch {
            try {
                val bytes = backup.exportEncryptedBackup(copy)
                pendingBackupBytes = bytes
                events.send(
                    SettingsEvent.BackupReady(
                        fileName = "pocket-ledger-${LocalDate.now(clock)}.plbackup",
                        bytes = bytes,
                    ),
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                events.send(SettingsEvent.BackupError)
            } finally {
                copy.fill('\u0000')
                _isBackupBusy.value = false
            }
        }
    }

    fun restoreBackup(bytes: ByteArray, passphrase: CharArray) {
        if (_isBackupBusy.value) {
            passphrase.fill('\u0000')
            return
        }
        val copy = passphrase.copyOf()
        passphrase.fill('\u0000')
        _isBackupBusy.value = true
        viewModelScope.launch {
            try {
                when (val result = backup.restoreEncryptedBackup(bytes, copy)) {
                    is BackupRestoreResult.Success -> events.send(
                        SettingsEvent.BackupRestored(result.entryCount, result.budgetCount),
                    )
                    is BackupRestoreResult.Failure -> events.send(
                        SettingsEvent.BackupFailed(result.reason),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                events.send(SettingsEvent.BackupError)
            } finally {
                copy.fill('\u0000')
                _isBackupBusy.value = false
            }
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
