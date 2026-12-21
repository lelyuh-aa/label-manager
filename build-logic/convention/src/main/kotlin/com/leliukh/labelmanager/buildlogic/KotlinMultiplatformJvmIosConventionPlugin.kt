package com.leliukh.labelmanager.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A module for both the server and the apps: [KotlinMultiplatformIosConventionPlugin] plus a JVM
 * target with Java 17 bytecode.
 *
 * The JVM build serves the server and Android alike, so there is no Android target.
 */
class KotlinMultiplatformJvmIosConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) {
        with(target) {
            apply<KotlinMultiplatformIosConventionPlugin>()
            tasks.named(TEST_ALL) { dependsOn("jvmTest") }

            extensions.configure<KotlinMultiplatformExtension> {
                jvm {
                    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
                }
            }
        }
    }
}
