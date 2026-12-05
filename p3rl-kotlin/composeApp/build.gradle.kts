import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// Android needs the Android SDK and Google's Maven repository. Pass -Pp3rl.android=false
// to build only the shared code, desktop preview and iOS framework without them.
val withAndroid = (findProperty("p3rl.android") as String?)?.toBoolean() ?: true

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

if (withAndroid) apply(plugin = "com.android.application")

kotlin {
    if (withAndroid) androidTarget {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }

    jvm("desktop") {
        compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
    }

    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
        if (withAndroid) {
            val androidMain by getting {
                dependencies {
                    implementation(libs.androidx.activity.compose)
                }
            }
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "app.p3rl.resources"
}

compose.desktop {
    application {
        mainClass = "app.p3rl.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "P3RL"
            packageVersion = "1.0.0"
        }
    }
}

// Renders the Stats Up screen headlessly at fixed points on its timeline (used for screenshots and visual checks).
tasks.register<JavaExec>("renderStatsUp") {
    group = "verification"
    val main = kotlin.jvm("desktop").compilations.getByName("main")
    dependsOn(main.compileTaskProvider)
    classpath = files(listOfNotNull(main.output.allOutputs, main.runtimeDependencyFiles))
    mainClass.set("app.p3rl.RenderFramesKt")
    args(layout.buildDirectory.dir("frames").get().asFile.absolutePath)
}

// Configured without AGP's types so this script still compiles when AGP is not on the classpath.
if (withAndroid) {
    extensions.getByName("android").withGroovyBuilder {
        "setNamespace"("app.p3rl")
        "setCompileSdk"(36)
        "defaultConfig" {
            "setApplicationId"("app.p3rl")
            "setMinSdk"(26)
            "setTargetSdk"(36)
            "setVersionCode"(1)
            "setVersionName"("1.0.0")
        }
        "compileOptions" {
            "setSourceCompatibility"(JavaVersion.VERSION_17)
            "setTargetCompatibility"(JavaVersion.VERSION_17)
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = "17"
    targetCompatibility = "17"
}
