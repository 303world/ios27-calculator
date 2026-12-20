plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.world303.ios27calculator"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.world303.ios27calculator"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        ndk {
            // ML Kit digital ink ships four ABIs; phones need the first two.
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        // 公开的 CI 调试签名密钥（PKCS12，口令写在 README 里）。
        // 用于让每次 CI 产出的 APK 签名一致，可覆盖安装；正式发布请换成你自己的密钥。
        create("ci") {
            storeFile = rootProject.file("keystore/ci.p12")
            storePassword = "budgetmeow"
            keyAlias = "budgetmeow"
            keyPassword = "budgetmeow"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("ci")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("ci")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                // Keep only the SF Symbols shards this app and Glasmio's built-in controls use.
                "assets/glasmio/sfcompose/0.sfc", "assets/glasmio/sfcompose/1.sfc", "assets/glasmio/sfcompose/2.sfc", "assets/glasmio/sfcompose/3.sfc", "assets/glasmio/sfcompose/4.sfc", "assets/glasmio/sfcompose/5.sfc", "assets/glasmio/sfcompose/6.sfc", "assets/glasmio/sfcompose/7.sfc", "assets/glasmio/sfcompose/8.sfc", "assets/glasmio/sfcompose/11.sfc", "assets/glasmio/sfcompose/12.sfc", "assets/glasmio/sfcompose/13.sfc", "assets/glasmio/sfcompose/14.sfc", "assets/glasmio/sfcompose/15.sfc", "assets/glasmio/sfcompose/16.sfc", "assets/glasmio/sfcompose/17.sfc", "assets/glasmio/sfcompose/18.sfc", "assets/glasmio/sfcompose/25.sfc", "assets/glasmio/sfcompose/27.sfc", "assets/glasmio/sfcompose/28.sfc", "assets/glasmio/sfcompose/29.sfc", "assets/glasmio/sfcompose/30.sfc", "assets/glasmio/sfcompose/31.sfc", "assets/glasmio/sfcompose/32.sfc", "assets/glasmio/sfcompose/33.sfc", "assets/glasmio/sfcompose/34.sfc", "assets/glasmio/sfcompose/35.sfc", "assets/glasmio/sfcompose/36.sfc", "assets/glasmio/sfcompose/41.sfc", "assets/glasmio/sfcompose/43.sfc", "assets/glasmio/sfcompose/47.sfc", "assets/glasmio/sfcompose/48.sfc", "assets/glasmio/sfcompose/52.sfc", "assets/glasmio/sfcompose/53.sfc", "assets/glasmio/sfcompose/54.sfc", "assets/glasmio/sfcompose/55.sfc", "assets/glasmio/sfcompose/57.sfc", "assets/glasmio/sfcompose/58.sfc", "assets/glasmio/sfcompose/59.sfc", "assets/glasmio/sfcompose/60.sfc", "assets/glasmio/sfcompose/61.sfc", "assets/glasmio/sfcompose/62.sfc", "assets/glasmio/sfcompose/63.sfc", "assets/glasmio/sfcompose/64.sfc", "assets/glasmio/sfcompose/65.sfc", "assets/glasmio/sfcompose/66.sfc", "assets/glasmio/sfcompose/67.sfc", "assets/glasmio/sfcompose/68.sfc", "assets/glasmio/sfcompose/69.sfc", "assets/glasmio/sfcompose/70.sfc", "assets/glasmio/sfcompose/72.sfc",
            )
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.glasmio.ui)
    implementation(libs.glasmio.scaffold)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.mlkit.digital.ink)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
