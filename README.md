# Label Manager

A record label management game: start a label with 16 signed artists and a budget, manage the
roster, and buy and sell artist contracts on a live market where rival labels trade too.

The repository holds an Android app, an iOS app and the REST API they talk to. The API is written
once in Kotlin and runs both as a real HTTP server and inside the app, so the apps work out of the
box without any server, and switching to the real server changes only the transport.

## Migration to Kotlin Multiplatform

The app and the backend are moving to Kotlin Multiplatform to add an iOS app. The goals,
architecture and phases are described in [docs/kmp-migration.md](docs/kmp-migration.md).

- [x] **0. Foundation**
  - [x] Tag the native Android state (`v1.0.0-native-android`)
  - [x] Document the plan and architecture
  - [x] Shared Gradle setup
  - [x] iOS toolchain spike
  - [x] iOS job in CI
- [x] **1. Contract** is multiplatform
- [x] **2. Backend** is multiplatform
- [x] **3. Android app** on shared code
  - [x] 3a. Koin instead of Hilt
  - [x] 3b. Shared domain and data
  - [x] 3c. Shared presentation
  - [x] 3d. Shared Compose Multiplatform UI
- [ ] **4. iOS app** with the shared UI
  - [x] 4a. App in mock mode
  - [x] 4b. iOS platform services
  - [ ] 4c. Remote mode and parity
- [ ] **5. SwiftUI design** on iOS
  - [ ] 5a. Foundation and UI switch
  - [ ] 5b. Auth
  - [ ] 5c. Roster, artist, label
  - [ ] 5d. Market and deals
  - [ ] 5e. Favorites, activity, rating
  - [ ] 5f. Profile and final parity

## Screenshots

<table>
  <tr>
    <td><img src="docs/images/welcome.png" width="200" alt="Welcome screen"></td>
    <td><img src="docs/images/roster.png" width="200" alt="Roster"></td>
    <td><img src="docs/images/rating.png" width="200" alt="Rating"></td>
  </tr>
  <tr>
    <td><img src="docs/images/artist.png" width="200" alt="Artist profile"></td>
    <td><img src="docs/images/market.png" width="200" alt="Market"></td>
    <td><img src="docs/images/deal-done.png" width="200" alt="Deal summary"></td>
  </tr>
  <tr>
    <td><img src="docs/images/activity.png" width="200" alt="Activity feed"></td>
    <td><img src="docs/images/roster-dark.png" width="200" alt="Roster in the dark theme"></td>
    <td><img src="docs/images/profile-dark.png" width="200" alt="Profile in the dark theme"></td>
  </tr>
</table>

The images are Compose previews rendered by the screenshot tests.

## Features

- **Accounts**: sign up and sign in with email and password; one label per account. Tokens are kept
  in an encrypted DataStore on Android and in the Keychain on iOS; the access token is refreshed
  transparently.
- **Your label**: 16 artists, four in each genre (pop, rock, hip-hop, electronic), aged 18–45, and
  a $3M budget. An artist's value starts at $400K plus $40K per chart hit, with a bonus for artists
  up to 25. Rename the label, change its country, rename artists and change their nationality.
- **Roster tab**: the label with its budget and value, artists grouped by genre, search that
  ignores case and accents. Cached in Room, so it opens instantly and offline.
- **Rating**: your place among all labels, shown on the Roster tab, and the best labels on a podium
  and in a list: overall, by net worth, by trading profit and by activity, with the places gained or
  lost in 7 days. The rules are explained in the app.
- **Market**: list an artist with an asking price, buy other labels' artists for theirs. Filter
  by price, genre, artist country and label country, search by artist or label name, sort by date
  or price. After every deal both budgets change and the artist's value grows by 5% per chart hit,
  from 5% up to 50%. A seller can change the asking price of an open listing, at most once every
  10 minutes; rival labels cut theirs too. Listings show how far the price moved from the first one
  and how many times it changed, and a buyer whose price changed meanwhile confirms the new one.
- **Favorites**: star other labels' artists on their profile or in Market to keep a shortlist for
  future deals; those for sale come first, with price and Buy. It works offline: stars are saved
  on the device at once and synced in the background. A Favorites tab appears when all five tab
  labels fit; on narrower screens, larger fonts or longer languages, Market opens it instead.
  Buying an artist removes it from your favorites, and Market can show favorites only.
- **Activity**: deals, listings and price changes of your label and news about your favorites,
  grouped by day and filtered by kind, with an unread badge.
- **Alerts**: a system notification when a rival label buys one of your artists, and when a favorite
  is listed, sold, withdrawn or gets a new price; tapping a favorite's opens the artist. They arrive
  at once while the app is open and, on Android, within about 15 minutes when it is closed. Each kind
  has its own switch, and its own notification channel on Android. An event read in the app loses
  its notification. The icon shows the number of unread events on iOS, and on Android whatever the
  launcher shows for notifications.
