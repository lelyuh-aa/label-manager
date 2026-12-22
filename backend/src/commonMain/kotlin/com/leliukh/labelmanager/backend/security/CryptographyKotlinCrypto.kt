package com.leliukh.labelmanager.backend.security

import dev.whyoleg.cryptography.BinarySize.Companion.bytes
import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.CryptographySystem
import dev.whyoleg.cryptography.algorithms.HMAC
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import dev.whyoleg.cryptography.random.CryptographyRandom

/**
 * [Crypto] on top of the cryptography-kotlin library, the only place that uses it. The library
 * calls the platform's own implementations: the JDK's on the JVM and Android, CommonCrypto on iOS.
 *
 * The library's own signature verification is not used, because it compares signatures with a plain
 * `contentEquals`; callers compare with [constantTimeEquals].
 *
 * @param provider where the algorithms come from; by default the one found on the platform
 * @param random the secure random source; by default the platform's
 */
public class CryptographyKotlinCrypto(
    private val provider: CryptographyProvider = CryptographySystem.getDefaultProvider(),
    private val random: CryptographyRandom = CryptographySystem.getDefaultRandom(),
) : Crypto {

    override fun pbkdf2HmacSha256(
        password: ByteArray,
        salt: ByteArray,
        iterations: Int,
        keyBytes: Int,
    ): ByteArray =
        provider
            .get(PBKDF2)
            .secretDerivation(SHA256, iterations, keyBytes.bytes, salt)
            .deriveSecretToByteArrayBlocking(password)

    override fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray =
        provider
            .get(HMAC)
            .keyDecoder(SHA256)
            .decodeFromByteArrayBlocking(HMAC.Key.Format.RAW, key)
            .signatureGenerator()
            .generateSignatureBlocking(data)

    override fun sha256(data: ByteArray): ByteArray =
        provider.get(SHA256).hasher().hashBlocking(data)

    override fun randomBytes(size: Int): ByteArray = random.nextBytes(size)
}
