package com.leliukh.labelmanager.backend

import com.leliukh.labelmanager.backend.api.LabelBackend
import com.leliukh.labelmanager.backend.api.endpoints.EndpointServices
import com.leliukh.labelmanager.backend.api.endpoints.apiRouter
import com.leliukh.labelmanager.backend.data.BackendStore
import com.leliukh.labelmanager.backend.data.SignalingBackendStore
import com.leliukh.labelmanager.backend.data.memory.InMemoryBackendStore
import com.leliukh.labelmanager.backend.data.memory.SnapshotStorage
import com.leliukh.labelmanager.backend.domain.ids.IdGenerator
import com.leliukh.labelmanager.backend.domain.services.ActivityService
import com.leliukh.labelmanager.backend.domain.services.AuthService
import com.leliukh.labelmanager.backend.domain.services.MarketService
import com.leliukh.labelmanager.backend.domain.services.ArtistService
import com.leliukh.labelmanager.backend.domain.services.LabelService
import com.leliukh.labelmanager.backend.domain.services.DealExecutor
import com.leliukh.labelmanager.backend.domain.services.FavoritesService
import com.leliukh.labelmanager.backend.domain.services.RatingsService
import com.leliukh.labelmanager.backend.generation.LabelGenerator
import com.leliukh.labelmanager.backend.security.Crypto
import com.leliukh.labelmanager.backend.security.CryptographyKotlinCrypto
import com.leliukh.labelmanager.backend.security.PasswordHasher
import com.leliukh.labelmanager.backend.security.TokenService
import com.leliukh.labelmanager.backend.simulation.RivalLabelsSeeder
import com.leliukh.labelmanager.backend.simulation.RivalMarketSimulator
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.datetime.toLocalDateTime

/** Builds a ready-to-use [LabelBackend]. */
public object LabelBackendFactory {

    /**
     * In-process backend for the app's mock flavor. The state survives restarts when a snapshot
     * storage is given. Nothing is read from it until the first request.
     *
     * @param snapshotStorage where to persist the state; null keeps it in memory only
     * @param clock source of the current time
     * @param random source of randomness for generated data and value increases
     * @param config tunable settings
     * @param crypto password hashing, token signing and secure random bytes
     * @return the backend
     */
    public fun inMemory(
        snapshotStorage: SnapshotStorage?,
        clock: Clock = Clock.System,
        random: Random = Random.Default,
        config: BackendConfig = BackendConfig(),
        crypto: Crypto = CryptographyKotlinCrypto(),
    ): LabelBackend = create(InMemoryBackendStore(snapshotStorage), clock, random, config, crypto)

    /**
     * Backend over any [BackendStore], e.g. a database on the server.
     *
     * @param store persistent state
     * @param clock source of the current time
     * @param random source of randomness for generated data and value increases
     * @param config tunable settings
     * @param crypto password hashing, token signing and secure random bytes
     * @return the backend
     */
    public fun create(
        store: BackendStore,
        clock: Clock = Clock.System,
        random: Random = Random.Default,
        config: BackendConfig = BackendConfig(),
        crypto: Crypto = CryptographyKotlinCrypto(),
    ): LabelBackend {
        val signalingStore = SignalingBackendStore(store)
        val idGenerator = IdGenerator(random)
        val labelGenerator = LabelGenerator(random, idGenerator)
        val executor = DealExecutor(idGenerator, config.priceChangeCooldown)
        val auth =
            AuthService(
                store = signalingStore,
                clock = clock,
                config = config,
                passwordHasher = PasswordHasher(config.passwordHashIterations, crypto),
                tokenService = TokenService(config, clock, crypto),
                labelGenerator = labelGenerator,
                idGenerator = idGenerator,
            )
        val ratings = RatingsService(signalingStore, clock, config.ratingsInterval)
        val services =
            EndpointServices(
                auth = auth,
                labels = LabelService(signalingStore),
                artists = ArtistService(signalingStore),
                market = MarketService(signalingStore, clock, executor),
                activity = ActivityService(signalingStore),
                favorites = FavoritesService(signalingStore, clock),
                ratings = ratings,
                today = { clock.now().toLocalDateTime(config.timeZone).date },
            )
        val simulator =
            RivalMarketSimulator(
                store = signalingStore,
                clock = clock,
                random = random,
                executor = executor,
                seeder =
                    RivalLabelsSeeder(
                        config.simulation,
                        random,
                        labelGenerator,
                        executor,
                        config.timeZone,
                    ),
                config = config.simulation,
            )
        return LabelBackend(
            router = apiRouter(services),
            authenticator = auth::authenticate,
            simulator = simulator,
            ratings = ratings,
            newActivity = signalingStore.newActivity,
        )
    }
}
