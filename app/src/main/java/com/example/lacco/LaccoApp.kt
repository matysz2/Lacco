package com.example.lacco

import android.app.Application
import android.util.Log
import com.example.lacco.internet.SupabaseManager
import com.google.firebase.FirebaseApp

class LaccoApp : Application() {
    override fun onCreate() {
        super.onCreate()

        // 1. Inicjalizacja Firebase (dla powiadomień)
        FirebaseApp.initializeApp(this)

        // 2. KLUCZOWA LINIA: Inicjalizacja Supabase
        // Musisz przekazać 'this' (context), aby manager mógł utworzyć obiekt 'client'
        SupabaseManager.init(this)

        Log.d("LACCO_DEBUG", "Aplikacja zainicjalizowana: Firebase i Supabase gotowe.")
    }
}