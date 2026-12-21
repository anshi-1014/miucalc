// AGP 9 has built-in Kotlin support. The Kotlin Gradle plugin is pinned here so that it matches the
// Compose compiler plugin below (versions follow the toolchain miuix 0.9.4 documents).
buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
    }
}

plugins {
    id("com.android.application") version "9.4.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.20" apply false
}
