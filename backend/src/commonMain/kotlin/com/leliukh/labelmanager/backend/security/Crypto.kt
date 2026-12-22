package com.leliukh.labelmanager.backend.security

/**
 * The cryptographic primitives the backend needs, so the rest of the code does not depend on the
 * library or the platform that provides them.
 *
 * Every implementation must return exactly what the standard algorithms define: stored password
 * hashes and signed tokens have to stay valid when the implementation is replaced.
 */
public interface Crypto {

    /**
     * @param password the password as UTF-8 bytes
     * @param salt the salt
     * @param iterations number of PBKDF2 iterations
     * @param keyBytes length of the derived key in bytes
     * @return the PBKDF2 key derived with HMAC-SHA256
     */
    public fun pbkdf2HmacSha256(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        keyBytes: Int,
    ): ByteArray

    /**
     * @param key the secret key
     * @param data the data to sign
     * @return the 32-byte HMAC-SHA256 of [data]; compare it with [constantTimeEquals], never with
     *   `==`
     */
    public fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray

    /**
     * @param data the data to hash
     * @return the 32-byte SHA-256 hash of [data]
     */
    public fun sha256(data: ByteArray): ByteArray

    /**
     * @param size number of bytes
     * @return [size] bytes from a cryptographically secure random source
     */
    public fun randomBytes(size: Int): ByteArray
}

/**
 * Compares secret values, such as signatures, so that the time taken does not reveal how many
 * leading bytes matched. A plain comparison stops at the first difference, which lets an attacker
 * who can time many attempts guess a valid signature byte by byte. Only the lengths may leak, as
 * they are not secret.
 *
 * @param first the first value
 * @param second the second value
 * @return whether both contain the same bytes
 */
internal fun constantTimeEquals(first: ByteArray, second: ByteArray): Boolean {
    var difference = first.size xor second.size
    val shared = minOf(first.size, second.size)
    for (index in 0 until shared) {
        difference = difference or (first[index].toInt() xor second[index].toInt())
    }
    return difference == 0
}
