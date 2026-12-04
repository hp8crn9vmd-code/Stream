buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Same Kotlin as headswap @ 248db6b: AGP 9 takes KGP from the buildscript classpath.
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
    }
}

plugins {
    id("com.android.application") version "9.4.1" apply false
    id("com.android.library") version "9.4.1" apply false
}
