package dev.mayurjain.pocketledger.core.domain.backup

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and authenticates backup bytes with PBKDF2-HMAC-SHA256 + AES-256-GCM.
 *
 * Envelope layout:
 * `[4B magic "PLBK" | 1B version=1 | 4B iterations | 16B salt | 12B iv | ciphertext+16B tag]`
 * The 37-byte header is bound as GCM AAD so header tampering fails authentication.
 */
object BackupCipher {

    internal val MAGIC = byteArrayOf('P'.code.toByte(), 'L'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    internal const val FORMAT_VERSION: Byte = 1
    internal const val DEFAULT_ITERATIONS = 210_000
    internal const val MIN_ITERATIONS = 10_000
    internal const val MAX_ITERATIONS = 2_000_000

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BYTES = 16
    private const val KEY_BITS = 256
    internal const val HEADER_SIZE = 4 + 1 + 4 + SALT_BYTES + IV_BYTES

    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"

    private val random = SecureRandom()

    sealed interface DecryptResult {
        data class Success(val plaintext: ByteArray) : DecryptResult
        data class Failure(val reason: BackupFailureReason) : DecryptResult
    }

    fun encrypt(
        plaintext: ByteArray,
        passphrase: CharArray,
        iterations: Int = DEFAULT_ITERATIONS,
    ): ByteArray {
        require(passphrase.isNotEmpty()) { "Passphrase must not be empty" }
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Iterations must be in $MIN_ITERATIONS..$MAX_ITERATIONS, was $iterations"
        }

        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val header = ByteBuffer.allocate(HEADER_SIZE)
            .put(MAGIC)
            .put(FORMAT_VERSION)
            .putInt(iterations)
            .put(salt)
            .put(iv)
            .array()

        val keyBytes = deriveKey(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BYTES * 8, iv))
            cipher.updateAAD(header)
            val ciphertext = cipher.doFinal(plaintext)
            header + ciphertext
        } finally {
            keyBytes.fill(0)
        }
    }

    fun decrypt(envelope: ByteArray, passphrase: CharArray): DecryptResult {
        if (passphrase.isEmpty()) return DecryptResult.Failure(BackupFailureReason.EMPTY_PASSPHRASE)
        if (envelope.size < HEADER_SIZE + TAG_BYTES) {
            return DecryptResult.Failure(BackupFailureReason.INVALID_FORMAT)
        }

        val buffer = ByteBuffer.wrap(envelope, 0, HEADER_SIZE)
        val magic = ByteArray(MAGIC.size).also(buffer::get)
        if (!magic.contentEquals(MAGIC)) return DecryptResult.Failure(BackupFailureReason.INVALID_FORMAT)

        val version = buffer.get()
        if (version != FORMAT_VERSION) return DecryptResult.Failure(BackupFailureReason.INVALID_FORMAT)

        val iterations = buffer.int
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) {
            return DecryptResult.Failure(BackupFailureReason.INVALID_FORMAT)
        }

        val salt = ByteArray(SALT_BYTES).also(buffer::get)
        val iv = ByteArray(IV_BYTES).also(buffer::get)
        val header = envelope.copyOfRange(0, HEADER_SIZE)

        val keyBytes = deriveKey(passphrase, salt, iterations)
        return try {
            val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BYTES * 8, iv))
            cipher.updateAAD(header)
            val plaintext = cipher.doFinal(envelope, HEADER_SIZE, envelope.size - HEADER_SIZE)
            DecryptResult.Success(plaintext)
        } catch (_: AEADBadTagException) {
            DecryptResult.Failure(BackupFailureReason.AUTHENTICATION_FAILED)
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(passphrase, salt, iterations, KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
