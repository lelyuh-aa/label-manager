# Backend

The Label Manager API is written once and runs in two places: as a real HTTP server and inside
the Android app's `mock` flavor. Both run the same Kotlin code, so anyone can install the app
and play without any server, and switching the app to the real server changes nothing but the
transport.

```
                    ┌──────────────────────────────┐
                    │ :contract                    │  DTOs, routes, error codes,
                    │ (multiplatform: JVM, iOS)    │  JSON configuration, limits
                    └──────────────┬───────────────┘
                                   │
                    ┌──────────────┴───────────────┐
                    │ :backend                     │  game rules, auth, market,
                    │ (multiplatform: JVM, iOS)    │  rival labels, LabelBackend
                    │ handle(ApiRequest): Response │
                    └───────┬──────────────┬───────┘
                            │              │
     ┌──────────────────────┴───┐      ┌───┴──────────────────────────┐
     │ app, mock flavor         │      │ :server                      │
     │ Ktor client MockEngine   │      │ Ktor server (Netty)          │
     │ InMemoryBackendStore     │      │ ExposedBackendStore          │
     │ + JSON snapshot file     │      │ + SQLite                     │
     └──────────────────────────┘      └──────────────┬───────────────┘
                                                      │ HTTP
                                       ┌──────────────┴───────────────┐
                                       │ app, remote flavor; any web  │
                                       │ or mobile front end; curl    │
                                       └──────────────────────────────┘
```

## Modules

| Module | What it holds |
| --- | --- |
| `:contract` | Request and response DTOs, `ApiRoutes`, `ApiQuery`, `ErrorCodeDto`, `ApiJson`, `ContractLimits`, `Countries`. Shared by every party; Kotlin Multiplatform, for the JVM and iOS. |
| `:backend` | The API itself, independent of any HTTP library. `LabelBackend.handle(ApiRequest): ApiResponse` answers every request; `newActivity` tells which labels got activity events. Kotlin Multiplatform: runs on the JVM (the server, and Android API 26+) and on iOS. |
| `:server` | A thin Ktor application that forwards every `/api` request to `LabelBackend`, plus the WebSocket for live activity, SQLite storage, CORS, logging and the API docs. |

Inside `:backend`:

| Package | Role |
| --- | --- |
| `api` | `LabelBackend`, a small router with path templates, error mapping, DTO mappers |
| `domain` | models, `GameRules`, `RatingRules`, services (`AuthService`, `LabelService`, `ArtistService`, `MarketService`, `ActivityService`, `FavoritesService`, `RatingsService`), `DealExecutor`, keyset paging, validation |
| `generation` | labels and artists with realistic names for 22 countries |
| `security` | PBKDF2 password hashing, HS256 access tokens, rotating refresh tokens. All primitives (PBKDF2, HMAC, SHA-256, random bytes) go through the `Crypto` interface, implemented with `cryptography-kotlin` (JDK provider on the JVM, CommonCrypto on iOS). Signatures are compared in constant time by our own code. |
| `simulation` | rival labels: seeding and the market simulation |
| `data` | `BackendStore` and its in-memory implementation; the snapshot is read and written through `SnapshotStorage`, with `FileSnapshotStorage` on `kotlinx-io` |

## Rules

