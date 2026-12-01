package dev.mayurjain.pocketledger.feature.transactions

import androidx.lifecycle.SavedStateHandle
import dev.mayurjain.pocketledger.core.database.DefaultCategories
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import dev.mayurjain.pocketledger.core.testing.FakeLedgerRepository
import dev.mayurjain.pocketledger.core.testing.FakePreferencesRepository
import dev.mayurjain.pocketledger.core.testing.MainDispatcherRule
import dev.mayurjain.pocketledger.core.testing.TestClock
import dev.mayurjain.pocketledger.core.testing.TestToday
import dev.mayurjain.pocketledger.feature.transactions.editor.AmountError
import dev.mayurjain.pocketledger.feature.transactions.editor.EntryEditorViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class EntryEditorViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val ledger = FakeLedgerRepository()
    private fun viewModel(id: Long? = null) = EntryEditorViewModel(
        SavedStateHandle(if (id == null) emptyMap() else mapOf(EntryEditorRoute.ARG_ENTRY_ID to id)),
        ledger,
        FakePreferencesRepository(),
        TestClock,
    )

    @Test fun newEntryStartsTodayAsExpense() = runTest {
        val state = viewModel().uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isEditing)
        assertEquals(EntryType.EXPENSE, state.type)
        assertEquals(TestToday, state.date)
        assertTrue(state.categories.all { it.type == EntryType.EXPENSE })
    }

    @Test fun saveValidatesAmountAndCategory() = runTest {
        val vm = viewModel()
        vm.save()
        assertEquals(AmountError.EMPTY, vm.uiState.value.amountError)
        assertTrue(vm.uiState.value.showCategoryError)

        vm.onAmountChange("12.345")
        assertEquals(AmountError.TOO_MANY_DECIMALS, vm.uiState.value.amountError)
        vm.onAmountChange("1,250.5")
        assertNull(vm.uiState.value.amountError)
        vm.onCategorySelect(DefaultCategories.FOOD)
        vm.onNoteChange("  Dinner  ")
        vm.save()

        assertTrue(vm.uiState.value.isFinished)
        val saved = ledger.entries.value.single()
        assertEquals(1_250_50L, saved.amountMinor)
        assertEquals("Dinner", saved.note)
        assertEquals(TestToday, saved.date)
    }

    @Test fun switchingTypeDropsCategoryOfOtherType() = runTest {
        val vm = viewModel()
        vm.onCategorySelect(DefaultCategories.FOOD)
        vm.onTypeChange(EntryType.INCOME)
        assertNull(vm.uiState.value.categoryId)
        assertTrue(vm.uiState.value.categories.all { it.type == EntryType.INCOME })
    }

    @Test fun futureDatesAreClamped() = runTest {
        val vm = viewModel()
        vm.onDateChange(TestToday.plusDays(3))
        assertEquals(TestToday, vm.uiState.value.date)
    }

    @Test fun editingLoadsUpdatesAndDeletes() = runTest {
        val created = Instant.parse("2026-12-01T08:00:00Z")
        ledger.entries.value = listOf(
            LedgerEntry(7, EntryType.INCOME, 50_000_00, DefaultCategories.SALARY, "Pay", TestToday.minusDays(14), created),
        )
        val vm = viewModel(id = 7)
        with(vm.uiState.value) {
            assertTrue(isEditing)
            assertEquals("50000", amountText)
            assertEquals(EntryType.INCOME, type)
        }
        vm.onAmountChange("52000")
        vm.save()
        assertEquals(52_000_00L, ledger.entries.value.single().amountMinor)
        assertEquals(created, ledger.entries.value.single().createdAt)

        val again = viewModel(id = 7)
        again.delete()
        assertTrue(ledger.entries.value.isEmpty())
        assertTrue(again.uiState.value.isFinished)
    }
}
