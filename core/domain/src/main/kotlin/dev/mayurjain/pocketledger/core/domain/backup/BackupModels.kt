package dev.mayurjain.pocketledger.core.domain.backup

import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import kotlinx.serialization.Serializable
import java.time.Instant

enum class BackupFailureReason {
    EMPTY_PASSPHRASE,
    INVALID_FORMAT,
    AUTHENTICATION_FAILED,
    INVALID_DATA,
}

sealed interface BackupRestoreResult {
    data class Success(
        val entryCount: Int,
        val budgetCount: Int,
    ) : BackupRestoreResult

    data class Failure(val reason: BackupFailureReason) : BackupRestoreResult
}

data class BackupData(
    val entries: List<LedgerEntry>,
    val budgets: List<Budget>,
    val exportedAt: Instant,
)

@Serializable
internal data class BackupSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMillis: Long,
    val entries: List<BackupEntry>,
    val budgets: List<BackupBudget>,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Serializable
internal data class BackupEntry(
    val type: String,
    val amountMinor: Long,
    val categoryId: Long,
    val note: String,
    val epochDay: Long,
    val createdAtEpochMillis: Long,
)

@Serializable
internal data class BackupBudget(
    val categoryId: Long,
    val monthlyLimitMinor: Long,
)