| Rule | Where |
| --- | --- |
| One account per email, case-insensitive; one label per account | `AuthService.register` |
| New label: 16 artists, 4 per genre (pop, rock, hip-hop, electronic) | `GameRules`, `LabelGenerator` |
| Budget $3,000,000; age random 18–45; value $400,000 + $40,000 per hit, +$150,000 up to age 25 | `GameRules` |
| Label value = sum of artist values | `LabelView.value` |
| Owner edits label name and country, artist first name, last name and country | `LabelService`, `ArtistService` |
| Owner lists an artist with an asking price; one open listing per artist; can withdraw | `MarketService`, `DealExecutor.list` |
| Seller changes the asking price; the listing keeps its listing time and initial price and counts the changes; a price is fixed for 10 minutes after listing and after every change (`409 PRICE_CHANGE_TOO_SOON`); the same price again changes nothing | `MarketService.changePrice`, `DealExecutor.reprice`, `BackendConfig.priceChangeCooldown` |
| Market filters: artist name, label name, artist country, label country, price range, genres, favorites only | `MarketService.listings` |
| Buyer pays exactly the asking price; both budgets change; value grows by 5 % per hit, 5–50 % | `DealExecutor.purchase`, `GameRules.valueAfterDeal` |
| A buyer may name the price they agreed to; when it is no longer the asking price the purchase fails with `409 PRICE_CHANGED` and changes nothing, checked in the same transaction as the purchase | `DealExecutor.purchase` |
| Cannot buy own artist, cannot overspend, a sold listing is gone | `DealExecutor.purchase` |
| Two simultaneous buyers: exactly one wins, the other gets `409 LISTING_NOT_AVAILABLE` | one store transaction per purchase |
| A price change racing a purchase: either the price changes first and the purchase gets `409 PRICE_CHANGED`, or the purchase comes first and the price change gets `409 LISTING_NOT_AVAILABLE` | one store transaction per operation |
| Favorites: other labels' artists only (`409 CANNOT_FAVORITE_OWN_ARTIST`); adding and removing are idempotent; newest first; no limit | `FavoritesService` |
| A favorite follows the artist, listed or not; buying the artist removes it from the buyer's favorites | `FavoritesService`, `DealExecutor.purchase` |
| Listing, selling, withdrawing or repricing an artist adds an activity event for every label that has it in its favorites; the buyer gets only the purchase event; adding an artist already on the market adds none | `DealExecutor` |
| A price change event carries the new price in `amount` and the old one in `previousAmount` | `DealExecutor.reprice` |

Every failure has a machine-readable code (`ErrorCodeDto`) and a fixed HTTP status, documented in
[`docs/api/openapi.yaml`](api/openapi.yaml).

## Storage

`BackendStore` offers two operations, `read { }` and `write { }`. A write block is atomic: if it
throws, nothing it changed is kept. The interface is deliberately small (find and save per entity),
so a new database costs one class.

- **In the app** — `InMemoryBackendStore`: state in memory, writes serialised by a mutex and applied
  to a copy that replaces the state only after the block succeeds. With a snapshot file the whole
  state is written as JSON after each write (temporary file, then rename) and read back lazily on
  the first request. Broken content is discarded; a file that cannot be read, e.g. on an iPhone
  before the first unlock, fails the request with a 500 and is read again on the next one.
- **On the server** — `ExposedBackendStore`: SQLite through Exposed, one serializable transaction per
  call, WAL journal, writes queued in process because SQLite has a single writer. The file is
  `server/data/label-manager.db` by default. Missing tables are created on start, and
  `SchemaMigrations` adds the columns a newer server needs to the tables of an older file, with
  the values the old rows get: a listing's initial price is its asking price.

## Live activity

A client learns about new activity events without asking for them again and again:

1. `SignalingBackendStore` wraps the store. After a transaction with new events is stored, it sends
   the ids of their labels through `LabelBackend.newActivity`; a rolled-back one sends nothing.
2. **On the server**, the WebSocket `GET /api/v1/activity/live` forwards them as the text message
   `NEW_ACTIVITY` to the clients of those labels. **In the app's `mock` flavor** the app listens to
   `newActivity` directly.
3. The client loads the feed. A message carries no data, so one that is repeated or merged with
   another does no harm.

The access token is checked before the connection is upgraded, so an expired one gets the usual 401.
The server sends a message as soon as it listens, which covers events missed while disconnected, and
closes the connection when the token expires. It pings every 30 seconds and drops clients that do not
answer.

The app keeps the connection open while it is on screen and the user is signed in. In the background a
check every 15 minutes finds new events. The signals live in the process that stores the events, so
several server processes would need a shared channel between them.

## Ratings

`GET /api/v1/ratings` compares all labels, user-owned and rival ones, in three ratings and an overall
one. It is public: without a token it returns the top, with one also the caller's own place.

