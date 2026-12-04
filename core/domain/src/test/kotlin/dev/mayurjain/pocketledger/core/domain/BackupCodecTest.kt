package dev.mayurjain.pocketledger.core.domain

import dev.mayurjain.pocketledger.core.domain.backup.BackupCipher
import dev.mayurjain.pocketledger.core.domain.backup.BackupCodec
import dev.mayurjain.pocketledger.core.domain.backup.BackupFailureReason
import dev.mayurjain.pocketledger.core.domain.backup.DefaultBackupCodec
import dev.mayurjain.pocketledger.core.model.Budget
import dev.mayurjain.pocketledger.core.model.EntryType
import dev.mayurjain.pocketledger.core.model.LedgerEntry
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.time.Instant
import java.time.LocalDate

class BackupCodecTest {

    private val categories = listOf(food, rent, salary).associateBy { it.id }
    private val exportedAt = Instant.parse("2026-12-15T10:00:00Z")
    private val passphrase = "correct-horse-battery-staple".toCharArray()

    @Test fun `round trip restores entries and budgets`() {
        val entries = listOf(
            LedgerEntry(
                id = 5,
                type = EntryType.EXPENSE,
                amountMinor = 450_50,
                categoryId = food.id,
                note = "Team lunch",
                date = LocalDate.of(2026, 12, 2),
                createdAt = Instant.parse("2026-12-02T12:30:00Z"),
            ),
            LedgerEntry(
                id = 6,
                type = EntryType.INCOME,
                amountMinor = 85_000_00,
                categoryId = salary.id,
                note = "Monthly salary",
                date = LocalDate.of(2026, 12, 1),
                createdAt = Instant.parse("2026-12-01T09:00:00Z"),
            ),
        )
        val budgets = listOf(Budget(food.id, 6_000_00), Budget(rent.id, 18_000_00))

        val encoded = DefaultBackupCodec.encode(
            entries = entries,
            budgets = budgets,
            exportedAt = exportedAt,
            passphrase = passphrase,
            iterations = BackupCipher.MIN_ITERATIONS,
        )

        val decoded = DefaultBackupCodec.decode(encoded, passphrase, categories) as BackupCodec.DecodeResult.Success
        assertEquals(exportedAt, decoded.data.exportedAt)
        assertEquals(2, decoded.data.entries.size)
        assertEquals(budgets, decoded.data.budgets)
        // Sorted oldest first; ids reset to 0 for clean database re-insertion.
        assertEquals(LocalDate.of(2026, 12, 1), decoded.data.entries[0].date)
        assertEquals(0L, decoded.data.entries[0].id)
        assertEquals("Team lunch", decoded.data.entries[1].note)
    }

    @Test fun `same input produces distinct salt and iv`() {
        val plaintext = "hello".encodeToByteArray()
        val first = BackupCipher.encrypt(plaintext, passphrase, BackupCipher.MIN_ITERATIONS)
        val second = BackupCipher.encrypt(plaintext, passphrase, BackupCipher.MIN_ITERATIONS)

        assertFalse(first.contentEquals(second))
        assertArrayEquals(BackupCipher.MAGIC, first.copyOfRange(0, 4))
    }

    @Test fun `wrong passphrase fails authentication`() {
        val encoded = DefaultBackupCodec.encode(
            entries = listOf(entry(food, 100_00, LocalDate.of(2026, 12, 1)).entry),
            budgets = emptyList(),
            exportedAt = exportedAt,
            passphrase = passphrase,
            iterations = BackupCipher.MIN_ITERATIONS,
        )

        val result = DefaultBackupCodec.decode(encoded, "wrong-passphrase".toCharArray(), categories)
        assertEquals(BackupCodec.DecodeResult.Failure(BackupFailureReason.AUTHENTICATION_FAILED), result)
    }

