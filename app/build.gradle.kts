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
}

dependencies {
    implementation(kotlin("android"))
}
