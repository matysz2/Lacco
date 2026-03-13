plugins {
    alias(libs.plugins.android.application) apply true
    alias(libs.plugins.kotlin.android) apply true
    kotlin("plugin.serialization") version "1.9.22"
}
android {
    namespace = "com.example.lacco"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.lacco"
        minSdk = 29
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

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.browser)

    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.swiperefreshlayout)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Google Maps SDK
    implementation(libs.play.services.maps)

    // Google Location Services (jeśli będziesz chciał pokazywać lokalizację handlowca)
    implementation(libs.play.services.location)

    // KTX dla Map (ułatwia pisanie w Kotlinie - opcjonalne, ale zalecane)
    implementation(libs.maps.ktx)
    implementation(libs.okhttp)
    // Lifecycle Scope (już pewnie masz, ale upewnij się do obsługi Coroutines z mapą)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.osmdroid.android)

    // Podstawowa biblioteka testowa
    testImplementation(libs.junit)
// Mockowanie obiektów (Mockk jest lepszy dla Kotlina niż Mockito)
    testImplementation(libs.mockk)
// Testowanie korutyn (jeśli używasz viewModelScope/lifecycleScope)
    //noinspection NewerVersionAvailable
    testImplementation(libs.kotlinx.coroutines.test)
// Lepsze asercje (czytelniejsze błędy)
    testImplementation(libs.truth)
    implementation(libs.realtime.kt)

}
