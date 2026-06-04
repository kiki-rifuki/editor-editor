plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.zela.editor"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.zela.editor"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0-alpha"
    }
**Next Steps:**
1. Run `./gradlew build` to verify setup
2. Deploy to device and test basic open/save
3. Read through `MainActivity.kt` to understand Sora integration
4. Next phase: Proper file picker + language detection


    buildTypes {
        release {
            isMinifyEnabled = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("org.jetbrains.kotlin:kotlin-stdlib:1.9.20")
    implementation("com.github.Rosemoe:sora-editor:0.24.5")
    implementation("io.github.Rosemoe.sora-editor:editor-lsp:0.24.5")
    implementation("io.github.Rosemoe.sora-editor:language-textmate:0.24.5")
    implementation("androidx.activity:activity-ktx:1.8.0")
}
