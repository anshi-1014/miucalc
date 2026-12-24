plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.anshi1014.miuicalc"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "io.github.anshi1014.miuicalc"
        minSdk = 24
        targetSdk = 37
        versionCode = 17
        versionName = (findProperty("ver") as String?) ?: "4.0.0"
    }
    // 正式签名放在 GitHub Secrets；没有时用临时签名，只供测试
    val ks = System.getenv("KEYSTORE_FILE")
    if (!ks.isNullOrEmpty()) signingConfigs.create("own") { storeFile = file(ks); storePassword = System.getenv("KEYSTORE_PASSWORD"); keyAlias = "miuicalc"; keyPassword = System.getenv("KEYSTORE_PASSWORD") }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (ks.isNullOrEmpty()) "debug" else "own")
        }
    }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    val miuix = "0.9.5-rc06"
    implementation("top.yukonga.miuix.kmp:miuix-ui:$miuix")
    implementation("top.yukonga.miuix.kmp:miuix-preference:$miuix")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:$miuix")
    implementation("top.yukonga.miuix.kmp:miuix-squircle:$miuix")
    implementation("androidx.activity:activity-compose:1.13.0")
    // 侧载安装时，也能用上“启动优化清单”
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    testImplementation("junit:junit:4.13.2")
}
