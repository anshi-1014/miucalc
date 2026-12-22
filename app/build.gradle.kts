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
        versionCode = 7
        versionName = (findProperty("ver") as String?) ?: "3.0.0-beta1"
        // -Ptrial 出一个可以和正式版并排安装的试用版
        if (hasProperty("trial")) applicationIdSuffix = ".trial"
        manifestPlaceholders["label"] = if (hasProperty("trial")) "Miucalc 3 beta" else "Miucalc"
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
    implementation("top.yukonga.miuix.kmp:miuix-glass:$miuix")
    implementation("androidx.activity:activity-compose:1.13.0")
    testImplementation("junit:junit:4.13.2")
}
