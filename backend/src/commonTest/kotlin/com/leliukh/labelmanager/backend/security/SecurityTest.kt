package com.leliukh.labelmanager.backend.security

import com.leliukh.labelmanager.backend.BackendConfig
import com.leliukh.labelmanager.backend.domain.errors.DomainException
import com.leliukh.labelmanager.backend.security.CryptographyKotlinCrypto
import com.leliukh.labelmanager.backend.testing.TestClock
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class SecurityTest {

    private val crypto = CryptographyKotlinCrypto()

    @Test
    fun `a password verifies against its own hash only`() {
        val hasher = PasswordHasher(iterations = 1_000, crypto = crypto)

        val hash = hasher.hash("correct horse")

        assertTrue(hash.startsWith("pbkdf2-sha256$1000$"))
        assertTrue(hasher.verify("correct horse", hash))
        assertFalse(hasher.verify("wrong horse", hash))
        assertNotEquals(hash, hasher.hash("correct horse"))
    }

    @Test
    fun `malformed hashes never verify`() {
        val hasher = PasswordHasher(iterations = 1_000, crypto = crypto)

        listOf(
                "",
                "plain",
                "pbkdf2-md5\$1\$AA\$AA",
                "pbkdf2-sha1\$1000\$AA\$AA",
                "pbkdf2-sha256\$x\$AA\$AA",
            )
            .forEach { assertFalse(hasher.verify("anything", it)) }
    }

    @Test
    fun `an access token carries the ids until it expires`() {
        val clock = TestClock()
        val tokens = TokenService(BackendConfig(), clock, crypto)

        val token = tokens.issueAccessToken("user-1", "label-1")

        val claims = tokens.verifyAccessToken(token.token)
        assertEquals("user-1", claims.userId)
        assertEquals("label-1", claims.labelId)
        assertEquals(clock.now + 15.minutes, token.expiresAt)

        clock.advanceBy(15.minutes)
        assertFailsWith<DomainException.Unauthorized> {
            tokens.verifyAccessToken(token.token)
        }
    }

    @Test
    fun `forged and foreign tokens are rejected`() {
        val clock = TestClock()
        val tokens = TokenService(BackendConfig(), clock, crypto)
        val foreign = TokenService(BackendConfig(tokenSecret = "another-secret"), clock, crypto)
        val token = tokens.issueAccessToken("user-1", "label-1").token
        val (header, payload, signature) = token.split(".")
        val forgedPayload =
            Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
                .encode("""{"sub":"user-2","tid":"label-2","exp":9999999999}""".encodeToByteArray())

        listOf(
                "$header.$forgedPayload.$signature",
                foreign.issueAccessToken("user-1", "label-1").token,
                "$header.$payload",
                "garbage",
            )
            .forEach {
                assertFailsWith<DomainException.Unauthorized> {
                    tokens.verifyAccessToken(it)
                }
            }
    }

    @Test
    fun `a refresh token is stored under its SHA-256 hash in lowercase hex`() {
        val tokens = TokenService(BackendConfig(), TestClock(), crypto)

        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            tokens.hashRefreshToken("abc"),
        )
    }

    @Test
    fun `refresh tokens are random and stored only as a hash`() {
        val tokens = TokenService(BackendConfig(), TestClock(), crypto)

        val first = tokens.issueRefreshToken("user-1")
        val second = tokens.issueRefreshToken("user-1")

        assertNotEquals(first.token, second.token)
        assertEquals(tokens.hashRefreshToken(first.token), first.record.tokenHash)
        assertFalse(first.record.tokenHash.contains(first.token))
    }

    @Test
    fun `an access token is byte-for-byte the same as an earlier implementation issued`() {
        val tokens = TokenService(BackendConfig(), TestClock(), crypto)

        val token = tokens.issueAccessToken("user-1", "label-1").token

        assertEquals(
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9." +
                "eyJzdWIiOiJ1c2VyLTEiLCJ0aWQiOiJsYWJlbC0xIiwiaWF0IjoxNzkyOTI5NjAwLCJleHAiOjE3OTI5MzA1MDB9." +
                "-k2vdzG6klh4dnLYiI-WjYx1okFkzzUXcAOFbHY_Pj0",
            token,
        )
        assertEquals("user-1", tokens.verifyAccessToken(token).userId)
    }

    @Test
    fun `a password hash stored by an earlier implementation still verifies`() {
        val stored =
            "pbkdf2-sha256\$1000\$3lnrFkiESY7u7Aui8eadYg==\$nRppDnzEZxNVNGvuub9lVzAB5HHXOBZGqnxLpLKh5m8="
        val hasher = PasswordHasher(iterations = 120_000, crypto = crypto)

        assertTrue(hasher.verify("correct horse", stored))
        assertFalse(hasher.verify("correct horse ", stored))
    }
}
