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
| `labelmanager.kotlin.jvm` | Kotlin on the JVM with Java 17, and the test output | `:contract`, `:backend`, `:server` |
| `labelmanager.kotlin.multiplatform.ios` | The iOS targets (device and Apple Silicon simulator), `kotlin.test`, and the test output | All users of the plugin below |
| `labelmanager.kotlin.multiplatform.android.ios` | The above plus an Android library target with host tests | `:shared:core` |
| `labelmanager.test.logging` | Every test and a summary per test task | `:app`, and all users of the plugins above |

Every module gets a `testAll` task for its unit tests, so `./gradlew testAll` runs them all and
prints one table by test task. A new kind of test task has to be added to `testAll` in the plugin or
module that creates it.

`:contract` and `:backend` are JVM modules for now. When they become multiplatform (phases 1 and 2
of the [migration](../docs/kmp-migration.md)), they switch to `labelmanager.kotlin.multiplatform.ios`
with a JVM target, and only `:server` keeps the JVM plugin.

## When to add to it

Add a plugin when two or more modules need the same setup. Setup that only one module needs stays
in that module's build file. Versions stay in `gradle/libs.versions.toml`, which this build reads
too.
