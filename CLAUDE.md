# Label Manager

See [README.md](README.md) for the project overview and [docs/backend.md](docs/backend.md) for the API.
The project is moving to Kotlin Multiplatform: see [docs/kmp-migration.md](docs/kmp-migration.md).

## Working process
1. **Analyse first.** Every feature starts with an analysis of the affected code and an
   implementation plan. Nothing is implemented before the plan is confirmed.
2. **Resolve open questions up front.** Gaps, ambiguities and decisions are listed and discussed
   before implementation starts.
3. **Small, reviewable steps.** The plan is split into meaningful but not huge steps, each easy
   to review on its own. After each step, wait for confirmation before moving to the next one.
   Leave a step's changes uncommitted (new files added to git) so they can be reviewed as a diff
   in Android Studio; commit only after the step is approved.
4. **No silent changes.** An issue or improvement found along the way is proposed, not applied.
   Decide together whether it is fixed in the current work or in a separate ticket/PR.
5. **One concern per PR.** Unrelated fixes go to their own branch and PR, not into a feature PR.
6. **Backlog.** Agreed follow-ups kept out of the current work go to [docs/backlog.md](docs/backlog.md).

## Conventions
- A feature touches every layer it needs: DTOs and routes in `:contract`, services and endpoints
  in `:backend`, storage in `:server` (Exposed/SQLite) and the in-memory snapshot, the OpenAPI spec
  and `docs/`, and a slice with tests per layer: `domain` in `:shared:domain`, `data` in `:shared:data`,
  view models and their state in `:shared:presentation`, screens and navigation in `:shared:ui`,
  the shared dependency graph in `:shared:app`, Android integrations (activity, notifications,
  workers) in `:androidApp`, iOS integrations in `iosMain` of `:shared:app` and the Xcode project in
  `iosApp/`.
- UI: follow the design system in `core/design_system` of `:shared:ui`; every new state gets a
  `@Preview`, and screenshot references are re-recorded with
  `./gradlew :androidApp:recordRoborazziMockDebug`.
- A new route is added to `navigationSavedState`; every platform saves the back stack through it, and
  `NavigationSavedStateTest` fails for a route missing there.
- Platform code: a simple function is an `expect`/`actual` pair; a class with dependencies and
  behaviour is an interface with one implementation per platform, bound by Koin. `commonMain` uses no
  Android or Java API: the Android build accepts them there, only the iOS build rejects them.
- Koin: a new module goes into `sharedAppModule` or a platform module, and each platform's entry
  point (`LabelManagerGraph`, `IosGraph`) is checked by the compiler plugin. The plugin does not
  check qualifiers: a qualified binding gets a test that resolves it. A test that loads part of the
  graph uses `Koin().loadModules(...)`: the plugin takes any source with Koin's application builders
  for an entry point and checks the whole graph there.
- An Objective-C class, such as `UNUserNotificationCenter`, is not bound in Koin: definitions are found by
  their Kotlin class. The function that builds the dependent class gets it from iOS.
- iOS can start the app in the background before the first unlock of the device, when neither the
  Keychain nor files can be read. Work at the start waits for the session, which waits for the unlock,
  before it reads anything else. Unreadable is never taken for empty: that would sign the user out or
  replace their data.
- Storage failures are recognised with `isStorageFailure()`, never by catching one `IOException`
  class: on iOS DataStore, okio and `kotlinx-io` each have their own.
- Comments: no explanatory `//` comments inside methods. What needs explaining goes into the KDoc of
  the method or class.
- Test names in backticks: only letters, digits, spaces, hyphens and apostrophes. Kotlin/Native rejects
  commas and most other punctuation, so such a name breaks the iOS tests while Android stays green.
- Strings are localised in English, Russian, German, Spanish and French, as Compose resources in
  `shared/ui/src/commonMain/composeResources`. Placeholders are positional (`%1$s`, `%1$d`) and an
  apostrophe is written plainly, without `\'`: Compose resources handle neither a plain `%d` nor
  `\'`.
- The texts of notifications come from `alertText` in `:shared:ui`, for both platforms. On iOS, reading a
  Compose resource outside the UI (`getString`) happens on the main thread.
- Checks before a PR: `./gradlew testAll :androidApp:verifyRoborazziMockDebug --continue`, and on a
  Mac the iOS app builds and starts in the simulator.