| Rating | Value | Share of overall |
| --- | --- | --- |
| Net worth | budget plus roster value now | 40 % |
| Trading profit | net worth gained in the deals of the last 7 days | 40 % |
| Activity | purchases and sales of the last 7 days | 20 % |
| Overall | 0–100 points: in each rating above a label earns the share of the other labels it beats | |

- **Returned artists** — when an artist returns to a label that sold them less than 30 days ago,
  neither that sale nor the return counts for the trading profit and activity of any label. Net worth
  is always the real one.
- **Equal values** share a position (1, 2, 2, 4) and are ordered by name. The top holds every label in
  the first 10 positions, so it can be longer than 10. Labels without a counted deal stay out of the
  top of trading profit and activity.
- **Position change** — compared with 7 days ago. No history is stored: only deals change a net worth,
  so the old one is today's without the deals made since. Labels younger than 7 days have none.
- **Calculation** — about once an hour (`BackendConfig.ratingsInterval`), for all labels at once.
  The result replaces the stored one in a single transaction and requests only read it. The server
  checks on its 30-second timer whether a calculation is due; a request for the ratings checks too,
  which is all the in-app backend needs. A request of a label that is not rated yet calculates them
  at once, so new users find their label.

The rules are in `RatingRules`, the schedule and reading in `RatingsService`.

## Rival labels

A market with one user would be empty, so the backend runs rival labels.

- **First start** — 24 rival labels are created with full rosters, 40 past deals between them
  (artists already have a history and grown values) and 30 open listings of various ages.
  Listings older than a day already had their price cuts, so the market shows price changes at once.
- **Every 2 simulated minutes** — a rival may list an artist at 95–160 % of its value; rivals may buy
  each other's listings; every user listing older than 2 minutes may catch a rival's interest. The
  chance falls as the asking price rises above the market value and is zero above twice the value.
  Rivals never pay more than their budget and do not buy back an artist they sold less than 30 days
  ago, so they cannot make the ratings ignore a user's deals by accident.
- **Prices of rival listings** (`RivalPricing`) — a listing whose price has not changed for a day is
  cut by 5–10 %, never below 90 % of the artist's value: on day 1, 2 and 3, before the rival
  withdraws it after 3.5 days. A listing priced below the artist's value that is still unsold after
  3 hours rises once, by 5–10 % and to at least the value, and only before its first cut. Prices
  are rounded to $5,000. A due change happens with a 10 % chance per tick, so changes spread over
  about an hour, and a listing is not sold in the tick its price changed. A price change keeps the
  listing's age, so rivals judge a cut listing as soon as it is cut.
- **Same rules** — every deal goes through `DealExecutor`, exactly like a user's purchase, so the
  user gets the money, the activity event and the value increase as in any other sale, and hears when
  a rival lists, reprices, sells or withdraws a favorite.
- **Lazy replay** — time is replayed on every request (and on a 30-second timer on the server), at
  most 90 ticks at once; a longer pause skips the rest. With a seeded `Random` and a fixed clock the
  outcome is reproducible, which the tests rely on.

## Running the server

```bash
./gradlew :server:run
```

| Variable | Default | Meaning |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `LABEL_DB_PATH` | `data/label-manager.db` (relative to `server/`) | SQLite file |
| `LABEL_JWT_SECRET` | development key, with a warning in the log | access token signing key |
| `LABEL_SIMULATION` | `on` | `off` disables the rival labels |

- Swagger UI: <http://localhost:8080/docs>; the raw OpenAPI file: <http://localhost:8080/openapi.yaml>.
- The Android emulator reaches the host machine at `http://10.0.2.2:8080`, the default `BASE_URL` of
  the app's `remote` flavor.
- A phone connected over USB reaches it through `adb`, on its own `localhost`:

  ```
  adb reverse tcp:8080 tcp:8080
  ./gradlew :androidApp:installRemoteDebug -PlabelManager.remoteBaseUrl=http://localhost:8080/
  ```

  The machine's address in the local network does not work: the app allows plain HTTP only to
  `10.0.2.2`, `localhost` and `127.0.0.1` (`network_security_config.xml`), and needs HTTPS for
  everything else. To try the app offline, take the connection away with
  `adb reverse --remove tcp:8080`; airplane mode does not cut the cable.
