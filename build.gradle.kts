// Plik: Root build.gradle.kts (Lacco)
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    // Jeśli używasz serializacji:
    kotlin("plugin.serialization") version "1.9.22" apply false
}