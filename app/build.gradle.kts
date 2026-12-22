plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.anshi1014.miuicalc"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.anshi1014.miuicalc"
        minSdk = 24
        targetSdk = 37
        versionCode = 4
        versionName = "2.0.2"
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
    val miuix = "0.9.4"
    implementation("top.yukonga.miuix.kmp:miuix-ui:$miuix")
    implementation("top.yukonga.miuix.kmp:miuix-preference:$miuix")
    implementation("top.yukonga.miuix.kmp:miuix-icons:$miuix")
    implementation("top.yukonga.miuix.kmp:miuix-squircle:$miuix")
    implementation("androidx.activity:activity-compose:1.13.0")
    testImplementation("junit:junit:4.13.2")
}
