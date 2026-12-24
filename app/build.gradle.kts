plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// google-services.json 含有 Firebase 專案的設定,不進版控(見 .gitignore、docs/RELEASE.md)。
// 沒有這個檔案時(例如 CI、剛 clone 下來)略過 Firebase 外掛:App 照樣能編譯、離線遊玩,雲端功能自動停用(見 data/CloudServices.kt)。
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

android {
    namespace = "com.example.campussupply"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.mace6728.campusrush"
        minSdk = 24
        targetSdk = 36
        // 每次上傳到 Play Console 都必須遞增 versionCode。
        versionCode = 3
        versionName = "1.0.2"
    }

    // 只有 CI 的 release workflow 會提供這些環境變數;本機與一般 build 不受影響。
    signingConfigs {
        val keystorePath = System.getenv("ANDROID_KEYSTORE_PATH")
        if (!keystorePath.isNullOrEmpty()) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // 縮小並混淆程式碼、移除沒用到的資源,release 版比 debug 版小很多。
            // Compose 與 AndroidX 都自帶 consumer rules,目前不需要額外的 keep 規則。
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    bundle {
        // 語言可以在 App 內即時切換,所以 AAB 不能依語言拆分,否則從 Play 安裝後切換語言會找不到另一種語言的文字。
        language { enableSplit = false }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.kotlinx.coroutines.play.services)
    // play-services-base(Firebase 帶進來的)只依賴 fragment 1.1.0,Play Console 標為過時 SDK。
    // 這裡直接指定新版,覆蓋掉舊的遞移依賴。
    implementation(libs.androidx.fragment)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
