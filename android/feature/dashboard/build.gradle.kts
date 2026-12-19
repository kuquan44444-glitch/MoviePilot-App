plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.moviepilot.feature.dashboard"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    // Slimmed movie/TV/music app: plugin dashboard monitor/presentation stay
    // on disk for reference but out of the compiled package, with their tests.
    sourceSets {
        getByName("main") {
            java.exclude(
                "**/PluginDashboardMonitor.kt",
                "**/PluginDashboardPresentation.kt",
            )
        }
        getByName("test") {
            java.exclude(
                "**/PluginDashboardMonitorTest.kt",
                "**/PluginDashboardPresentationTest.kt",
            )
        }
    }
}

dependencies {
    implementation(project(":design-system"))
    implementation(project(":core-rust-bridge"))
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
