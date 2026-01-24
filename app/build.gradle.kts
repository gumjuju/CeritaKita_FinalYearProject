
plugins {

//    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
//    alias(libs.plugins.google.gms.google.services)
    alias(libs.plugins.google.firebase.crashlytics)

    id("com.android.application")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.ceritakita"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.ceritakita"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    }

    buildTypes {
        release {
            isMinifyEnabled = true  // ✅ ENABLE THIS
            isShrinkResources = true  // ✅ ADD THIS
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.firebase.crashlytics)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(platform("com.google.firebase:firebase-bom:33.15.0"))
    //latest
    //implementation(platform("com.google.firebase:firebase-bom:34.6.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth-ktx")
    implementation("com.google.android.gms:play-services-auth:21.3.0")
    // Material Icons
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.google.firebase:firebase-firestore-ktx")

//    implementation 'com.cloudinary:kotlin-url-gen:1.7.0'
    implementation("io.coil-kt:coil-compose:2.5.0") // image display
    implementation("com.squareup.okhttp3:okhttp:4.10.0") // HTTP upload

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    // ML Kit Translation
    implementation("com.google.mlkit:translate:17.0.2")

    // Gemini AI SDK
    //implementation("com.google.ai.client.generativeai:generativeai:0.9.0")

    // Coroutines dependencies
    //implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    //implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")

    // Pager
    implementation("androidx.compose.foundation:foundation:1.6.0")


    //firebase ai
    implementation("com.google.firebase:firebase-ai")

}