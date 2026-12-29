# build-logic

Gradle build setup shared by the modules, written as convention plugins.

## Why a separate build

Several modules need the same setup: the Java version, the compiler target, the test output, and
with Kotlin Multiplatform the list of platforms. Without a shared place it is either copied into
every `build.gradle.kts`, where the copies drift apart, or put into `subprojects { }` in the root
script, which configures modules from outside, so reading a module's build file no longer tells how
it is built. Gradle discourages that.

A convention plugin keeps a piece of setup in one place, and each module asks for it by name:

```kotlin
plugins {
    alias(libs.plugins.labelmanager.kotlin.jvm)
}
```

The plugins live in their own *included build* (`includeBuild("build-logic")` in the root
`settings.gradle.kts`) rather than in `buildSrc`: a change to `buildSrc` invalidates the whole
build, while a change here only affects the modules that use what changed.

It is not a module of the app: none of its code ends up in the app or the server.

## Plugins

| Plugin | What it sets up | Used by |
|---|---|---|
| `labelmanager.kotlin.jvm` | Kotlin on the JVM with Java 17, and the test output | `:backend`, `:server` |
| `labelmanager.kotlin.multiplatform.ios` | The iOS targets (device and Apple Silicon simulator), `kotlin.test`, and the test output | All users of the two plugins below |
| `labelmanager.kotlin.multiplatform.jvm.ios` | `multiplatform.ios` plus a JVM target with Java 17 | `:contract` |
| `labelmanager.kotlin.multiplatform.android.ios` | `multiplatform.ios` plus an Android library target with host tests, which see Android resources and the merged manifest so Robolectric can start activities | `:shared:core`, `:shared:domain`, `:shared:data`, `:shared:presentation`, `:shared:testing`, `:shared:ui` |
| `labelmanager.test.logging` | Every test and a summary per test task | `:androidApp`, and all users of the plugins above |

Every module gets a `testAll` task for its unit tests, so `./gradlew testAll` runs them all and
prints one table by test task. A new kind of test task has to be added to `testAll` in the plugin or
module that creates it.

### Modules for the server and the apps

`labelmanager.kotlin.multiplatform.jvm.ios` is for code that the server and both apps use and that
needs no Android SDK:

```kotlin
plugins {
    alias(libs.plugins.labelmanager.kotlin.multiplatform.jvm.ios)
}

kotlin {
    sourceSets {
        commonMain.dependencies { }
    }
}
```

- Code goes to `src/commonMain`, tests with `kotlin.test` to `src/commonTest`. They run on both
  platforms, with `jvmTest` and `iosSimulatorArm64Test`, and `testAll` runs the two.
- The server and the Android app both use the JVM build, so there is no Android target; see
  [Multiplatform modules and targets](../README.md#multiplatform-modules-and-targets).
- Kotlin/Native is stricter about test names than the JVM: a name in backticks may not contain a
  comma, for example.

`:backend` moves to this plugin in phase 2 of the [migration](../docs/kmp-migration.md), and then
only `:server` keeps the JVM one.

## When to add to it

Add a plugin when two or more modules need the same setup. Setup that only one module needs stays
in that module's build file. Versions stay in `gradle/libs.versions.toml`, which this build reads
too.
