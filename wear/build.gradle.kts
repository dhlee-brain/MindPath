plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    // 코드 패키지 이름 (폰 앱과 겹치지 않게 .wear)
    namespace = "com.dhlee.mindpath.wear"
    compileSdk = 36

    defaultConfig {
        // 폰 앱과 반드시 같아야 함: Data Layer는 applicationId와 서명 키가 같은 앱끼리만 데이터를 주고받음
        applicationId = "com.dhlee.mindpath"
        minSdk = 30 // Wear OS 3 (갤럭시 워치 4 이후, 픽셀 워치 전부)
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            // 폰 앱 debug 빌드(.debug)와 짝을 맞춤 -> debug끼리 서로 통함
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            resValue("string", "app_name", "마음의 길 (debug)")
        }
        release {
            // 폰 앱과 같은 임시 서명. 스토어 제출 땐 폰 앱과 같은 키스토어로 서명해야 동기화가 됨
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.wear.compose.material3)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.play.services.wearable)
}
