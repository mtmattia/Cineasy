plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "com.cineasy.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.cineasy.app"
        minSdk = 24
        targetSdk = 35
        // La CI passa -Pvcode=<numero build>: ogni release ha un numero più alto e Android la accetta come aggiornamento.
        val vcode = (project.findProperty("vcode") as String?)?.toIntOrNull() ?: 1
        versionCode = vcode
        versionName = "0.1.$vcode"
    }
    // Firma fissa per gli aggiornamenti: la CI passa il keystore dai secrets (KEYSTORE_FILE, KEYSTORE_PASSWORD).
    val ksFile = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        if (ksFile != null) create("fixed") {
            storeFile = file(ksFile)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "cineasy"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            // Senza keystore la release resta firmata con la chiave di debug (installabile, ma non aggiornabile).
            signingConfig = signingConfigs.findByName("fixed") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    testImplementation("junit:junit:4.13.2")
}
