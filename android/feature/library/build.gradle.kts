plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.moviepilot.feature.library"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig { minSdk = 29 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    sourceSets {
        getByName("main") {
            // 文件管理/手动整理/传输历史界面与本机 SMB 管理弹窗无任何导航入口
            // （AppShell 仅使用 LocalSmbRuntime/LocalBlurayResolver 走发现页原盘菜单），
            // 源码保留但不进入 APK；运行时 SMB/原盘播放仍由 LocalSmbRuntime 提供。
            java.exclude(
                "**/LibraryScreens.kt",
                "**/LocalSmbUi.kt",
                "**/LocalStorageHttpServer.kt",
            )
        }
    }
}

dependencies {
    implementation(project(":design-system"))
    implementation(project(":core-rust-bridge"))
    implementation(project(":core-media"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.jcifs.ng)
    implementation(libs.slf4j.nop)
    testImplementation(libs.junit)
}
