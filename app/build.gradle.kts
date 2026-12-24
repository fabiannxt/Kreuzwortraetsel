plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Nur hier ändern. Der versionCode ergibt sich daraus: 0.2.0 -> 200
val version = "0.2.0"

android {
    namespace = "io.github.fabiannxt.kreuzwortraetsel"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.fabiannxt.kreuzwortraetsel"
        minSdk = 26
        targetSdk = 37
        versionName = version
        versionCode = version.split(".").map(String::toInt).let { (a, b, c) -> a * 10000 + b * 100 + c }
    }

    // Schlüssel kommt nur aus GitHub-Secrets, siehe docs/UEBERGABE.md
    val schluessel = System.getenv("SIGNATUR_DATEI")
    signingConfigs {
        if (schluessel != null) create("release") {
            storeFile = file(schluessel)
            storePassword = System.getenv("SIGNATUR_PASSWORT")
            keyAlias = System.getenv("SIGNATUR_ALIAS")
            keyPassword = System.getenv("SIGNATUR_PASSWORT")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".test"; versionNameSuffix = "-test" }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    buildFeatures { compose = true; buildConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Keine verschlüsselte Liste der Bibliotheken für Google in die APK schreiben
    dependenciesInfo { includeInApk = false; includeInBundle = false }

    lint { abortOnError = true }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    testImplementation(libs.junit)
    testImplementation(libs.json)
}
