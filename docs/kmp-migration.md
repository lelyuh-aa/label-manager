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
| `:shared:core` | Multiplatform (phase 0); `AppInfo` since phase 3c | Nothing |
| `:shared:domain` | Multiplatform (phase 3b) | Nothing |
| `:shared:data` | Multiplatform (phase 3b); iOS storage with the session in the Keychain since phase 4a | Nothing |
| `:shared:presentation` | Multiplatform (phase 3c) | Nothing |
| `:shared:testing` | Multiplatform (phase 3b), for tests only | Nothing |
| `:shared:ui` | Multiplatform (phase 3d): screens, navigation, design system, resources; the root screen since phase 4a | Nothing |
| `:shared:mock` | Multiplatform (phase 4a): the in-process backend of `mock` mode | Nothing |
| `:shared:app` | Multiplatform (phase 4a): the dependency graph, the background subscriptions, the iOS entry point and framework; the notifications and the background task of iOS since phase 4b | Nothing |
| `:androidApp` | Android: entry point, flavors, splash screen, notifications, workers | Nothing, it stays the Android app |
| `iosApp/` | Xcode project (phase 4a): the shared UI in `mock` mode; alerts and background work since phase 4b | `remote` mode (phase 4c) |

`presentation` imports nothing from `data`, and `:shared:data` keeps everything `internal` apart from
what the app assembles, so the compiler holds that boundary. `:shared:presentation` exposes its view
models and their state, and keeps its mappers `internal`.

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
| `:shared:mock` | The in-process backend of `mock` mode: the Ktor engine, activity signals, the snapshot file | Android, iOS |
| `:shared:presentation` | View models, view state, UI actions and events | Android, iOS |
| `:shared:ui` | Compose Multiplatform screens and the design system | Android, iOS |
| `:shared:app` | Assembles dependency injection and the background subscriptions, builds the iOS framework | Android, iOS |
| `:shared:testing` | Fakes and fixtures for the tests of every layer; never part of an app | Android, iOS |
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
    sharedApp -- iOS --> mock[":shared:mock"]
    androidApp -- mock flavor --> mock
    mock --> data
    mock --> backend[":backend"]
    ui --> presentation[":shared:presentation"]
    presentation --> domain[":shared:domain"]
    data --> domain
    data --> contract[":contract"]
    domain --> contract
    backend --> contract
    server[":server"] --> backend
