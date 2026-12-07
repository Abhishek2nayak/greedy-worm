import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Firebase (Analytics) is switched on only when app/google-services.json exists (download it from the Firebase console).
// Without it the build works as before and Analytics.kt does nothing.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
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
        versionCode = 17
        versionName = "2.0.6"
        // The game's native simulation (godot-snake/native) is built for these; Godot's own library ships for the same.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
        // AdMob: release builds use the real IDs, debug builds Google's test IDs so taps never count.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-8461892248802427~6190962576"
        buildConfigField("String", "AD_ROUND_BREAK", "\"ca-app-pub-8461892248802427/3895971729\"")
        buildConfigField("String", "AD_REVIVE", "\"ca-app-pub-8461892248802427/5016326759\"")
        buildConfigField("String", "AD_COIN_REWARD", "\"ca-app-pub-8461892248802427/2745386637\"")
        buildConfigField("String", "AD_POWER_UP", "\"ca-app-pub-8461892248802427/1049161587\"")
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
            // Native symbol tables go into the bundle so Play can show readable native crash reports.
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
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
            buildConfigField("String", "AD_COIN_REWARD", "\"ca-app-pub-3940256099942544/5224354917\"")
            buildConfigField("String", "AD_POWER_UP", "\"ca-app-pub-3940256099942544/5224354917\"")
        }
    }

    // Store the native libraries (mostly the 71 MB Godot engine) compressed, so Play's install screen shows ~45 MB
    // instead of ~94 MB. The phone unpacks them on install, so the game takes a bit more storage.
    packaging {
        jniLibs {
            useLegacyPackaging = true
            // A slimmed Godot engine (2D only, built by ~/tools/godot-src/build_slim.sh) in app/engine-libs/<abi>/
            // replaces the full one from the Maven package. The app's own copy is picked first.
            pickFirsts += "**/libgodot_android.so"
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
    implementation("org.godotengine:godot:4.7.2.stable")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.gms:play-services-ads:24.4.0")
    implementation("com.google.android.ump:user-messaging-platform:3.2.0")
    // In-app purchases for the shop (store/PlayStore.kt).
    implementation("com.android.billingclient:billing:8.0.0")
    // Game events (Analytics.kt); inactive until app/google-services.json is added.
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics")
    testImplementation("junit:junit:4.13.2")
}

// Package the same Godot resources for Gradle and Play builds.
val godotProject = rootProject.file("godot-snake")
val localEditor = file(System.getProperty("user.home")).resolve("tools/godot/Godot_v4.7.2-stable_linux.x86_64")
val godotExecutable = providers.environmentVariable("GODOT_BIN")
    .orElse(if (localEditor.canExecute()) localEditor.absolutePath else "godot")
val godotArchive = layout.buildDirectory.file("godot/game.zip")
val exportGame = tasks.register<Exec>("exportGodotGame") {
    inputs.files(fileTree(godotProject) { exclude(".godot/**", "build/**", "native/**", "bin/**") })
    outputs.file(godotArchive)
    doFirst { godotArchive.get().asFile.parentFile.mkdirs() }
    workingDir(godotProject)
    commandLine(godotExecutable.get(), "--headless", "--import")
    doLast {
        project.exec {
            workingDir(godotProject)
            commandLine(godotExecutable.get(), "--headless", "--export-pack", "Android", godotArchive.get().asFile)
        }
    }
}
val godotAssets = tasks.register<Sync>("prepareGodotAssets") {
    dependsOn(exportGame)
    from({ zipTree(godotArchive.get()) })
    into(layout.buildDirectory.dir("generated/godotAssets"))
}
android.sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/godotAssets"))

// The native simulation library, built by scons in godot-snake/native, packed per ABI under the name the
// .gdextension file asks for.
val wormsimLibs = tasks.register<Copy>("prepareWormSimLibs") {
    val abis = mapOf("arm64" to "arm64-v8a", "arm32" to "armeabi-v7a", "x86_64" to "x86_64")
    for ((arch, abi) in abis) {
        from(godotProject.resolve("bin")) {
            include("libwormsim.android.template_release.$arch.so")
            into(abi)
        }
    }
    into(layout.buildDirectory.dir("generated/wormsimLibs"))
}
android.sourceSets.getByName("main").jniLibs.srcDir(layout.buildDirectory.dir("generated/wormsimLibs"))
android.sourceSets.getByName("main").jniLibs.srcDir("engine-libs")
tasks.named("preBuild") { dependsOn(wormsimLibs) }
android.androidResources.ignoreAssetsPattern = "!.svn:!.git:!*~"
tasks.named("preBuild") { dependsOn(godotAssets) }