- A self-contained jar for deployment: `./gradlew :server:buildFatJar`, then
  `java -jar server/build/libs/label-manager-server.jar`.

## Using the in-process backend

The app's `mock` flavor builds the backend once and answers Ktor client requests from it:

```kotlin
val backend = LabelBackendFactory.inMemory(
    snapshotStorage = FileSnapshotStorage(File(context.noBackupFilesDir, "backend.json").absolutePath),
)

val engine = MockEngine { request ->
    val response = backend.handle(
        ApiRequest(
            method = request.method.value,
            path = request.url.encodedPath,
            query = request.url.parameters.entries().associate { it.key to it.value },
            headers = request.headers.entries().associate { it.key to it.value.joinToString(",") },
            body = (request.body as? TextContent)?.text,
        )
    )
    respond(response.body.orEmpty(), HttpStatusCode.fromValue(response.status), headersOf(...))
}
```

The first request seeds the rival labels and writes the snapshot, so it takes noticeably longer than
the rest; later requests are in-memory operations plus one file write per change.

## Walkthrough with curl

```bash
# 1. sign up: a label of 16 artists and a budget are created
curl -s -X POST localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"coach@example.com","password":"password1"}'
# → {"accessToken":"eyJ…","accessTokenExpiresAt":"…","refreshToken":"…","user":{…}}

TOKEN=eyJ…   # the accessToken from the response

# 2. the label with its roster, budget and value
curl -s localhost:8080/api/v1/label -H "Authorization: Bearer $TOKEN"

# 3. put an artist on the market
curl -s -X POST localhost:8080/api/v1/market/listings \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"artistId":"<artist id>","askingPrice":1500000}'

# 4. browse the market: hip-hop up to $2M from German labels, cheapest first
curl -s "localhost:8080/api/v1/market/listings?genres=HIP_HOP&maxPrice=2000000&labelCountry=DE&sort=PRICE_ASCENDING" \
  -H "Authorization: Bearer $TOKEN"

# 5. change the price of your listing, at most once in 10 minutes
curl -s -X PATCH localhost:8080/api/v1/market/listings/<listing id> \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"askingPrice":1350000}'

# 6. buy a listing at the price you saw; 409 PRICE_CHANGED if the seller changed it since
curl -s -X POST localhost:8080/api/v1/market/listings/<listing id>/purchase \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"expectedPrice":1350000}'

# 7. what happened to the label, including sales to rival labels
curl -s localhost:8080/api/v1/activity -H "Authorization: Bearer $TOKEN"

# 8. keep an eye on another label's artist, then see the favorites and the ones on the market
curl -s -X PUT localhost:8080/api/v1/favorites/<artist id> -H "Authorization: Bearer $TOKEN"
curl -s localhost:8080/api/v1/favorites -H "Authorization: Bearer $TOKEN"
curl -s "localhost:8080/api/v1/market/listings?favoritesOnly=true" -H "Authorization: Bearer $TOKEN"

# 9. the ratings of all labels; with a token also the place of your own
curl -s localhost:8080/api/v1/ratings
curl -s localhost:8080/api/v1/ratings -H "Authorization: Bearer $TOKEN"

# 10. hear about new activity at once; needs a WebSocket client such as websocat
websocat -H "Authorization: Bearer $TOKEN" ws://localhost:8080/api/v1/activity/live
```

## Tests

```bash
./gradlew :contract:testAll :backend:testAll :server:test
```

- `:contract` — route builders and the JSON format, on the JVM and in the iOS simulator.
- `:backend` — on the JVM and in the iOS simulator, unit tests for every rule above, plus known-answer tests of the cryptography and of the stored password hash and token formats: generation, hashing and tokens, the store, each
  service, the purchase race, races of a price change with purchases, withdrawals and other price
  changes, paging, the simulation, and end-to-end tests of every endpoint
  through `LabelBackend.handle`.
- `:server` — the SQLite store and its migration from an older file, and HTTP tests through Ktor's
  `testApplication`: a trade between two users, the purchase race, a price change racing two
  buyers, error bodies, CORS, the docs, a restart and the live WebSocket.
