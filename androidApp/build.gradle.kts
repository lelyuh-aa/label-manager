plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.labelmanager.test.logging)
}

val remoteBaseUrl = providers
    .gradleProperty("labelManager.remoteBaseUrl")
    .orElse("http://10.0.2.2:8080/")

android {
    namespace = "com.leliukh.labelmanager"
    compileSdk {
        version = release(libs.versions.androidCompileSdk.get().toInt()) {
            minorApiLevel = libs.versions.androidCompileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.leliukh.labelmanager"
        minSdk = libs.versions.androidMinSdk.get().toInt()
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "backend"
    productFlavors {
        create("mock") {
            dimension = "backend"
            isDefault = true
            applicationIdSuffix = ".mock"
            versionNameSuffix = "-mock"
        }
        create("remote") {
            dimension = "backend"
            buildConfigField("String", "BASE_URL", "\"${remoteBaseUrl.get()}\"")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        generateLocaleConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Dates in previews follow the system zone; a fixed zone keeps screenshots equal on every machine.
        unitTests.all { it.systemProperty("user.timezone", "UTC") }
    }
}

roborazzi {
    outputDir = layout.projectDirectory.dir("screenshots")
    generateComposePreviewRobolectricTests {
        enable = true
        packages = listOf("com.leliukh.labelmanager")
        includePrivatePreviews = true
        robolectricConfig = mapOf(
            "sdk" to "[35]",
            "qualifiers" to "RobolectricDeviceQualifiers.Pixel7",
        )
    }
}

tasks.named("testAll") { dependsOn("testMockDebugUnitTest") }

dependencies {
    // Project modules
    implementation(project(":contract"))
    implementation(project(":shared:core"))
    implementation(project(":shared:domain"))
    implementation(project(":shared:data"))
    implementation(project(":shared:presentation"))

    // AndroidX and Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // Lifecycle and navigation
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    // Coroutines, networking and paging
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.logging)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    // Background work
    implementation(libs.androidx.work.runtime)

    // Dependency injection
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.workmanager)
    implementation(libs.koin.annotations)
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.koin.core.annotations)

    // Flavors: mock runs the backend inside the app, remote talks to a server
    "mockImplementation"(project(":backend"))
    "mockImplementation"(libs.ktor.client.mock)
    "remoteImplementation"(libs.ktor.client.okhttp)
    "remoteImplementation"(libs.androidx.lifecycle.process)

    // Debug tools
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Tests
    testImplementation(project(":shared:testing"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.compose.preview.scanner.support)
    testImplementation(libs.composable.preview.scanner)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
