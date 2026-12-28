plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "io.github.itskefren.cogat"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.itskefren.cogat"
        minSdk = 26
        targetSdk = 36
        versionCode = 8
        versionName = "5.0.1"
    }
    // La firma solo se aplica si existe la clave (en GitHub Actions).
    // Sin ella, como en F-Droid, el APK sale sin firmar.
    val clave = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        if (clave != null) create("release") {
            storeFile = file(clave)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "cogat"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (clave != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
