plugins {
    alias(libs.plugins.labelmanager.kotlin.multiplatform.android.ios)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    explicitApi()

    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.paging.common)
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            implementation(project(":contract"))
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
            implementation(libs.koin.core.annotations)
        }
        commonTest.dependencies {
            implementation(project(":shared:testing"))
            implementation(project(":contract"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
