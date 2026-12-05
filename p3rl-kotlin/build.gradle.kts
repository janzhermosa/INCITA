// The Android Gradle Plugin is only put on the classpath when Android is enabled
// (see p3rl.android in gradle.properties), so the rest builds without Google's Maven repository.
buildscript {
    val withAndroid = (findProperty("p3rl.android") as String?)?.toBoolean() ?: true
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        if (withAndroid) classpath("com.android.tools.build:gradle:8.11.2")
    }
}

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
