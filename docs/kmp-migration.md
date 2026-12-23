# Kotlin Multiplatform migration

The plan to move Label Manager from a native Android app with a JVM backend to Kotlin
Multiplatform (KMP), and to add an iOS app. The [README](../README.md#migration-to-kotlin-multiplatform)
shows where the migration stands.

The last state before the migration is the tag
[`v1.0.0-native-android`](https://github.com/lelyuh-aa/label-manager/releases/tag/v1.0.0-native-android).

## Goals

- One codebase for Android and iOS. In its `mock` mode the app runs the backend itself, so the
  backend becomes multiplatform too, and iOS behaves like Android.
- iOS first gets the same UI as Android, shared with Compose Multiplatform.
- iOS then gets its own SwiftUI design. A build setting chooses between the two UIs.
- Gradle stays the build system.

## Principles

- The Android app stays fully working after every step.
- Every module compiles for iOS from the moment it becomes multiplatform, so JVM-only code cannot
  get into shared code.
- Each platform follows its own guidelines. The two apps need not look or behave exactly alike.
- No hacks or undocumented workarounds. Where a platform cannot do what the other does, the options
  are discussed and one is chosen, case by case.
- There is no legacy to keep, so code is changed to the right shape instead of being wrapped.

## Where we start

| Module | State | What stands in the way of KMP |
|---|---|---|
| `:contract` | Multiplatform (phase 1) | Nothing |
| `:backend` | Multiplatform (phase 2) | Nothing |
| `:server` | Kotlin on the JVM | Stays on the JVM |
| `:app` | Android, on Koin (phase 3a) | Room 2, Android resources, WorkManager, DataStore with Tink, `java.time` and `java.text` formatting |

`domain` code already imports nothing from `data`, and neither does `presentation`, which makes the
split into layer modules straightforward.

## Target architecture

### Modules

Gradle modules separate the layers. Inside each, packages separate the features.

| Module | What it holds | Targets |
|---|---|---|
| `:contract` | DTOs, routes, error codes, limits | JVM, iOS |
| `:backend` | The game rules and `LabelBackend` | JVM, iOS |
| `:server` | Ktor server with SQLite | JVM |
| `:shared:core` | Small common utilities | Android, iOS |
| `:shared:domain` | Models, repository interfaces, interactors | Android, iOS |
| `:shared:data` | Repositories, API clients, database, storage | Android, iOS |
| `:shared:presentation` | View models, view state, UI actions and events | Android, iOS |
| `:shared:ui` | Compose Multiplatform screens and the design system | Android, iOS |
| `:shared:app` | Assembles dependency injection, builds the iOS framework | Android, iOS |
| `:androidApp` | Android entry point, build flavors, Android-only integrations | Android |
| `iosApp/` | Xcode project, iOS-only integrations, SwiftUI screens | iOS |

`:server` depends on JVM-only libraries (Netty, Exposed over JDBC, SQLite JDBC, Logback) and runs
only on a computer. iOS never needs it, so it stays a JVM module and uses the JVM build of
`:backend`.

```mermaid
graph TD
    androidApp[":androidApp"] --> sharedApp[":shared:app"]
    iosApp["iosApp (Xcode)"] --> sharedApp
    sharedApp --> ui[":shared:ui"]
    sharedApp --> data[":shared:data"]
    ui --> presentation[":shared:presentation"]
    presentation --> domain[":shared:domain"]
    data --> domain
    data --> contract[":contract"]
    domain --> contract
    backend[":backend"] --> contract
    server[":server"] --> backend
```

`:shared:core` is left out of the diagram: any shared module may use it.

How targets work, and why `:contract` and `:backend` need no Android target, is explained in the
[README](../README.md#multiplatform-modules-and-targets).

### Dependency rules

- `domain` is isolated: it never depends on `data` or `presentation`.
- `data` and `presentation` know nothing about each other. Both depend on `domain`, and
  `:shared:app` connects them.
- `presentation` has no UI types: no Compose and no string or drawable references. It exposes typed
  state, and each UI turns it into text and images. Compose and SwiftUI both build on this boundary.
- `domain` may use `:contract` for limits, error codes and query names.

### Source sets

Gradle modules separate layers, source sets separate platforms: `commonMain` holds almost
everything, `androidMain` and `iosMain` only platform code, `commonTest` the tests that run on every
platform.

### Platform services

What differs per platform (secure storage, notifications, background work, formatting, app
language) is an interface in a shared module with one implementation per platform, injected through
Koin. It is preferred over `expect`/`actual` classes.

### Mock and remote

Android keeps the `mock` and `remote` build flavors. iOS gets the same choice as a build setting.
In both, only a `mock` build contains the backend.

## Technology decisions

| Area | Today | Target | Why |
|---|---|---|---|
| Dependency injection | Hilt, replaced in phase 3a | Koin with its compiler plugin | Multiplatform, checked at compile time, backed by a company, familiar to the team |
| Database | Room 2.8 | Room 3 | Multiplatform, and one migration instead of two |
| UI | Jetpack Compose | Compose Multiplatform, then SwiftUI on iOS | Shared first, native design second |
| View models | Android `ViewModel` | Multiplatform `ViewModel`, shared by both UIs | SwiftUI reuses everything up to the view models |

Kotlin is 2.5.0, the first version that lists Xcode 27.

Decided in phase 2 for `:backend`:

| Area | Decision | Why |
|---|---|---|
| Cryptography | `cryptography-kotlin` 0.6.0 behind our own `Crypto` interface: PBKDF2-HMAC-SHA256, HMAC-SHA256, SHA-256, random bytes | There is no official multiplatform crypto library. The JDK provider wraps `javax.crypto`, the Apple provider CommonCrypto. The source was reviewed: no network, file or process code. Replaceable by implementing one interface |
| Signature check | Our own constant-time comparison; the library only computes the HMAC | The library's verify is not constant-time on the JVM |
| File access | `kotlinx-io` behind `SnapshotStorage` | Official, no `expect`/`actual` needed |
| Android | `minSdk` 26 (PR on its own) | `PBKDF2WithHmacSHA256` exists from API 26, so the SHA-1 fallback was removed |
| Dispatcher | `Dispatchers.Default.limitedParallelism(1)` for snapshot writes, injectable | `Dispatchers.IO` is not accessible from `commonMain` |

The stored password hashes and tokens keep their format, which known-answer tests check.

Decided in phase 3a for dependency injection:

| Area | Decision | Why |
|---|---|---|
| Compiler plugin | Koin compiler plugin 1.3.0-Beta1, the first that supports Kotlin 2.5.0 | Replaces Hilt's compile-time checks |
| Entry point | Koin starts with the typed `startKoin<LabelManagerGraph>()` on an `@KoinApplication` object | Only this entry point makes the plugin check the graph; a missing dependency, view model or `parametersOf` fails the build |
| Style | The plugin's DSL in a module per feature in `di/`: `single<T>()`, `factory<T>()`, `viewModel<T>()`, `worker<T>()`; anything that needs building through `create(::buildX)` with a private function | Classes stay free of DI annotations apart from `@InjectedParam`, and in 3b each shared module brings its own modules. Lambdas with `get()` are not checked, so they are not used |
| Scopes | Hilt's `@Singleton` became `single`; the unscoped `AlertNotifier` alias became a `bind` on the `SystemAlertNotifier` single; the application scope is qualified with `named<ApplicationScope>()` | The same lifetimes as before |
| View model parameters | `@InjectedParam` in the view model, `koinViewModel<T> { parametersOf(...) }` on the screen, from the multiplatform `koin-compose-viewmodel` | Replaces assisted factories. Parameters are matched by type, so a view model takes at most one of each type: `CreateListingViewModel` takes one `CreateListingArgs` instead of two ids |
| Workers | `worker<T>()` and `KoinWorkerFactory` in the on-demand WorkManager configuration | Workers keep their dependencies injected |
| Tests | Robolectric tests run on a plain `Application` (`robolectric.properties`) | The app class starts the global Koin graph, which works once per process; no test needs it |

Decided when their step is planned: secure storage
(Android Keystore and iOS Keychain), Swift interop (Swift export or a third-party tool) and
navigation in SwiftUI.

## iOS UI

1. **Shared UI.** The iOS app shows the Compose Multiplatform screens.
2. **SwiftUI.** Screens are rewritten in SwiftUI with an iOS design. A build setting selects the UI.
   While the rewrite is in progress, the SwiftUI build shows the Compose version of every screen not
   yet rewritten, embedded in the officially supported way, so the app stays complete after every
   step.

## Phases

Each phase is planned in detail before it starts and is delivered in small steps. The steps of a
phase are separate logical commits, so each can be reviewed on its own.

| Phase | Content | Done when |
|---|---|---|
| 0. Foundation | Tag of the native state, this plan, Kotlin 2.5.0, `build-logic`, `:shared:core` as the iOS toolchain spike, iOS job in CI | A shared function runs in the iOS simulator |
| 1. Contract | `:contract` becomes multiplatform | Its tests pass on JVM and iOS |
| 2. Backend | `:backend` becomes multiplatform | Its tests pass on JVM and iOS; `:server` behaves as before |
| 3a. Dependency injection | Hilt is replaced with Koin, still Android only | The app behaves as before |
| 3b. Domain and data | The other `:shared` modules and `:androidApp` appear; Ktor, Room 3, DataStore and paging move | The Android app runs on shared data |
| 3c. Presentation | View models move; platform services get interfaces | No Android types in shared logic |
| 3d. UI | Resources, design system, navigation and screens move to Compose Multiplatform | The Android app runs on the shared UI |
| 4a. iOS app | Xcode project with the shared UI in `mock` mode | The game can be played on iOS |
| 4b. iOS services | Secure storage, alerts, background work, language | Platform services work |
| 4c. iOS parity | `remote` mode, accessibility, parity check | Features match Android |
| 5a. SwiftUI foundation | Interop, theme, components, navigation, UI switch | Both UIs can be built |
| 5b. Auth | Welcome, sign in, sign up | Screens are SwiftUI |
| 5c. Label | Roster, artist, label | Screens are SwiftUI |
| 5d. Market | Market, listings, deals | Screens are SwiftUI |
| 5e. Social | Favorites, activity, rating | Screens are SwiftUI |
| 5f. Finish | Profile, polish, final parity check | No Compose screen is left in the SwiftUI build |

## Testing

- Unit tests move with their code into `commonTest`, so they run on Android or JVM and on iOS.
- The Android screenshot tests guard the UI move. Moving fonts and resources may shift pixels, so
  changed references are reviewed one by one before they are recorded again.
- The server tests stay as they are and show that the backend move changed no behaviour.

## Known platform differences

| Topic | On iOS |
|---|---|
| Background checks | The system decides when they run; an interval of 15 minutes cannot be promised |
| Notification channels | They do not exist |
| App language | Normally chosen in the iOS Settings app |
| Swift interop | Swift export is still in Alpha; decided in phase 5a |

Passwords keep their stored format on every platform.
