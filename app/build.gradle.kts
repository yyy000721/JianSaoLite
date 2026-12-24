plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.jiansao.lite"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.jiansao.lite"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "0.1.4"
        ndk {
            abiFilters.clear()
            abiFilters += "arm64-v8a"
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-rc05")
    implementation("top.yukonga.miuix.kmp:miuix-glass-android:0.9.5-rc03")
    implementation("top.yukonga.miuix.kmp:miuix-material-android:0.9.5-rc03")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.5-rc03")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.5-rc05")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation(files("libs/material-icons-custom.jar"))

    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")

    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-lifecycle:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // 更新检查：OkHttp 请求 Releases API + Gson 解析（照搬 NexioSchedule 依赖组合）
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.11.0")

    // 柔光玻璃渲染引擎（NexioSchedule 同款）：采样/折射/连续圆角/模糊金字塔
    implementation("com.github.HaoZai000.SoftGlass:softglass:0.1.12")
}
