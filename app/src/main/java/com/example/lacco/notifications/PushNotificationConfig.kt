package com.example.lacco.notifications

import android.content.Context
import android.util.Log
import com.example.lacco.internet.SupabaseManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PushNotificationConfig(private val context: Context) {

    private val TAG = "PushNotificationConfig"
    // Definiujemy zakres dla operacji w tle
    private val scope = CoroutineScope(Dispatchers.IO)

    fun initialize() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                Log.w(TAG, "Pobieranie tokena FCM nie powiodło się", task.exception)
                return@addOnCompleteListener
            }

            // Pobranie nowego tokena rejestracji FCM
            val token = task.result
            Log.d(TAG, "Otrzymano FCM Token: $token")

            // Wysyłka do bazy danych
            sendRegistrationToServer(token)
        }
    }

    private fun sendRegistrationToServer(token: String?) {
        if (token == null) return

        // Uruchamiamy wysyłkę w wątku IO, aby nie obciążać UI
        scope.launch {
            SupabaseManager.updateFcmToken(token)
            Log.d(TAG, "Token FCM został wysłany i powiązany z handlowcem w Supabase.")
        }
    }
}