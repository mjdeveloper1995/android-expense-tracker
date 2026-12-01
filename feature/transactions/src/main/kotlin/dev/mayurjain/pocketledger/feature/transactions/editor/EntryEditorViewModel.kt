package dev.mayurjain.pocketledger.feature.transactions.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.pocketledger.core.domain.money.AmountParser
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import dev.mayurjain.pocketledger.feature.transactions.EntryEditorRoute
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

enum class AmountError { EMPTY, INVALID, NOT_POSITIVE, TOO_MANY_DECIMALS, TOO_LARGE }

data class EntryEditorUiState(
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val type: EntryType = EntryType.EXPENSE,
    val amountText: String = "",
    val amountError: AmountError? = null,
    val allCategories: List<Category> = emptyList(),
    val categoryId: Long? = null,
    val showCategoryError: Boolean = false,
    val date: LocalDate = LocalDate.MIN,
    val maxDate: LocalDate = LocalDate.MAX,
    val note: String = "",
    val currency: AppCurrency = AppCurrency.INR,
    val isSaving: Boolean = false,
    /** Set once the entry is saved or deleted: the screen closes. */
    val isFinished: Boolean = false,
) {
    val categories: List<Category> get() = allCategories.filter { it.type == type }
}

@HiltViewModel
class EntryEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val ledger: LedgerRepository,
    private val preferences: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val entryId: Long? = savedStateHandle.get<Long>(EntryEditorRoute.ARG_ENTRY_ID)
    private var original: LedgerEntry? = null

    private val _uiState = MutableStateFlow(EntryEditorUiState())
    val uiState: StateFlow<EntryEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val today = LocalDate.now(clock)
            val categories = ledger.observeCategories().first()
            val currency = preferences.preferences.first().currency
            val existing = entryId?.let { ledger.getEntry(it) }
            original = existing
            _uiState.value = EntryEditorUiState(
                isLoading = false,
                isEditing = existing != null,
                type = existing?.type ?: EntryType.EXPENSE,
                amountText = existing?.let { AmountParser.toInput(it.amountMinor) }.orEmpty(),
                allCategories = categories,
                categoryId = existing?.categoryId,
                date = existing?.date ?: today,
                maxDate = maxOf(today, existing?.date ?: today),
                note = existing?.note.orEmpty(),
                currency = currency,
            )
        }
    }

    fun onTypeChange(type: EntryType) = _uiState.update {
        // A category of the other type no longer fits.
        val keep = it.allCategories.firstOrNull { c -> c.id == it.categoryId }?.type == type
        it.copy(type = type, categoryId = if (keep) it.categoryId else null)
    }

    fun onAmountChange(text: String) = _uiState.update {
        // Only digits, separators and one dot; revalidate only after a failed save.
        val filtered = text.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(16)
        it.copy(amountText = filtered, amountError = if (it.amountError != null) validate(filtered) else null)
    }

    fun onCategorySelect(id: Long) = _uiState.update { it.copy(categoryId = id, showCategoryError = false) }

    fun onDateChange(date: LocalDate) = _uiState.update { it.copy(date = minOf(date, it.maxDate)) }

    fun onNoteChange(note: String) = _uiState.update { it.copy(note = note.take(MAX_NOTE)) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isLoading) return
        val parsed = AmountParser.parse(state.amountText)
        val amountError = validate(state.amountText)
        if (amountError != null || state.categoryId == null) {
            _uiState.update { it.copy(amountError = amountError, showCategoryError = state.categoryId == null) }
            return
        }
        val amountMinor = (parsed as AmountParser.Result.Valid).amountMinor
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            ledger.saveEntry(
                LedgerEntry(
                    id = original?.id ?: 0,
                    type = state.type,
                    amountMinor = amountMinor,
                    categoryId = state.categoryId,
                    note = state.note.trim(),
                    date = state.date,
                    createdAt = original?.createdAt ?: Instant.now(clock),
                ),
            )
            _uiState.update { it.copy(isSaving = false, isFinished = true) }
        }
    }

    fun delete() {
        val id = original?.id ?: return
        viewModelScope.launch {
            ledger.deleteEntry(id)
            _uiState.update { it.copy(isFinished = true) }
        }
    }

    private fun validate(text: String): AmountError? = when (AmountParser.parse(text)) {
        is AmountParser.Result.Valid -> null
        AmountParser.Result.Empty -> AmountError.EMPTY
        AmountParser.Result.NotANumber -> AmountError.INVALID
        AmountParser.Result.NotPositive -> AmountError.NOT_POSITIVE
        AmountParser.Result.TooManyDecimals -> AmountError.TOO_MANY_DECIMALS
        AmountParser.Result.TooLarge -> AmountError.TOO_LARGE
    }

    private companion object {
        const val MAX_NOTE = 80
    }
}
