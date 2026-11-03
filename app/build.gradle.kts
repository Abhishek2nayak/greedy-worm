import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Upload key for Play: keystore.properties (git-ignored) holds storeFile, storePassword, keyAlias, keyPassword.
val signing = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.greedyworm.snakebattle"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.greedyworm.snakebattle"
        minSdk = 24
        targetSdk = 36
        versionCode = 4
        versionName = "1.2.0"
        // AdMob: release builds use the real IDs, debug builds Google's test IDs so taps never count.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-2076062853766957~9979413782"
        buildConfigField("String", "AD_ROUND_BREAK", "\"ca-app-pub-2076062853766957/3222433747\"")
        buildConfigField("String", "AD_REVIVE", "\"ca-app-pub-2076062853766957/8656217113\"")
    }

    signingConfigs {
        if (signing.getProperty("storeFile") != null) {
            create("upload") {
                storeFile = rootProject.file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "AD_ROUND_BREAK", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "AD_REVIVE", "\"ca-app-pub-3940256099942544/5224354917\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.gms:play-services-ads:24.4.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")
    testImplementation("junit:junit:4.13.2")
}
