package dev.mayurjain.pocketledger.core.domain.backup

/** Exports and restores passphrase-encrypted backups of the local ledger. */
interface BackupRepository {
    suspend fun exportEncryptedBackup(passphrase: CharArray): ByteArray

    /**
     * Decrypts, validates, and atomically replaces entries and budgets with the backup contents.
     * On any failure, existing local data remains untouched.
     */
    suspend fun restoreEncryptedBackup(bytes: ByteArray, passphrase: CharArray): BackupRestoreResult
}
