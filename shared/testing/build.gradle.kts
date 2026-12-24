plugins {
    alias(libs.plugins.labelmanager.kotlin.multiplatform.android.ios)
}

kotlin {
    explicitApi()

    sourceSets {
        commonMain.dependencies {
            api(project(":shared:domain"))
            implementation(project(":contract"))
            implementation(libs.androidx.paging.testing)
        }
    }
}
