plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.lab3_hw"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.lab3_hw"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.lifecycle.livedata)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.paging.guava)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.room.runtime)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.google.guava)
    implementation(libs.image.labeling)
    implementation(libs.material)
    
    // Navigation
    implementation("androidx.navigation:navigation-fragment:2.8.4")
    implementation("androidx.navigation:navigation-ui:2.8.4")

    // Lifecycle (Pure Java)
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.8.4")
    implementation("androidx.lifecycle:lifecycle-livedata:2.8.4")

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Glide
    implementation(libs.glide)
    annotationProcessor(libs.androidx.room.compiler)
    annotationProcessor(libs.glide.compiler)

    // Paging 3 (Java/Guava Implementation)
    implementation("androidx.paging:paging-runtime:3.3.2")
    implementation("androidx.paging:paging-guava:3.3.2")
    implementation("com.google.guava:guava:33.2.1-android")

    // ML Kit
    implementation("com.google.mlkit:image-labeling:17.0.7")

    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    annotationProcessor("androidx.room:room-compiler:2.6.1")

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
