plugins {
    alias(libs.plugins.labelmanager.kotlin.multiplatform.android.ios)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    explicitApi()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":backend"))
            implementation(project(":shared:core"))
            implementation(project(":shared:data"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.mock)
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
            implementation(libs.koin.core.annotations)
        }
        commonTest.dependencies {
            implementation(project(":contract"))
            implementation(project(":shared:testing"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.logging)
        }
    }
}
