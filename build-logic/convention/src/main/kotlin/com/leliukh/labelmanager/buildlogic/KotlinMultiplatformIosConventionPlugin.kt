package com.leliukh.labelmanager.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A Kotlin Multiplatform module with the iOS targets, `kotlin.test` for the common tests and the
 * common test output.
 *
 * The targets are devices and Apple Silicon simulators; simulators on Intel are not supported.
 * Other targets, such as the JVM or Android, are added on top of it.
 */
class KotlinMultiplatformIosConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "org.jetbrains.kotlin.multiplatform")
            apply<TestLoggingConventionPlugin>()
            tasks.named(TEST_ALL) { dependsOn("iosSimulatorArm64Test") }

            extensions.configure<KotlinMultiplatformExtension> {
                iosArm64()
                iosSimulatorArm64()
            }
            dependencies {
                add("commonTestImplementation", "org.jetbrains.kotlin:kotlin-test")
            }
        }
    }
}
