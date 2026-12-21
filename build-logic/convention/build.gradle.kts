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
        register("kotlinMultiplatformIos") {
            id = "labelmanager.kotlin.multiplatform.ios"
            implementationClass =
                "com.leliukh.labelmanager.buildlogic.KotlinMultiplatformIosConventionPlugin"
        }
        register("kotlinMultiplatformJvmIos") {
            id = "labelmanager.kotlin.multiplatform.jvm.ios"
            implementationClass =
                "com.leliukh.labelmanager.buildlogic.KotlinMultiplatformJvmIosConventionPlugin"
        }
        register("kotlinMultiplatformAndroidIos") {
            id = "labelmanager.kotlin.multiplatform.android.ios"
            implementationClass =
                "com.leliukh.labelmanager.buildlogic.KotlinMultiplatformAndroidIosConventionPlugin"
        }
        register("testLogging") {
            id = "labelmanager.test.logging"
            implementationClass = "com.leliukh.labelmanager.buildlogic.TestLoggingConventionPlugin"
        }
    }
}
