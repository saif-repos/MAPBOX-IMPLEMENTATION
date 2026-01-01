plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.mapbox"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.mapbox"
        minSdk = 26
        targetSdk = 36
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
    buildFeatures {
        viewBinding = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }


}


dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    implementation("com.mapbox.maps:android-ndk27:11.17.0")
    implementation("com.mapbox.search:autofill-ndk27:2.17.1")
    implementation("com.mapbox.search:discover-ndk27:2.17.1")
    implementation("com.mapbox.search:place-autocomplete-ndk27:2.17.1")
    implementation("com.mapbox.search:offline-ndk27:2.17.1")
    implementation("com.mapbox.search:mapbox-search-android-ndk27:2.17.1")
    implementation("com.mapbox.search:mapbox-search-android-ui-ndk27:2.17.1")

    implementation("com.airbnb.android:lottie:6.1.0")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    implementation("com.google.android.gms:play-services-ads:23.3.0") // or another compatible version

}
