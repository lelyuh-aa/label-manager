import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.labelmanager.kotlin.multiplatform.android.ios)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    explicitApi()

    // The framework the Xcode project links. It is static, as Compose Multiplatform recommends, and
    // this module applies the Compose plugin so the resources of :shared:ui go into the app.
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "SharedApp"
            isStatic = true
            binaryOption("bundleId", "com.leliukh.labelmanager.SharedApp")
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared:core"))
            implementation(project(":shared:domain"))
            implementation(project(":shared:data"))
            implementation(project(":shared:presentation"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.jetbrains.compose.runtime)
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
            implementation(libs.koin.core.annotations)
        }
        iosMain.dependencies {
            implementation(project(":shared:ui"))
            implementation(project(":shared:mock"))
            implementation(libs.jetbrains.compose.ui)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.ktor.client.logging)
        }
        commonTest.dependencies {
            implementation(project(":shared:testing"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