    @Test fun `empty passphrase is rejected on decode`() {
        val encoded = DefaultBackupCodec.encode(
            entries = emptyList(),
            budgets = emptyList(),
            exportedAt = exportedAt,
            passphrase = passphrase,
            iterations = BackupCipher.MIN_ITERATIONS,
        )

        val result = DefaultBackupCodec.decode(encoded, CharArray(0), categories)
        assertEquals(BackupCodec.DecodeResult.Failure(BackupFailureReason.EMPTY_PASSPHRASE), result)
    }

    @Test fun `tampered ciphertext or header fails authentication`() {
        val encoded = DefaultBackupCodec.encode(
            entries = listOf(entry(food, 100_00, LocalDate.of(2026, 12, 1)).entry),
            budgets = emptyList(),
            exportedAt = exportedAt,
            passphrase = passphrase,
            iterations = BackupCipher.MIN_ITERATIONS,
        )

        val tamperedCiphertext = encoded.copyOf()
        tamperedCiphertext[tamperedCiphertext.lastIndex] = (tamperedCiphertext.last().toInt() xor 0xFF).toByte()
        assertEquals(
            BackupCodec.DecodeResult.Failure(BackupFailureReason.AUTHENTICATION_FAILED),
            DefaultBackupCodec.decode(tamperedCiphertext, passphrase, categories),
        )

        // Flip a bit in the salt (covered by GCM AAD).
        val tamperedHeader = encoded.copyOf()
        tamperedHeader[10] = (tamperedHeader[10].toInt() xor 0x01).toByte()
        assertEquals(
            BackupCodec.DecodeResult.Failure(BackupFailureReason.AUTHENTICATION_FAILED),
            DefaultBackupCodec.decode(tamperedHeader, passphrase, categories),
        )
    }

    @Test fun `invalid magic, truncated input, and out-of-bounds iterations fail format check`() {
        assertEquals(
            BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_FORMAT),
            DefaultBackupCodec.decode("not-a-backup".encodeToByteArray(), passphrase, categories),
        )

        val encoded = DefaultBackupCodec.encode(
            entries = emptyList(),
            budgets = emptyList(),
            exportedAt = exportedAt,
            passphrase = passphrase,
            iterations = BackupCipher.MIN_ITERATIONS,
        )
        assertEquals(
            BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_FORMAT),
            DefaultBackupCodec.decode(encoded.copyOf(20), passphrase, categories),
        )

        val badIterations = encoded.copyOf()
        ByteBuffer.wrap(badIterations).putInt(5, BackupCipher.MAX_ITERATIONS + 1)
        assertEquals(
            BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_FORMAT),
            DefaultBackupCodec.decode(badIterations, passphrase, categories),
        )
    }

    @Test fun `unknown category or invalid payload fails validation`() {
        val invalidJson = """{"schemaVersion":1,"exportedAtEpochMillis":0,"entries":[{"type":"EXPENSE","amountMinor":100,"categoryId":999,"note":"","epochDay":20000,"createdAtEpochMillis":0}],"budgets":[]}"""
        val encrypted = BackupCipher.encrypt(invalidJson.encodeToByteArray(), passphrase, BackupCipher.MIN_ITERATIONS)

        val result = DefaultBackupCodec.decode(encrypted, passphrase, categories)
        assertEquals(BackupCodec.DecodeResult.Failure(BackupFailureReason.INVALID_DATA), result)

        val negativeAmountJson = """{"schemaVersion":1,"exportedAtEpochMillis":0,"entries":[{"type":"EXPENSE","amountMinor":0,"categoryId":1,"note":"","epochDay":20000,"createdAtEpochMillis":0}],"budgets":[]}"""
        val encryptedNeg = BackupCipher.encrypt(negativeAmountJson.encodeToByteArray(), passphrase, BackupCipher.MIN_ITERATIONS)
        assertTrue(DefaultBackupCodec.decode(encryptedNeg, passphrase, categories) is BackupCodec.DecodeResult.Failure)
    }
}
