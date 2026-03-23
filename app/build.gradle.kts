import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    kotlin("plugin.serialization")
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.lacco"
    compileSdk = 35

    // --- PROFESJONALNY ODCZYT KLUCZY Z LOCAL.PROPERTIES ---
    val localProperties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use {
            localProperties.load(it)
        }
    }

    defaultConfig {
        applicationId = "com.example.lacco"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Pobranie kluczy (jeśli brak w pliku, wstawi pusty tekst)
        val sUrl = localProperties.getProperty("SUPABASE_URL") ?: ""
        val sKey = localProperties.getProperty("SUPABASE_KEY") ?: ""

        buildConfigField("String", "SUPABASE_URL", "\"$sUrl\"")
        buildConfigField("String", "SUPABASE_KEY", "\"$sKey\"")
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
        buildConfig = true // KLUCZOWE: Umożliwia użycie BuildConfig w kodzie Kotlin
    }
}

dependencies {
    // Podstawowe biblioteki Android
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.browser)
// ... inne biblioteki
    implementation("androidx.activity:activity-ktx:1.8.2")
    // Dodaj też dla fragmentów, jeśli będziesz ich używał:
    implementation("androidx.fragment:fragment-ktx:1.6.2")
    // Supabase i Ktor
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.realtime.kt)
    implementation(libs.ktor.client.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    // UI i UX
    implementation(libs.androidx.swiperefreshlayout)

    // Mapy i Lokalizacja
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)
    implementation(libs.maps.ktx)
    implementation(libs.osmdroid.android)

    // Firebase (Powiadomienia)
    implementation(platform("com.google.firebase:firebase-bom:33.9.0"))
    implementation("com.google.firebase:firebase-messaging-ktx")

    // Testowanie
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}