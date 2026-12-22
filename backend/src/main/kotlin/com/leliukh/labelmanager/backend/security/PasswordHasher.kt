package com.leliukh.labelmanager.backend.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.io.encoding.Base64

/**
 * Hashes passwords with salted PBKDF2.
 *
 * The result is self-describing, `pbkdf2-sha256$<iterations>$<salt>$<hash>`, so hashes made with
 * another iteration count keep verifying. The pseudorandom function is HMAC-SHA256, which every
 * supported platform has.
 *
 * @param iterations PBKDF2 iterations for new hashes
 * @param secureRandom source of salts
 */
class PasswordHasher(
    private val iterations: Int,
    private val secureRandom: SecureRandom = SecureRandom(),
) {

    /**
     * @param password plain-text password
     * @return the encoded hash to store
     */
    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also(secureRandom::nextBytes)
        val hash = derive(password, salt, iterations)
        return listOf(
                ALGORITHM_NAME,
                iterations.toString(),
                Base64.encode(salt),
                Base64.encode(hash),
            )
            .joinToString(SEPARATOR)
    }

    /**
     * @param password plain-text password to check
     * @param encoded a hash produced by [hash]
     * @return whether the password matches; false for a malformed hash
     */
    fun verify(password: String, encoded: String): Boolean {
        val parts = encoded.split(SEPARATOR)
        if (parts.size != PARTS) return false
        if (parts[0] != ALGORITHM_NAME) return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { Base64.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[3]) }.getOrNull() ?: return false
        return MessageDigest.isEqual(expected, derive(password, salt, iterations))
    }

    private fun derive(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        return SecretKeyFactory.getInstance(KEY_FACTORY).generateSecret(spec).encoded
    }

    private companion object {
        const val KEY_FACTORY = "PBKDF2WithHmacSHA256"
        const val ALGORITHM_NAME = "pbkdf2-sha256"
        const val SEPARATOR = "$"
        const val PARTS = 4
        const val SALT_BYTES = 16
        const val KEY_BITS = 256
    }
}
