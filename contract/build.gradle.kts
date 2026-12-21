plugins {
    alias(libs.plugins.labelmanager.kotlin.multiplatform.jvm.ios)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    explicitApi()

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
            api(libs.kotlinx.datetime)
        }
    }
}
