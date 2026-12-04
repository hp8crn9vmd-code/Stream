import java.util.Properties

plugins {
    id("com.android.application")
}

// Release key lives outside the project: ~/.android-keys/stream-release.properties
val releaseProps = Properties().apply {
    val f = file("${System.getProperty("user.home")}/.android-keys/stream-release.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.stream.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.stream.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (releaseProps.isNotEmpty()) {
            create("release") {
                storeFile = file(releaseProps.getProperty("storeFile"))
                storePassword = releaseProps.getProperty("storePassword")
                keyAlias = releaseProps.getProperty("keyAlias")
                keyPassword = releaseProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // English + Arabic only (R4)
    androidResources {
        localeFilters += listOf("en", "ar")
    }
}

dependencies {
    implementation(project(":core"))
}
