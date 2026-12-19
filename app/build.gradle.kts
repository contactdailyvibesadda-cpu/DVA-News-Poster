plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val ownerName: String = (project.findProperty("OWNER_NAME") as String?) ?: ""
fun configValue(name: String): String =
    (project.findProperty(name) as String?) ?: System.getenv(name) ?: ""
fun buildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "com.dailyvibesadda.newsposter"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.dailyvibesadda.newsposter"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        buildConfigField("String", "OWNER_NAME", "\"$ownerName\"")
        buildConfigField("String", "FIREBASE_API_KEY", buildConfigString(configValue("FIREBASE_API_KEY")))
        buildConfigField("String", "FIREBASE_APP_ID", buildConfigString(configValue("FIREBASE_APP_ID")))
        buildConfigField("String", "FIREBASE_PROJECT_ID", buildConfigString(configValue("FIREBASE_PROJECT_ID")))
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
    implementation(platform("com.google.firebase:firebase-bom:34.0.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
}
