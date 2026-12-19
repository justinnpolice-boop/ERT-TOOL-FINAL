plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val mtKey: String = System.getenv("MAPTILER_KEY") ?: (project.findProperty("MAPTILER_KEY") as String?) ?: ""

android {
    namespace = "com.nexus.fieldterminal"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.nexus.fieldterminal"
        minSdk = 21          // minimo de MapLibre Native; Android de la radio aun desconocido
        targetSdk = 34
        versionCode = 1
        versionName = "0.5.0"
        buildConfigField("String", "MAPTILER_KEY", "\"$mtKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("org.maplibre.gl:android-sdk:11.5.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
