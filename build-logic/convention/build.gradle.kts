import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    compileOnly(libs.android.gradle.api)
    compileOnly(libs.kotlin.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("kotlinJvm") {
            id = "labelmanager.kotlin.jvm"
            implementationClass = "com.leliukh.labelmanager.buildlogic.KotlinJvmConventionPlugin"
        }
        register("kotlinMultiplatform") {
            id = "labelmanager.kotlin.multiplatform"
            implementationClass =
                "com.leliukh.labelmanager.buildlogic.KotlinMultiplatformConventionPlugin"
        }
        register("kotlinMultiplatformLibrary") {
            id = "labelmanager.kotlin.multiplatform.library"
            implementationClass =
                "com.leliukh.labelmanager.buildlogic.KotlinMultiplatformLibraryConventionPlugin"
        }
        register("testLogging") {
            id = "labelmanager.test.logging"
            implementationClass = "com.leliukh.labelmanager.buildlogic.TestLoggingConventionPlugin"
        }
    }
}
