package com.leliukh.labelmanager.backend.testing

import com.leliukh.labelmanager.backend.security.CryptographyKotlinCrypto
import com.leliukh.labelmanager.backend.BackendConfig
import com.leliukh.labelmanager.backend.SimulationConfig
import com.leliukh.labelmanager.backend.data.memory.InMemoryBackendStore
import com.leliukh.labelmanager.backend.domain.ids.IdGenerator
import com.leliukh.labelmanager.backend.domain.services.ActivityService
import com.leliukh.labelmanager.backend.domain.services.AuthService
import com.leliukh.labelmanager.backend.domain.services.MarketService
import com.leliukh.labelmanager.backend.domain.services.ArtistService
import com.leliukh.labelmanager.backend.domain.services.Session
import com.leliukh.labelmanager.backend.domain.services.LabelService
import com.leliukh.labelmanager.backend.domain.services.DealExecutor
import com.leliukh.labelmanager.backend.domain.services.FavoritesService
import com.leliukh.labelmanager.backend.domain.services.RatingsService
import com.leliukh.labelmanager.backend.generation.LabelGenerator
import com.leliukh.labelmanager.backend.security.PasswordHasher
import com.leliukh.labelmanager.backend.security.TokenService
import com.leliukh.labelmanager.backend.simulation.RivalLabelsSeeder
import com.leliukh.labelmanager.backend.simulation.RivalMarketSimulator
import kotlin.random.Random
import kotlinx.datetime.TimeZone
import kotlin.test.fail

/**
 * Every domain service wired to one in-memory store, a test clock and a seeded random.
 *
 * @param seed seed of the random source
 */
internal class ServicesFixture(seed: Int = 11) {

    val clock = TestClock()
    val store = InMemoryBackendStore(snapshotStorage = null)
    val random = Random(seed)
    val config = BackendConfig(passwordHashIterations = 1_000)
    val idGenerator = IdGenerator(random)
    val executor = DealExecutor(idGenerator, config.priceChangeCooldown)
    val auth =
        AuthService(
            store = store,
            clock = clock,
            config = config,
            passwordHasher =
                PasswordHasher(config.passwordHashIterations, CryptographyKotlinCrypto()),
            tokenService = TokenService(config, clock, CryptographyKotlinCrypto()),
            labelGenerator = LabelGenerator(random, idGenerator),
            idGenerator = idGenerator,
        )
    val labels = LabelService(store)
    val artists = ArtistService(store)
    val market = MarketService(store, clock, executor)
    val activity = ActivityService(store)
    val favorites = FavoritesService(store, clock)
    val ratings = RatingsService(store, clock, config.ratingsInterval)

    /**
     * @param name local part of the email
     * @return a session of a new account
     */
    suspend fun register(name: String): Session = auth.register("$name@example.com", "password1")

    /**
     * @param config settings of the rival labels
     * @return the rival labels simulation over this fixture's store, clock and random
     */
    fun simulator(config: SimulationConfig = SimulationConfig()): RivalMarketSimulator =
        RivalMarketSimulator(
            store = store,
            clock = clock,
            random = random,
            executor = executor,
            seeder =
                RivalLabelsSeeder(
                    config,
                    random,
                    LabelGenerator(random, idGenerator),
                    executor,
                    TimeZone.UTC,
                ),
            config = config,
        )

    /**
     * @param labelId label id
     * @return id of any artist of the label
     */
    suspend fun anyArtistOf(labelId: String): String = store.read {
        artistsOfLabel(labelId).first().id
    }
}

/**
 * Runs a block that must fail with [T].
 *
 * @param block code expected to throw
 * @return the thrown error
 */
suspend inline fun <reified T : Throwable> expectFailure(block: () -> Unit): T {
    val error = runCatching { block() }.exceptionOrNull()
    if (error !is T) fail("Expected ${T::class.simpleName}, got $error")
    return error as T
}