- **Profile**: light, dark or system theme, favorite and sale alerts, app language, sign out.
- English, Russian, German, Spanish and French; light and dark themes; TalkBack labels.

The iOS app shows the same screens and has every feature so far. While it is closed, iOS decides when it
may look for new alerts, so they can take longer than on Android.

## Project structure

| Module | What it is |
|---|---|
| `:contract` | The API contract, Kotlin Multiplatform (JVM, iOS): DTOs, routes, error codes, JSON configuration and limits, shared by the app and the backend. |
| `:backend` | The game itself, Kotlin Multiplatform (JVM, iOS): rules, auth, market, the rival-label simulation and `LabelBackend.handle(request)`. |
| `:server` | A Ktor (Netty) server around `:backend` with SQLite storage and Swagger UI at `/docs`. |
| `:androidApp` | The Android app: entry point, build flavors, splash screen, notifications and workers. |
| `iosApp/` | The Xcode project of the iOS app: a SwiftUI entry point around the shared UI, its icon, launch screen and settings. |
| `:shared:core` | Small common code for every shared module, Kotlin Multiplatform (Android, iOS), e.g. `AppInfo`, which the app implements. |
| `:shared:domain` | Models, repository interfaces and interactors, Kotlin Multiplatform (Android, iOS). |
| `:shared:data` | Repositories, API clients, Room and storage, Kotlin Multiplatform (Android, iOS). |
| `:shared:presentation` | View models with their state, actions and events, VOs and mappers, Kotlin Multiplatform (Android, iOS). The state is typed; each UI turns it into text. |
| `:shared:ui` | The screens, navigation and design system on Compose Multiplatform, with the strings, fonts and images as Compose resources, Kotlin Multiplatform (Android, iOS). |
| `:shared:mock` | The backend inside the app in mock mode: a Ktor engine that hands requests to `:backend`, its activity signals and its data file, Kotlin Multiplatform (Android, iOS). |
| `:shared:app` | Assembles the apps, Kotlin Multiplatform (Android, iOS): the dependency graph, the background work every platform runs, and the iOS entry point and `SharedApp` framework. |
| `:shared:testing` | Fakes and fixtures for tests of every layer, Kotlin Multiplatform (Android, iOS). Never part of an app. |

The build setup the modules share is in [build-logic](build-logic/README.md).

More on the API: [docs/backend.md](docs/backend.md) and the OpenAPI spec in
[docs/api/openapi.yaml](docs/api/openapi.yaml).

### Multiplatform modules and targets

A multiplatform module is one source code compiled once per *target*, and a target is the kind of
build that comes out:

| Target | Output | Runs on |
|---|---|---|
| JVM | Java bytecode | A server, and also Android |
| Android | Bytecode with access to the Android SDK | Android only |
| iOS | Native Apple code | iPhone and the simulator |

`:backend` shows why a module that both apps use can still have a JVM target. This is its shape
after phase 2 of the [migration](docs/kmp-migration.md). All its code is in `commonMain`: the
platform differences are hidden behind libraries (`cryptography-kotlin` picks `java.security` on the
JVM and CommonCrypto on iOS, `kotlinx-io` handles files), so it has no `jvmMain` or `iosMain` code of
its own.

```
:backend
├── commonMain   game rules, market, auth, simulation, LabelBackend   (all code)
├── jvmMain      only the cryptography provider for java.security
└── iosMain      only the cryptography provider for Apple APIs

JVM build  =  commonMain + jvmMain   →  :server, and the Android app in mock mode
iOS build  =  commonMain + iosMain   →  the iOS app in mock mode
```

In mock mode the app contains the backend and calls it in its own process: Android the JVM build,
iOS the iOS build, because iOS cannot run Java bytecode. In remote mode the app contains no backend
and talks to `:server` over HTTP.

The targets each module has once the migration is done:

| Module | Targets | Why |
|---|---|---|
| `:contract`, `:backend` | JVM, iOS | Used by the server and both apps, and need no Android SDK |
| `:shared:*` | Android, iOS | Used only by the apps, and will need the Android SDK, for the database or secure storage |
| `:server` | JVM, not multiplatform | Runs only on a computer |

An Android target in `:contract` or `:backend` would build nearly the same bytecode as the JVM one a
second time. It is added only if one of them ever needs the Android SDK. Until then the compiler does
not check that their JVM code works on every Android version the app supports (API 26 and newer), so
Java APIs used there have to be chosen with that in mind.

### The app

- **Stack**: Kotlin, Compose Multiplatform with Material 3, Navigation 3, Koin, Ktor client (HTTP and WebSocket) with
  kotlinx.serialization, Room 3 on the bundled SQLite, Paging 3, DataStore (with Tink encryption on
  Android and the Keychain on iOS), WorkManager; min SDK 26, iOS 17.
