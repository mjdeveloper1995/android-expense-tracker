package dev.mayurjain.pocketledger.feature.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.mayurjain.pocketledger.core.domain.money.AmountParser
import dev.mayurjain.pocketledger.core.domain.repository.BudgetRepository
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import dev.mayurjain.pocketledger.core.domain.summary.BudgetMath
import dev.mayurjain.pocketledger.core.domain.summary.BudgetOverview
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

sealed interface BudgetsUiState {
    data object Loading : BudgetsUiState

    data class Ready(
        val overview: BudgetOverview,
        val currency: AppCurrency,
        val daysLeft: Int,
    ) : BudgetsUiState

    companion object {
        fun ready(
            today: LocalDate,
            currency: AppCurrency,
            budgets: List<Budget>,
            categories: List<Category>,
            entries: List<EntryWithCategory>,
        ): Ready {
            val month = YearMonth.from(today)
            return Ready(
                overview = BudgetMath.overview(month, budgets, categories, entries),
                currency = currency,
                daysLeft = month.lengthOfMonth() - today.dayOfMonth,
            )
        }
    }
}

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    ledger: LedgerRepository,
    private val budgets: BudgetRepository,
    preferences: PreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val month get() = YearMonth.now(clock)

    val uiState: StateFlow<BudgetsUiState> = combine(
        budgets.observeBudgets(),
        ledger.observeCategories(),
        ledger.observeEntriesBetween(month.atDay(1), month.atEndOfMonth()),
        preferences.preferences,
    ) { budgetList, categories, entries, prefs ->
        BudgetsUiState.ready(LocalDate.now(clock), prefs.currency, budgetList, categories, entries)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState.Loading)

    /** Returns false (and saves nothing) when [amountText] is not a valid positive amount. */
    fun setBudget(categoryId: Long, amountText: String): Boolean {
        val parsed = AmountParser.parse(amountText) as? AmountParser.Result.Valid ?: return false
        viewModelScope.launch { budgets.setBudget(categoryId, parsed.amountMinor) }
        return true
    }

    fun removeBudget(categoryId: Long) {
        viewModelScope.launch { budgets.removeBudget(categoryId) }
    }
}
