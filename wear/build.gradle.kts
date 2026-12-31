import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties
import com.google.gms.googleservices.GoogleServicesTask

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Google Play needs a unique code for every upload, shared by the phone and the watch app.
private val wearVersionCodeOffset = 10_000_000

private val localProperties = gradleLocalProperties(rootDir, providers)

android {
    namespace = "tv.trakt.trakt.wear"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        // The Wearable Data Layer only connects apps that share the application id and signing key.
        applicationId = "tv.trakt.trakt"
        manifestPlaceholders["applicationName"] = "Trakt"

        minSdk = libs.versions.minSdkWear.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()

        versionCode = wearVersionCodeOffset + libs.versions.versionCode.get().toInt()
        versionName = libs.versions.versionName.get()
    }

    signingConfigs {
        val keystoreFile = rootProject.file("keystore.jks")
        val keystorePassword: String = localProperties.getProperty("KEYSTORE_PASSWORD")
        val keystoreAlias: String = localProperties.getProperty("KEYSTORE_ALIAS")
        val keystoreKeyPassword: String = localProperties.getProperty("KEYSTORE_KEY_PASSWORD")

        create("release") {
            storeFile = keystoreFile
            storePassword = keystorePassword
            keyAlias = keystoreAlias
            keyPassword = keystoreKeyPassword
        }

        getByName("debug") {
            storeFile = rootProject.file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    flavorDimensions += "version"
    productFlavors {
        create("playstore") {
            dimension = "version"
        }
        create("internal") {
            dimension = "version"
            applicationIdSuffix = ".v3"
            manifestPlaceholders["applicationName"] = "Trakt Internal"
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    kotlin {
        jvmToolchain(11)
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// The watch app shares the application ids of the phone app, so it reports to the same Firebase apps.
androidComponents {
    onVariants { variant ->
        val variantName = variant.name.replaceFirstChar(Char::uppercase)
        tasks.named<GoogleServicesTask>("process${variantName}GoogleServices") {
            googleServicesJsonFiles.set(listOf(rootProject.file("app/google-services.json")))
        }
    }
}

dependencies {
    implementation(project(":resources"))
    implementation(project(":common"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.tooling.preview)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material3)
    debugImplementation(libs.androidx.compose.tooling)

    implementation(libs.play.services.wearable)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android.compose)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)

    implementation(libs.timber)
}
