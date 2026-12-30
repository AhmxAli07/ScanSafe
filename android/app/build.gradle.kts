import java.util.Properties

plugins {
    id("com.android.application")
    id("kotlin-android")
    id("com.google.gms.google-services") // Firebase
    id("dev.flutter.flutter-gradle-plugin") // Flutter
}

// Helper functions to read Gradle properties safely
fun pInt(key: String, default: Int): Int {
    val v = project.findProperty(key) as String?
    return v?.toIntOrNull() ?: default
}
fun pStr(key: String, default: String): String {
    return (project.findProperty(key) as String?) ?: default
}

// Debug builds use Android's default debug keystore.
val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("key.properties")
if (keystorePropertiesFile.isFile) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}
val hasReleaseSigning = listOf("keyAlias", "keyPassword", "storeFile", "storePassword")
    .all { !keystoreProperties.getProperty(it).isNullOrBlank() }

// Fail before packaging a release when signing credentials are missing.
if (!hasReleaseSigning) {
    tasks.matching { it.name == "preReleaseBuild" }.configureEach {
        doFirst {
            throw GradleException(
                "Release signing requires keyAlias, keyPassword, storeFile and storePassword " +
                    "in android/key.properties. Use a debug build for local development."
            )
        }
    }
}

// Pull Flutter/Gradle config dynamically
val flutterMinSdk = pInt("flutter.minSdkVersion", 24)   // Your choice
val flutterTargetSdk = pInt("flutter.targetSdkVersion", 36)
val flutterVersionCode = pInt("flutter.versionCode", 9)
val flutterVersionName = pStr("flutter.versionName", "1.0.9")

android {
    namespace = "com.example.scan_app"
    compileSdk = flutterTargetSdk
    ndkVersion = "28.2.13676358"

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    defaultConfig {
        applicationId = "com.ahmadali.scansafeai"
        minSdk = flutterMinSdk
        targetSdk = flutterTargetSdk
        versionCode = flutterVersionCode
        versionName = flutterVersionName
        multiDexEnabled = true
    }

    if (hasReleaseSigning) {
        signingConfigs.create("release") {
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
            storeFile = file(keystoreProperties.getProperty("storeFile"))
            storePassword = keystoreProperties.getProperty("storePassword")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

flutter {
    source = "../.."
}

dependencies {
    implementation("androidx.multidex:multidex:2.0.1")
    implementation("com.google.android.material:material:1.11.0")

    implementation(platform("com.google.firebase:firebase-bom:33.1.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.android.gms:play-services-auth:21.4.0")
}
