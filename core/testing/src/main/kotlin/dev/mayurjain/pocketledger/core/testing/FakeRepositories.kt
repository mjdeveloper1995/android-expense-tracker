package dev.mayurjain.pocketledger.core.testing

import dev.mayurjain.pocketledger.core.data.demo.DemoData
import dev.mayurjain.pocketledger.core.domain.backup.BackupCipher
import dev.mayurjain.pocketledger.core.domain.backup.BackupCodec
import dev.mayurjain.pocketledger.core.domain.backup.BackupRepository
import dev.mayurjain.pocketledger.core.domain.backup.BackupRestoreResult
import dev.mayurjain.pocketledger.core.domain.backup.DefaultBackupCodec
import dev.mayurjain.pocketledger.core.domain.repository.BudgetRepository
import dev.mayurjain.pocketledger.core.domain.repository.DemoDataSource
import dev.mayurjain.pocketledger.core.domain.repository.LedgerRepository
import dev.mayurjain.pocketledger.core.domain.repository.PreferencesRepository
import dev.mayurjain.pocketledger.core.model.AppCurrency
import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryWithCategory
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import dev.mayurjain.pocketledger.core.model.ThemePreference
import dev.mayurjain.pocketledger.core.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Pins "today" for deterministic tests and screenshots. */
val TestToday: LocalDate = LocalDate.of(2026, 12, 15)
val TestClock: Clock = Clock.fixed(TestToday.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

/** In-memory [LedgerRepository] with the same semantics as the Room one. */
class FakeLedgerRepository(
    categories: List<Category> = DemoData.categories,
    entries: List<LedgerEntry> = emptyList(),
) : LedgerRepository {
    private val categories = MutableStateFlow(categories)
    val entries = MutableStateFlow(entries)

    private fun joined(): Flow<List<EntryWithCategory>> = combine(entries, categories) { list, cats ->
        val byId = cats.associateBy { it.id }
        list.map { EntryWithCategory(it, byId.getValue(it.categoryId)) }
            .sortedWith(compareByDescending<EntryWithCategory> { it.entry.date }.thenByDescending { it.entry.createdAt })
    }

    override fun observeCategories(): Flow<List<Category>> = categories
    override fun observeEntries(): Flow<List<EntryWithCategory>> = joined()
    override fun observeEntriesBetween(from: LocalDate, to: LocalDate) =
        joined().map { list -> list.filter { !it.entry.date.isBefore(from) && !it.entry.date.isAfter(to) } }

    override suspend fun getEntry(id: Long) = entries.value.firstOrNull { it.id == id }

    override suspend fun saveEntry(entry: LedgerEntry): Long {
        val id = if (entry.id == 0L) (entries.value.maxOfOrNull { it.id } ?: 0) + 1 else entry.id
        entries.update { list -> list.filterNot { it.id == id } + entry.copy(id = id) }
        return id
    }

    override suspend fun deleteEntry(id: Long): LedgerEntry? {
        val existing = getEntry(id) ?: return null
        entries.update { list -> list.filterNot { it.id == id } }
        return existing
    }

    override suspend fun restoreEntry(entry: LedgerEntry) {
        entries.update { it + entry }
    }

    override suspend fun clearAll() {
        entries.value = emptyList()
    }
}

class FakeBudgetRepository(budgets: List<Budget> = emptyList()) : BudgetRepository {
    val budgets = MutableStateFlow(budgets)
    override fun observeBudgets(): Flow<List<Budget>> = budgets
    override suspend fun setBudget(categoryId: Long, monthlyLimitMinor: Long) {
        budgets.update { list -> list.filterNot { it.categoryId == categoryId } + Budget(categoryId, monthlyLimitMinor) }
    }
    override suspend fun removeBudget(categoryId: Long) {
        budgets.update { list -> list.filterNot { it.categoryId == categoryId } }
    }
}

class FakePreferencesRepository(initial: UserPreferences = UserPreferences()) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state
    override suspend fun setCurrency(currency: AppCurrency) = state.update { it.copy(currency = currency) }
    override suspend fun setTheme(theme: ThemePreference) = state.update { it.copy(theme = theme) }
}

class FakeDemoDataSource(
    private val ledger: FakeLedgerRepository,
    private val budgets: FakeBudgetRepository,
) : DemoDataSource {
    var loadedFor: LocalDate? = null
    override suspend fun load(today: LocalDate) {
        loadedFor = today
        ledger.entries.value = DemoData.entries(today)
        budgets.budgets.value = DemoData.budgets
    }
}

class FakeBackupRepository(
    private val ledger: FakeLedgerRepository,
    private val budgets: FakeBudgetRepository,
    private val clock: Clock = TestClock,
) : BackupRepository {
    override suspend fun exportEncryptedBackup(passphrase: CharArray): ByteArray =
        DefaultBackupCodec.encode(
            entries = ledger.entries.value,
            budgets = budgets.budgets.value,
            exportedAt = Instant.now(clock),
            passphrase = passphrase,
            iterations = BackupCipher.MIN_ITERATIONS,
        )

    override suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray,
    ): BackupRestoreResult {
        val categoriesById = ledger.observeCategories().first().associateBy { it.id }
        return when (val decoded = DefaultBackupCodec.decode(bytes, passphrase, categoriesById)) {
            is BackupCodec.DecodeResult.Success -> {
                ledger.entries.value = decoded.data.entries.mapIndexed { idx, entry ->
                    entry.copy(id = idx + 1L)
                }
                budgets.budgets.value = decoded.data.budgets
                BackupRestoreResult.Success(decoded.data.entries.size, decoded.data.budgets.size)
            }
            is BackupCodec.DecodeResult.Failure -> BackupRestoreResult.Failure(decoded.reason)
        }
    }
}
