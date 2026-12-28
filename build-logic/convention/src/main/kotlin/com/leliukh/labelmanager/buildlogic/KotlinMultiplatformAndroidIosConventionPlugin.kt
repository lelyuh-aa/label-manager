package com.leliukh.labelmanager.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A shared library of the apps: [KotlinMultiplatformIosConventionPlugin] plus an Android target with
 * unit tests on the host. The host tests see the Android resources and merged manifest, as the app's
 * unit tests do, so Robolectric can start activities such as the one Compose UI tests run in.
 *
 * The namespace follows the module path, so `:shared:core` gets
 * `com.leliukh.labelmanager.shared.core`.
 */
class KotlinMultiplatformAndroidIosConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            apply<KotlinMultiplatformIosConventionPlugin>()
            apply(plugin = "com.android.kotlin.multiplatform.library")
            tasks.named(TEST_ALL) { dependsOn("testAndroidHostTest") }

            val versions = extensions.getByType<VersionCatalogsExtension>().named("libs")
            fun version(name: String) =
                versions.findVersion(name).get().requiredVersion.toInt()

            extensions.configure<KotlinMultiplatformExtension> {
                targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
                    namespace = "com.leliukh.labelmanager" + path.replace(':', '.')
                    compileSdk {
                        version = release(version("androidCompileSdk")) {
                            minorApiLevel = version("androidCompileSdkMinor")
                        }
                    }
                    minSdk = version("androidMinSdk")
                    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
                    withHostTest {
                        isIncludeAndroidResources = true
                    }
                }
            }
        }
    }
}
