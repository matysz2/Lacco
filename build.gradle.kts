// Plik: D:\Programowanie\Lacco\build.gradle.kts
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    kotlin("plugin.serialization") version "1.9.22" apply false

    // TUTAJ ZMIANA: Dodaj wersję i apply false
    id("com.google.gms.google-services") version "4.4.2" apply false
}