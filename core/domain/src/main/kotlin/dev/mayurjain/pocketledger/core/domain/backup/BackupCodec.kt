package dev.mayurjain.pocketledger.core.domain.backup

import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.Category
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate

/** Serializes, validates, and encrypts/decrypts full ledger snapshots. */
interface BackupCodec {
    sealed interface DecodeResult {
        data class Success(val data: BackupData) : DecodeResult
        data class Failure(val reason: BackupFailureReason) : DecodeResult
    }

    fun encode(
        entries: List<LedgerEntry>,
        budgets: List<Budget>,
        exportedAt: Instant,
        passphrase: CharArray,
        iterations: Int = BackupCipher.DEFAULT_ITERATIONS,
    ): ByteArray

    fun decode(
        envelope: ByteArray,
        passphrase: CharArray,
        categoriesById: Map<Long, Category>,
    ): DecodeResult
}

object DefaultBackupCodec : BackupCodec {

    private val json = Json {
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    override fun encode(
        entries: List<LedgerEntry>,
        budgets: List<Budget>,
        exportedAt: Instant,
        passphrase: CharArray,
        iterations: Int,
    ): ByteArray {
        val snapshot = BackupSnapshot(
            exportedAtEpochMillis = exportedAt.toEpochMilli(),
            entries = entries
                .sortedWith(compareBy({ it.date }, { it.createdAt }, { it.id }))
                .map { entry ->
                    BackupEntry(
                        type = entry.type.name,
                        amountMinor = entry.amountMinor,
                        categoryId = entry.categoryId,
                        note = entry.note,
                        epochDay = entry.date.toEpochDay(),
                        createdAtEpochMillis = entry.createdAt.toEpochMilli(),
                    )
                },
            budgets = budgets
                .sortedBy { it.categoryId }
                .map { budget ->
                    BackupBudget(
                        categoryId = budget.categoryId,
                        monthlyLimitMinor = budget.monthlyLimitMinor,
                    )
                },
        )
        val plaintext = json.encodeToString(snapshot).encodeToByteArray()
        return try {
            BackupCipher.encrypt(plaintext, passphrase, iterations)
        } finally {
            plaintext.fill(0)
        }
    }

    override fun decode(
        envelope: ByteArray,
        passphrase: CharArray,
        categoriesById: Map<Long, Category>,
    ): BackupCodec.DecodeResult {
        val decrypted = when (val result = BackupCipher.decrypt(envelope, passphrase)) {
            is BackupCipher.DecryptResult.Success -> result.plaintext
            is BackupCipher.DecryptResult.Failure -> return BackupCodec.DecodeResult.Failure(result.reason)
        }

        return try {
            val snapshot = json.decodeFromString<BackupSnapshot>(decrypted.decodeToString())
            validateAndMap(snapshot, categoriesById)
        } catch (_: SerializationException) {
            BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
        } catch (_: IllegalArgumentException) {
            BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
        } finally {
            decrypted.fill(0)
        }
    }

    private fun validateAndMap(
        snapshot: BackupSnapshot,
        categoriesById: Map<Long, Category>,
    ): BackupCodec.DecodeResult {
        if (snapshot.schemaVersion != BackupSnapshot.CURRENT_SCHEMA_VERSION) {
            return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
        }

        val entries = ArrayList<LedgerEntry>(snapshot.entries.size)
        for (item in snapshot.entries) {
            val type = EntryType.entries.firstOrNull { it.name == item.type }
                ?: return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            val category = categoriesById[item.categoryId]
                ?: return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            if (category.type != type || item.amountMinor <= 0) {
                return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            }
            val date = runCatching { LocalDate.ofEpochDay(item.epochDay) }.getOrNull()
                ?: return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            entries += LedgerEntry(
                id = 0,
                type = type,
                amountMinor = item.amountMinor,
                categoryId = item.categoryId,
                note = item.note,
                date = date,
                createdAt = Instant.ofEpochMilli(item.createdAtEpochMillis),
            )
        }

        val seenBudgetCategories = HashSet<Long>(snapshot.budgets.size)
        val budgets = ArrayList<Budget>(snapshot.budgets.size)
        for (item in snapshot.budgets) {
            val category = categoriesById[item.categoryId]
                ?: return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            if (category.type != EntryType.EXPENSE || item.monthlyLimitMinor <= 0) {
                return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            }
            if (!seenBudgetCategories.add(item.categoryId)) {
                return BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA)
            }
            budgets += Budget(
                categoryId = item.categoryId,
                monthlyLimitMinor = item.monthlyLimitMinor,
            )
        }

        return BackupCodec.DecodeResult.Success(
            BackupData(
                entries = entries,
                budgets = budgets,
                exportedAt = Instant.ofEpochMilli(snapshot.exportedAtEpochMillis),
            ),
        )
    }
}
