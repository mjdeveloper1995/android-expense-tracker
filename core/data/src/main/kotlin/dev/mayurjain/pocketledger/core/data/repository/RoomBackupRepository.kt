package dev.mayurjain.pocketledger.core.data.repository

import androidx.room.withTransaction
import dev.mayurjain.pocketledger.core.database.PocketLedgerDatabase
import dev.mayurjain.pocketledger.core.database.entity.BudgetEntity
import dev.mayurjain.pocketledger.core.database.entity.asEntity
import dev.mayurjain.pocketledger.core.database.entity.asModel
import dev.mayurjain.pocketledger.core.domain.backup.BackupCipher
import dev.mayurjain.pocketledger.core.domain.backup.BackupCodec
import dev.mayurjain.pocketledger.core.domain.backup.BackupRepository
import dev.mayurjain.pocketledger.core.domain.backup.BackupRestoreResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomBackupRepository internal constructor(
    private val db: PocketLedgerDatabase,
    private val clock: Clock,
    private val codec: BackupCodec,
    private val iterations: Int,
) : BackupRepository {

    @Inject
    constructor(
        db: PocketLedgerDatabase,
        clock: Clock,
        codec: BackupCodec,
    ) : this(db, clock, codec, BackupCipher.DEFAULT_ITERATIONS)

    override suspend fun exportEncryptedBackup(passphrase: CharArray): ByteArray {
        val (entries, budgets) = db.withTransaction {
            db.ensureDefaultCategories()
            val entryRows = db.entryDao().observeAll().first().map { it.entry.asModel() }
            val budgetRows = db.budgetDao().observeAll().first().map { it.asModel() }
            entryRows to budgetRows
        }
        return withContext(Dispatchers.Default) {
            codec.encode(
                entries = entries,
                budgets = budgets,
                exportedAt = Instant.now(clock),
                passphrase = passphrase,
                iterations = iterations,
            )
        }
    }

    override suspend fun restoreEncryptedBackup(
        bytes: ByteArray,
        passphrase: CharArray,
    ): BackupRestoreResult {
        db.ensureDefaultCategories()
        val categoriesById = db.categoryDao().observeAll().first()
            .map { it.asModel() }
            .associateBy { it.id }

        val data = withContext(Dispatchers.Default) {
            codec.decode(bytes, passphrase, categoriesById)
        }
        val decoded = when (data) {
            is BackupCodec.DecodeResult.Success -> data.data
            is BackupCodec.DecodeResult.Failure -> return BackupRestoreResult.Failure(data.reason)
        }

        db.withTransaction {
            db.budgetDao().deleteAll()
            db.entryDao().deleteAll()
            if (decoded.entries.isNotEmpty()) {
                db.entryDao().insertAll(decoded.entries.map { it.asEntity() })
            }
            if (decoded.budgets.isNotEmpty()) {
                db.budgetDao().upsertAll(decoded.budgets.map { BudgetEntity(it.categoryId, it.monthlyLimitMinor) })
            }
        }
        return BackupRestoreResult.Success(
            entryCount = decoded.entries.size,
            budgetCount = decoded.budgets.size,
        )
    }
}
