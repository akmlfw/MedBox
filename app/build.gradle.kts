plugins {
    id("com.android.application")
    id("com.google.gms.google-services")  // Penting untuk Firebase
}

android {
    namespace = "com.akmlf.medbox"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.akmlf.medbox"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Set the Java version compatibility
    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(17)) // You can set this to 11 if needed
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    androidTestImplementation ("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")

    // ✅ Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:33.12.0"))

    // ✅ Firebase SDK yang kamu butuhin (tanpa versi manual)
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-analytics")
    implementation ("com.github.PhilJay:MPAndroidChart:v3.1.0")
}

