plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.0.21"
}

repositories {
    google()
    mavenCentral()
}

android {
    namespace = "com.applikasi.auto"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.applikasi.auto"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        aidl = true
    }
    val keystore = System.getenv("SIGNING_KEYSTORE")
    if (keystore != null) {
        signingConfigs {
            create("fixed") {
                storeFile = file(keystore)
                storeType = "PKCS12"
                storePassword = System.getenv("SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
            }
        }
        buildTypes {
            getByName("debug").signingConfig = signingConfigs.getByName("fixed")
        }
    }
}

dependencies {
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}