```

`:shared:core` is left out of the diagram, because any shared module may use it, and so is
`:shared:testing`, because only tests do.

A module appears when it has something to hold.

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
In both, only a `mock` build contains the backend: it comes from `:shared:mock`, which only the
`mock` flavor and, until the setting arrives with `remote` mode in phase 4c, the iOS app depend on.

## Technology decisions

| Area | Today | Target | Why |
|---|---|---|---|
| Dependency injection | Hilt, replaced in phase 3a | Koin with its compiler plugin | Multiplatform, checked at compile time, backed by a company, familiar to the team |
| Database | Room 2.8, replaced in phase 3b | Room 3 | Multiplatform, and one migration instead of two |
| UI | Jetpack Compose | Compose Multiplatform, then SwiftUI on iOS | Shared first, native design second |
| View models | Android `ViewModel` | Multiplatform `ViewModel`, shared by both UIs | SwiftUI reuses everything up to the view models |

Kotlin is 2.5.0, the first version that lists Xcode 27.

Multiplatform libraries come from Google's AndroidX artifacts (`androidx.*`) first. A JetBrains
artifact (`org.jetbrains.*`, e.g. the Compose Multiplatform UI for iOS) is used only where Google
publishes nothing for a target. Neither covers everything: Compose UI for iOS comes only from
JetBrains, and `navigation3-runtime` only from Google, so the two are mixed by this rule.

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
| Entry point | Koin starts with the typed `startKoin<LabelManagerGraph>()` on an `@KoinApplication` object | Only this entry point makes the plugin check the graph; a missing dependency or view model and a wrong type in `parametersOf` fail the build. A `parametersOf` left out entirely is not caught and crashes when the screen opens |
| Style | The plugin's DSL in a module per feature in `di/`: `single<T>()`, `factory<T>()`, `viewModel<T>()`, `worker<T>()`; anything that needs building through `create(::buildX)` with a private function | Classes stay free of DI annotations apart from `@InjectedParam`, and in 3b each shared module brings its own modules. Lambdas with `get()` are not checked, so they are not used |
| Scopes | Hilt's `@Singleton` became `single`; the unscoped `AlertNotifier` alias became a `bind` on the `SystemAlertNotifier` single; the application scope is qualified with `named<ApplicationScope>()` | The same lifetimes as before |
| View model parameters | `@InjectedParam` in the view model, `koinViewModel<T> { parametersOf(...) }` on the screen, from the multiplatform `koin-compose-viewmodel` | Replaces assisted factories. Parameters are matched by type, so a view model takes at most one of each type: `CreateListingViewModel` takes one `CreateListingArgs` instead of two ids |
| Workers | `worker<T>()` and `KoinWorkerFactory` in the on-demand WorkManager configuration | Workers keep their dependencies injected |
| Tests | Robolectric tests run on a plain `Application` (`robolectric.properties`) | The app class starts the global Koin graph, which works once per process; no test needs it |

Decided in phase 3b for domain and data:

| Area | Decision | Why |
|---|---|---|
| Modules | Only `:shared:domain`, `:shared:data` and `:shared:testing` are new; `:app` became `:androidApp` | Empty modules hold nothing |
| Packages | Unchanged when code moves | WorkManager stores worker class names, and Room's schema folders follow the package |
| Database | Room 3 in `commonMain`; the files, their names and their schemas stay | Room's identity hash is the same, so existing files open without a migration |
| SQLite driver | `BundledSQLiteDriver` behind `bundledDatabaseBuilder` | The recommendation for multiplatform: the same SQLite everywhere. It adds about 1.2 MB per ABI to Android. Host tests load it from `sqlite-bundled-jvm` |
| Preferences | DataStore Preferences in `commonMain`; `SharedPreferencesMigration` takes over the old files on Android, one way | One implementation for every platform |
| Preference failures | A file that cannot be read gives the defaults, and a change that cannot be written is skipped; `dataOrEmpty`, `editOrSkip` | Small preferences must never crash the app, as with `SharedPreferences` before |
| Paging | AndroidX Paging in `commonMain`, `PagingData` in `domain` | Supports iOS officially, so the existing code stays |
| Session | `SessionRepositoryImpl` in `commonMain`; its encrypted file, with Tink and the Android Keystore, in `androidMain` | The secure storage of iOS was decided in phase 4a: the Keychain |
| Workers | In `:androidApp`, under the names they had | Android classes, not part of the data layer |
| Koin modules | Per feature and module: `*DomainModule` and `*DataModule` in common code, `*StorageModule` in `androidMain` for what needs a `Context`, `*Module` in `:androidApp` | Each platform adds its own storage to the same graph |
| API client logging | `ApiLogging` comes from the app, which has the logger and knows the build type | `android.util.Log` and `BuildConfig` cannot be in common code |
| Explicit API mode | On. `:shared:data` is `internal` apart from its Koin modules, what the app's flavors use, Room's types (Room generates public code from them) and what the mock flavor's end-to-end tests call | `:androidApp` cannot reach repositories, API clients or mappers |
| Shared test code | Fakes and fixtures in `:shared:testing`, in its `commonMain` | A module's `commonTest` cannot be used by another module, and the tests of all layers need them |

Decided in phase 3c for presentation:

| Area | Decision | Why |
|---|---|---|
| Module | `:shared:presentation` holds the view models, their state, actions and events, VOs and mappers, in the packages they had; the Compose screens stay in `:androidApp` until phase 3d | Both UIs, Compose and SwiftUI, build on the same view models |
| View model library | Google's `androidx.lifecycle` `ViewModel` and `SavedStateHandle`, which are multiplatform | See the rule for libraries above |
| Text in state | None. Failures are typed (`RequestError`, `BuyError`, `EmailError`, …), countries are codes, percentages numbers, and the deal-done moment is a `DealDoneVO`; each UI words and formats them and wraps them in its own routes | String resources, locale formatting and navigation belong to the UI, and a typed state survives configuration changes |
| Platform logic | An interface with one implementation per platform, bound by Koin: `TextCollation` for sorting and searching names (`Collator` on Android, Foundation on iOS), `AppInfo` in `:shared:core` for the version | The pattern for every later platform service |
| Saved state | Enums are stored in `SavedStateHandle` by name, under new keys, and an unknown name reads as the default | Only Android's saved state accepts enums |
| Shared mutable state | No plain mutable maps filled inside `PagingData.map`. Favorites are removed by artist id through the interactor; the market still needs the loaded listings to star an artist, and keeps them in a `StateFlow` changed only with `update` | The map ran on Main only by Paging's internals, not by a documented contract. The market's listings are kept across searches, because old rows stay on screen until new ones arrive |
| Koin modules | A `*PresentationModule` per feature in common code; `textPlatformModule` per platform; `*Module` in `:androidApp` only for Android classes (notifications, workers) | The same pattern as the other layers |
| Explicit API mode | On. Public: view models, state, actions, events, VOs, error types, the Koin modules and the interfaces the app binds. Internal: mappers and helpers only the view models use | Neither UI reaches domain-to-VO mapping |
| Tests | In `commonTest` on `kotlin.test`; the platform implementations of `TextCollation` are tested on their platform | They run on Android and iOS |

Decided in phase 3d for the UI:

| Area | Decision | Why |
|---|---|---|
| Module | `:shared:ui` holds the screens, navigation, design system, formatting and resources, in the packages they had | Screenshot references keep their names, and the move is reviewable as moves |
| UI library | Compose Multiplatform 1.13.0 with its Material 3 (built on Google's Material 3 1.5.0, stable); Navigation 3 with JetBrains `navigation3-ui` 1.2.0 on Google's `navigation3-runtime`; Google's `navigationevent`, `lifecycle` and `paging-compose` | See the rule for libraries above |
| Resources | Compose resources for strings (five languages), fonts, the logo and the font licence. `:androidApp` keeps only Android-only texts: the app name and the notification channels; the notification texts moved to the shared resources in phase 4b | One copy of every text for both platforms |
| Platform code | A simple function is an `expect`/`actual` pair (dates, times, relative time, country and language names, the system-gesture modifier); a class with dependencies and behaviour is an interface bound by Koin (`AppLanguageSettings` in `:shared:presentation`, `languagePlatformModule` per platform). Money, percentages and flags are plain common Kotlin | Refines the rule of phase 3c; functions called from composables and previews cannot wait for Koin |
| Locale | Compose resources read the process default locale, not the Android configuration. Notifications read the texts they share with the Activity feed from the same resources, so `AlertNotifier.notify()` is `suspend` | One copy of those texts; the default locale follows the per-app language |
| Navigation | The back stack is saved with `navigationSavedState`, a `SavedStateConfiguration` that registers every route. `NavigationSavedStateTest` finds all routes with ClassGraph and checks the list. Back in Home goes through `NavigationBackHandler`. Android passes its notification permission request into `AppNavigation` | Outside Android a back stack cannot be saved otherwise, and the same list serves Android, where a missing route would crash on the first save |
| Previews and screenshots | `@Preview` from Compose Multiplatform in common code. The screenshot tests use `LocalePreviewTester`, which also sets a preview's locale as the default locale | Roborazzi applies a preview's locale to the Android configuration only |
| Tests | Compose UI tests in `androidHostTest` of `:shared:ui` on Robolectric; host tests of all shared modules include Android resources. Formatting tests run in `commonTest` where they are pure, and on each platform for its own implementation | Robolectric needs the merged manifest to start the activity of a UI test |
| Explicit API mode | On. Public: `AppTheme`, `AppThemeWrapper.colors` with its color types, `AppNavigation`, `formatMoney` for notifications, and `Res`. Everything else is internal. Since phase 4b the apps use only `AppRoot` and `alertText`; the rest, `Res` included, is internal | The apps reach the UI only through its entry points |

Decided in phase 4a for the iOS app:

| Area | Decision | Why |
|---|---|---|
| Mock backend | `:shared:mock` holds the Ktor engine, the activity signals and their Koin modules, in the packages they had; each platform provides the snapshot file. Android's `mock` flavor and the iOS app depend on it, so the `remote` build contains no backend | iOS runs the same in-process backend, and flavors do not exist in multiplatform libraries |
| Dependency graph | `:shared:app` assembles `sharedAppModule` (domain, data and presentation of every feature, the application scope, `AppSubscriptions`) and one platform module each (`androidPlatformModule`, `iosPlatformModule`) of storage and platform services. Each platform has its own entry point, `LabelManagerGraph` in `:androidApp` and `IosGraph` in `:shared:app`, which adds what only that app has: app info, API logging, alerts, background work and the backend | The Koin compiler plugin follows `includes` across Gradle modules and checks each platform's whole graph at build time; one common entry point could only take the platform modules as a parameter, which the plugin cannot check |
| Koin compiler plugin | Qualifiers are not checked, so the qualified application scope is resolved by a test at runtime. Tests that load part of the graph use a plain `Koin().loadModules(…)`: the plugin takes every source that uses Koin's application builders for an entry point and checks it as a whole graph | Found while building the graph; both are limits of the plugin |
| Background subscriptions | `AppSubscriptions` in `:shared:app` follows the session for favorites and alerts and listens for new events; each platform starts it once after the graph | The same work on every platform, started where the app starts |
| Root screen | `AppRoot` in `:shared:ui`: the chosen theme, `StartupPlaceholder` while the session is read, the horizontal insets and the navigation. The platform styles what lies outside the window through `onThemeApplied(themeMode, isDark)`: Android its system bars, iOS the window's interface style, which the status bar follows. `AppNavigation`, `AppTheme` and the colors became internal, so the apps reach the UI only through `AppRoot`, and Android's notifications through `formatMoney` and `Res` | A callback is enough where the platform code is at the top; `expect`/`actual` would have needed the activity or view controller in shared code |
| Compose in `:shared:app` | The Compose plugins are applied to `:shared:app`; the UI itself stays in `:shared:ui` | The module that builds the framework packs the Compose resources of its dependencies into the app, and shows `AppRoot` in a `ComposeUIViewController` |
| Session on iOS | One generic password item of the Keychain, readable after the first unlock and never restored onto another device. It is a DataStore `Storage` over a `SecureItem`, so `SessionRepositoryImpl` is the same on both platforms; the storage brings its own single-process coordinator | The Keychain is the iOS place for secrets, and it keeps items small rather than encrypted files. DataStore's own coordinator factory is restricted to the AndroidX libraries |
| Reinstall on iOS | Keychain items survive the app's deletion; the first access after an installation deletes the session, with a marker (in `NSUserDefaults` at first, a file since phase 4b). The check runs on that access, so a Keychain failure is a storage failure, not a failed start. The item is read before it is deleted: before the first unlock the marker may look missing, and the refused read keeps the session | A reinstalled app starts signed out, as on Android |
| Files on iOS | Application Support: `databases/`, `datastore/`, and `mock-backend/` excluded from backup, as Android's no-backup folder | Files the app makes and the user never sees |
| Storage failures | `Throwable.isStorageFailure()`, an `expect`/`actual` pair: any `java.io.IOException` on Android; DataStore's, okio's and `kotlinx-io`'s `IOException` on iOS | On iOS these are three unrelated classes, so catching one of them let unreadable preferences crash the app |
| Alerts and background sync on iOS | No-op implementations until phase 4b, which replaced them (see below); every event is still in the Activity feed, and pending favorite changes go with the next sync the app makes | They need notification permission and `BGTaskScheduler`, which are phase 4b |
| Kotlin entry points | `startLabelManager()` and `MainViewController()`, without `@Throws`: nothing in them is an expected failure. An uncaught Kotlin exception is written with its stack trace to the system log, and the app still ends | A bug is not hidden, and the Kotlin stack trace is where Xcode and Console show it |
| Xcode project | `iosApp/` after the official Kotlin Multiplatform template: a SwiftUI app, the static `SharedApp` framework built by `embedAndSignAppleFrameworkForXcode` in a build phase. Swift interop is through the Objective-C headers of the framework | The recommended direct integration; Swift export is still Alpha and is decided in phase 5a |
| iOS app identity | `mock` mode with the bundle id `com.leliukh.labelmanager.mock`, iOS 17 and later, iPhone only until the layouts for wide screens, the five languages in `CFBundleLocalizations`, and the version with the `-mock` suffix in a key of its own | iOS versions are numbers only; Settings offers a language only for declared localizations |

Decided in phase 4b for the iOS services:

| Area | Decision | Why |
|---|---|---|
| Start before the first unlock | After a restart iOS can start the app before the device was unlocked once, when neither the Keychain nor the app's files can be read. `SessionRepositoryImpl` then waits and tries again once per second, one attempt for all readers, and everything that needs the session waits with it: the subscriptions, the start screen and the chosen theme. Only the Keychain's "not unlocked yet" (`SecureItemLockedException`) is waited for; other failures are reported as before | Not known is not the same as signed out. Before, the refused read ended the app, and the start screen would have stayed on Welcome. `isProtectedDataAvailable` does not help: it is also false whenever an unlocked-once phone is locked again, when background work should run |
| Marker of the installation | A small file in Application Support instead of a flag in `NSUserDefaults` | A missing marker means "new installation" and deletes the session. `NSUserDefaults` answers "not set" also when it cannot be read yet, and may keep that answer after the unlock; the file system is asked anew each time. The file also shows a locked device when there is no session the Keychain could refuse: it is visible, but its content cannot be read |
| Snapshot of the mock backend | Only broken content is discarded. A file that cannot be read fails the request and is read again on the next one; on iOS its folder is prepared on the first access, not while the graph is built | An unreadable file was taken for a broken one, and the next write replaced the game |
| Notification texts | `alertText(event)` in `:shared:ui` words every alert for both platforms; the notifiers only post it. On iOS it is called on the main thread, because Compose resources ask `UIScreen` for the environment outside the UI | One copy of the texts, and the same wording as the Activity feed |
| Notifications on iOS | Local notifications from Kotlin: `SystemAlertNotifier` posts one per event and skips an event still in Notification Center, so a repeated check makes no second sound. `AlertCenter` is the delegate of the notification center. While the app is open, favorites show a banner with sound and sales only sound and go to Notification Center, as Android's two channels do. Permission for alerts, sounds and the number on the icon is asked for on Home | The same behavior as on Android |
| Read events | An event read in the app loses its notification, on both platforms; reading all removes all, and so does signing out. `ActivityInteractor.reads` says what was read and `AlertsInteractor` passes it on. A number that drops to 0 is not taken for "all read": opening an event that was read before can do that for a moment | Old alerts do not stay behind, and Android's dot or number, which counts the visible notifications, follows what was read |
| Number on the icon | On iOS the unread events, as on the Activity tab. It is set with every check, before the background task ends, and stays until the first check of a start. On Android the launcher decides, so `showUnreadCount` does nothing there | It is as up to date as the alerts, because the same check makes both. Android has no general function for it, and some launchers add up the numbers of all notifications |
| Tap on a notification | `AlertCenter` passes a tap on a favorite to `OpenedAlerts`, where it waits until the UI collects it; `MainViewController` hands it to `EntryViewModel.openAlert`, which Android calls as well. A tap on a sale only opens the app | iOS reports the tap that started the app before there is a UI |
| Background work on iOS | One `BGAppRefreshTask`, `<bundle id>.refresh`, runs `BackgroundCheck` in `:shared:app`: it sends waiting favorite changes, then announces new events, which are Android's two workers. One part runs although the other failed, and the task is finished exactly once, also when iOS ends it early; what was not done waits for the next run. It is requested whenever the app leaves the screen and whenever it runs, so `FavoritesSyncScheduler` has nothing to do on iOS | iOS gives an app one refresh task. The logic is common code, so it is tested on every platform, and `BackgroundTask` only connects it to iOS |
| Language of the texts on iOS | At the start `alignTextsWithAppLanguage()` puts the language iOS chose for the app (`NSBundle.preferredLocalizations`) first in the list of languages this process sees, in the in-memory domain of `NSUserDefaults` that launch arguments use. It does nothing when that language already is the first | iOS takes the first of the user's languages the app has, and English only when it has none. Compose resources look only at the first language of the list, so with Italian before German the texts were English and the dates German. They have no setting for it. Storing the list, as the Compose documentation does for a language switch inside an app, would replace the user's choice in Settings |
| Language row in Settings | `UIPrefersShowingLanguageSettings` in `Info.plist` | It asks iOS to offer the language of the app also on a phone with a single language |
| Start of the Kotlin part | In `application(_:didFinishLaunchingWithOptions:)` of an `AppDelegate`, no longer in the initializer of the SwiftUI app | iOS may run the initializer ahead of time to prepare an app that was not opened. Notifications and background tasks have to be registered at this point, too |

Decided when their step is planned: Swift interop (Swift export or a third-party tool) and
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
| 3b. Domain and data | `:shared:domain`, `:shared:data` and `:androidApp` appear; Ktor, Room 3, DataStore and paging move | The Android app runs on shared data |
| 3c. Presentation | `:shared:presentation` appears: view models move; platform services get interfaces | No Android types in shared logic |
| 3d. UI | `:shared:ui` appears: resources, design system, navigation and screens move to Compose Multiplatform | The Android app runs on the shared UI |
| 4a. iOS app | `:shared:app`, `:shared:mock`, iOS storage with the session in the Keychain, and the Xcode project with the shared UI in `mock` mode | The game can be played on iOS |
| 4b. iOS services | Alerts, background work, language | Platform services work |
| 4c. iOS parity | `remote` mode, sending waiting favorite changes again while the app is open, accessibility, parity check | Features match Android |
| 5a. SwiftUI foundation | Interop, theme, components, navigation, UI switch | Both UIs can be built |
| 5b. Auth | Welcome, sign in, sign up | Screens are SwiftUI |
| 5c. Label | Roster, artist, label | Screens are SwiftUI |
| 5d. Market | Market, listings, deals | Screens are SwiftUI |
| 5e. Social | Favorites, activity, rating | Screens are SwiftUI |
| 5f. Finish | Profile, polish, final parity check | No Compose screen is left in the SwiftUI build |

## Testing

- Unit tests move with their code into `commonTest`, so they run on Android or JVM and on iOS. Tests
  that need Robolectric, a real server or Java streams go to `androidHostTest`.
- The Android screenshot tests guard the UI move. Moving fonts and resources may shift pixels, so
  changed references are reviewed one by one before they are recorded again.
- The server tests stay as they are and show that the backend move changed no behaviour.

### Not yet checked on a real iPhone

There is no iPhone for testing yet, and the simulator cannot show the following. It stays open until it
was checked on a device with a passcode.

| Topic | Why the simulator is not enough |
|---|---|
| The background task | `BGTaskScheduler` does not run tasks in the simulator |
| A start before the first unlock after a restart | The simulator does not lock the Keychain and the app's files |
| The Language button in Profile | It must open the app's page in Settings. The simulator gets the right address and still shows the first screen of Settings |

## Known platform differences

| Topic | On iOS |
|---|---|
| Background checks | One task for favorites and alerts. The system decides when it runs; an interval of 15 minutes cannot be promised. It gets about 30 seconds, and it does not run after the user has closed the app in the app switcher, until the app is opened again |
| Notification channels | They do not exist: iOS has one setting for the whole app. The two switches in Profile work as on Android |
| Number on the icon | iOS shows the number of unread events. On Android the launcher shows a dot or a number for the visible notifications |
| Time on a notification | iOS shows when the notification was posted, not when the event happened; the Activity feed has the time of the event |
| App language | Chosen in the iOS Settings app; Profile opens the app's page there, which offers a language only when the app has more than one localization (declared since phase 4a). `UIPrefersShowingLanguageSettings` asks for it also on a phone with a single language (phase 4b). iOS restarts the app after a change |
| Session after a reinstall | Forgotten on purpose: Keychain items outlive the app, so the first start after an installation deletes it |
| Favorite changes that could not be sent | Android sends them again as soon as there is a network, also while the app is open. iOS gets this while the app is open with `remote` mode in phase 4c: in `mock` mode there is no network that can fail |
| Devices | iPhone only until the layouts for wide screens; Android runs on tablets with the phone layouts |
| Swift interop | Swift export is still in Alpha; decided in phase 5a |

Passwords keep their stored format on every platform.
