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

    androidResources {
        // Keep only the SF Symbols shards this app and Glasmio's built-in controls use.
        ignoreAssetsPatterns += listOf(
            "!0.sfc",
            "!1.sfc",
            "!2.sfc",
            "!3.sfc",
            "!4.sfc",
            "!5.sfc",
            "!6.sfc",
            "!7.sfc",
            "!8.sfc",
            "!11.sfc",
            "!12.sfc",
            "!13.sfc",
            "!14.sfc",
            "!15.sfc",
            "!16.sfc",
            "!17.sfc",
            "!18.sfc",
            "!25.sfc",
            "!27.sfc",
            "!28.sfc",
            "!29.sfc",
            "!30.sfc",
            "!31.sfc",
            "!32.sfc",
            "!33.sfc",
            "!34.sfc",
            "!35.sfc",
            "!36.sfc",
            "!41.sfc",
            "!43.sfc",
            "!47.sfc",
            "!48.sfc",
            "!52.sfc",
            "!53.sfc",
            "!54.sfc",
            "!55.sfc",
            "!57.sfc",
            "!58.sfc",
            "!59.sfc",
            "!60.sfc",
            "!61.sfc",
            "!62.sfc",
            "!63.sfc",
            "!64.sfc",
            "!65.sfc",
            "!66.sfc",
            "!67.sfc",
            "!68.sfc",
            "!69.sfc",
            "!70.sfc",
            "!72.sfc"
        )
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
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