- **Packages**: `core/` for shared infrastructure (network, session, settings, design system),
  `features/<name>/` for features; each split into `data`, `domain` and `presentation` layers,
  with Koin modules in `di/`. The layers live in their own modules: `domain` in `:shared:domain`,
  `data` in `:shared:data`, `presentation` in `:shared:presentation`, and the Compose screens and
  navigation of `presentation` in `:shared:ui`.
- **Dependency injection**: Koin with its compiler plugin, which checks the whole graph at build
  time, across modules too. It also checks the types of the parameters screens pass to their view
  models, but not that a screen passes them at all.
  `:shared:app` assembles what every platform shares, `sharedAppModule`, and the storage of each
  platform. Each app starts the graph itself with what only it has: `LabelManagerGraph` on Android,
  where `mock` and `remote` each bring their own `backendModule`, and `IosGraph` on iOS.
- **Layers**: repositories talk to one source each (API, Room, preferences); interactors in the
  domain layer combine them, e.g. a purchase refreshes the cached roster, and signing in or out
  clears it. View models expose one `StateFlow` of view state, take user actions through a single
  `handleUiAction`, and send one-off events (navigation, results) through a channel.
- **Design system**: tokens (colors, type, spacing, shapes) and components in
  `core/design_system` of `:shared:ui`, with previews for every state.
- **Resources**: strings in five languages, the Geist fonts and images are Compose resources in
  `shared/ui/src/commonMain/composeResources`, the texts of notifications too. Only what Android alone
  shows (the app name and the notification channels) stays in Android resources.

## Build flavors

| Flavor | API |
|---|---|
| `mock` (default) | The backend runs inside the app behind a Ktor `MockEngine`, with simulated latency and its data saved to a file. No server and no internet permission needed. |
| `remote` | A real server over HTTP, `http://10.0.2.2:8080/` (the host machine from the emulator) by default. |

The iOS app is built in mock mode only so far; the choice of a server comes with phase 4c.

## Running

Open the project in Android Studio and run the `androidApp` configuration with the `mockDebug` variant,
or from the command line:

```
./gradlew :androidApp:installMockDebug
```

To use the real server, start it and install the `remote` flavor:

```
./gradlew :server:run
./gradlew :androidApp:installRemoteDebug
```

Another server address: `./gradlew :androidApp:installRemoteDebug -PlabelManager.remoteBaseUrl=https://example.com/`.
The server reads `PORT`, `LABEL_DB_PATH`, `LABEL_JWT_SECRET` and `LABEL_SIMULATION` from the
environment.

### iOS

On a Mac with Xcode 27 and a JDK: open `iosApp/iosApp.xcodeproj`, choose an iPhone simulator and run
the `iosApp` scheme. Its first build phase runs Gradle, which builds the `SharedApp` framework from
`:shared:app`, so the first build takes a while. To run on an iPhone, put your team id into
`TEAM_ID` in `iosApp/Configuration/Config.xcconfig`; the bundle id, name and version are there too.

The framework alone, without Xcode: `./gradlew :shared:app:linkDebugFrameworkIosSimulatorArm64`.

## Release build

Release builds are minified, obfuscated and shrunk with R8:

```
./gradlew :androidApp:assembleMockRelease
```

They are signed with the debug key so they can be installed for review.

## Tests

All unit tests of the project, on the JVM, Android and in the iOS simulator:

```
./gradlew testAll --continue
```

It runs them even when nothing changed and ends with a table of results by module. `--continue`
keeps going after a failure. A module that does not compile is missing from the table, and the build
fails. The iOS tests need a Mac with Xcode and are skipped elsewhere.

`./gradlew :shared:core:testAll` runs one module. A single test task such as `./gradlew :backend:test`
is skipped when nothing changed; add `--rerun` after it to run it again.

Screenshot tests are separate, see below.

- Unit tests for view models, interactors, repositories (with Ktor `MockEngine` and an in-memory
  Room database), paging sources and mappers. Tests move with their code, so those of the shared
  modules are in `commonTest` where they can be, and run on iOS too; fakes and fixtures are in
  `:shared:testing`.
- Screenshot tests with Roborazzi: every `@Preview` is rendered and compared with the reference
  images in `androidApp/screenshots`. Record new references with
  `./gradlew :androidApp:recordRoborazziMockDebug`, check with `./gradlew :androidApp:verifyRoborazziMockDebug`.

GitHub Actions runs three jobs on every pull request and push to `main`: unit tests on the JVM and
Android, unit tests in the iOS simulator with a build of the iOS app, and screenshot tests that keep
the images of any differences as an artifact.

## What could come next

- Add a release build and instrumented UI tests to CI.
- Push notifications while the app is closed, instead of the check every 15 minutes.
- Offline support for the market and the activity feed.

## License

Released under the [MIT License](LICENSE).
