plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val ownerName: String = (project.findProperty("OWNER_NAME") as String?) ?: ""
val firebaseApiKey: String =
    System.getenv("FIREBASE_API_KEY") ?: (project.findProperty("FIREBASE_API_KEY") as String?) ?: ""
val adminEmails: String =
    System.getenv("ADMIN_EMAILS") ?: (project.findProperty("ADMIN_EMAILS") as String?) ?: ""

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.dailyvibesadda.newsposter"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.dailyvibesadda.newsposter"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "OWNER_NAME", ownerName.asBuildConfigString())
        buildConfigField("String", "FIREBASE_API_KEY", firebaseApiKey.asBuildConfigString())
        buildConfigField("String", "ADMIN_EMAILS", adminEmails.asBuildConfigString())
    }

    buildFeatures { buildConfig = true }

    // Release signing comes ONLY from environment variables (never hard-code secrets).
    val ksPath: String? = System.getenv("KEYSTORE_PATH")
    signingConfigs {
        if (ksPath != null) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (ksPath != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { abortOnError = false }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
}
