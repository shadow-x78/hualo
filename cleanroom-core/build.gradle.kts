plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.hualo.cleanroom.core"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.google.android.gms"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = 29
        versionCode = 252_432_037
        versionName = "0.3.19"
    }

    buildFeatures {
        compose = true
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    lint {
        disable += "ExpiredTargetSdkVersion"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform(libs.compose.bom)
    implementation(composeBom)
    implementation(project(":hualo-ui"))
    implementation(libs.compose.activity)
    implementation(libs.compose.lifecycle)
    debugImplementation(libs.compose.ui.tooling)

    implementation(project(":cleanroom-fcm"))
    implementation(project(":core-contracts"))
    testImplementation(libs.junit)
}
