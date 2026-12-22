package com.leliukh.labelmanager.backend.security

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class CryptoTest {

    private val crypto = CryptographyKotlinCrypto()

    @Test
    fun `PBKDF2 matches the RFC 7914 test vector`() {
        val derived =
            crypto.pbkdf2HmacSha256(
                password = "passwd".encodeToByteArray(),
                salt = "salt".encodeToByteArray(),
                iterations = 1,
                keyBytes = 64,
            )

        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc" +
                "49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783",
            derived.toHexString(),
        )
    }

    @Test
    fun `PBKDF2 matches the published vector with 4096 iterations`() {
        val derived =
            crypto.pbkdf2HmacSha256(
                password = "password".encodeToByteArray(),
                salt = "salt".encodeToByteArray(),
                iterations = 4096,
                keyBytes = 32,
            )

        assertEquals(
            "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a",
            derived.toHexString(),
        )
    }

    @Test
    fun `PBKDF2 treats non-ASCII passwords as UTF-8`() {
        val derived =
            crypto.pbkdf2HmacSha256("pässwörd–密码".encodeToByteArray(), ByteArray(16), 1_000, 32)

        assertEquals("b6bfe4dfff7878818f1ac8f8388e33e44790b88690f1f680110aa64c1ec2f1ea", derived.toHexString())
    }

    @Test
    fun `HMAC matches RFC 4231 test case 1`() {
        val mac = crypto.hmacSha256(ByteArray(20) { 0x0b }, "Hi There".encodeToByteArray())

        assertEquals(
            "b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7",
            mac.toHexString(),
        )
    }

    @Test
    fun `HMAC matches RFC 4231 test case 2`() {
        val mac =
            crypto.hmacSha256(
                "Jefe".encodeToByteArray(),
                "what do ya want for nothing?".encodeToByteArray(),
            )

        assertEquals(
            "5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843",
            mac.toHexString(),
        )
    }

    @Test
    fun `SHA-256 matches the FIPS test vectors`() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            crypto.sha256("abc".encodeToByteArray()).toHexString(),
        )
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            crypto.sha256(ByteArray(0)).toHexString(),
        )
    }

    @Test
    fun `random bytes have the requested size and differ between calls`() {
        assertEquals(32, crypto.randomBytes(32).size)
        assertEquals(0, crypto.randomBytes(0).size)
        assertNotEquals(crypto.randomBytes(32).toHexString(), crypto.randomBytes(32).toHexString())
    }
}
