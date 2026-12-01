package dev.mayurjain.pocketledger.feature.transactions

import app.cash.turbine.test
import dev.mayurjain.pocketledger.core.domain.summary.EntryFilter
import dev.mayurjain.pocketledger.core.testing.FakeBudgetRepository
import dev.mayurjain.pocketledger.core.testing.FakeDemoDataSource
import dev.mayurjain.pocketledger.core.testing.FakeLedgerRepository
import dev.mayurjain.pocketledger.core.testing.FakePreferencesRepository
import dev.mayurjain.pocketledger.core.testing.MainDispatcherRule
import dev.mayurjain.pocketledger.core.testing.TestClock
import dev.mayurjain.pocketledger.core.testing.TestToday
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.feature.transactions.list.TransactionsEvent
import dev.mayurjain.pocketledger.feature.transactions.list.TransactionsViewModel
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TransactionsViewModelTest {

    @get:Rule val mainRule = MainDispatcherRule()

    private val ledger = FakeLedgerRepository()

    @Test fun searchFilterAndDeleteWithUndo() = runTest {
        FakeDemoDataSource(ledger, FakeBudgetRepository()).load(TestToday)
        val total = ledger.entries.value.size
        val vm = TransactionsViewModel(ledger, FakePreferencesRepository(), TestClock)

        vm.uiState.test {
            assertEquals(total, expectMostRecentItem().count)

            vm.onFilterChange(EntryFilter.INCOME)
            assertTrue(expectMostRecentItem().sections.flatMap { it.items }.all { it.entry.type == EntryType.INCOME })

            vm.onFilterChange(EntryFilter.ALL)
            vm.onQueryChange("groceries")
            val groceries = expectMostRecentItem()
            assertTrue(groceries.count > 0)
            assertTrue(groceries.sections.flatMap { it.items }.all { it.category.name == "Groceries" })

            vm.onQueryChange("no such thing")
            assertTrue(expectMostRecentItem().hasHiddenResults)
            vm.onQueryChange("")

            val firstId = expectMostRecentItem().sections.first().items.first().entry.id
            vm.eventFlow.test {
                vm.delete(firstId)
                val deleted = awaitItem() as TransactionsEvent.Deleted
                assertEquals(firstId, deleted.entry.id)
                vm.undoDelete(deleted.entry)
            }
            assertEquals(total, expectMostRecentItem().count)
        }
    }
}
