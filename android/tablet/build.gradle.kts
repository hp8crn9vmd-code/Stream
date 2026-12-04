buildscript {
    repositories { google(); mavenCentral() }
    dependencies { classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20") }
}
plugins { id("com.android.application") }
android {
    namespace = "org.headswap.tablet"
    compileSdk = 37
    defaultConfig {
        applicationId = "org.stream.carlife.tablet"
        minSdk = 26
        targetSdk = 32
        versionCode = 5
        versionName = "1.4"
    }
    // Fixed key committed on purpose: every CI build is signed the same way, so a new APK installs over the old one.
    // It protects nothing secret; it only keeps updates installable.
    signingConfigs {
        create("stream") {
            storeFile = file("stream-tablet.keystore")
            storePassword = "streamtablet"
            keyAlias = "stream"
            keyPassword = "streamtablet"
        }
    }
    buildTypes {
        getByName("debug") { signingConfig = signingConfigs.getByName("stream") }
    }
}

android.packaging.resources.merges += setOf("META-INF/LICENSE.md","META-INF/NOTICE.md")
dependencies {
    implementation("com.flyfishxu:kadb:2.1.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
}
