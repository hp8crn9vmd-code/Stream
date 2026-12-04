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
        versionCode = 2
        versionName = "1.1-autobridge"
    }
}

android.packaging.resources.merges += setOf("META-INF/LICENSE.md","META-INF/NOTICE.md")
dependencies {
    implementation("com.flyfishxu:kadb:2.1.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
}
