package com.example.lacco.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.lacco.R
import com.example.lacco.activity.LoginActivity
import com.example.lacco.activity.SplashActivity 
import com.example.lacco.internet.SupabaseManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Wyciągamy dane z mapy "data", którą wysłał Supabase
        val title = remoteMessage.data["title"] ?: "Lacco"
        val body = remoteMessage.data["body"] ?: "Zmiana statusu"
        val orderNumber = remoteMessage.data["OPEN_ORDER_NUMBER"]

        // Wywołujemy funkcję pokazującą dymek
        sendNotification(title, body, orderNumber)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        CoroutineScope(Dispatchers.IO).launch {
            try {
                SupabaseManager.updateFcmToken(token)
            } catch (e: Exception) {
                Log.e("LACCO_DEBUG", "Błąd tokena: ${e.message}")
            }
        }
    }

    private fun sendNotification(title: String, messageBody: String, orderNumber: String?) {
        val intent = Intent(this, LoginActivity::class.java).apply {
            // Kluczowe flagi dla czystego startu
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("OPEN_ORDER_NUMBER", orderNumber)
            putExtra("OPEN_ORDER_BODY", messageBody) // Dodajemy treść (status + firma)
        }

        val requestCode = System.currentTimeMillis().toInt()

        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            // Używamy FLAG_MUTABLE, aby system mógł poprawnie "włożyć" Extras do Intentu
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

        val channelId = "lacco_notifications"
        val notificationBuilder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.icon) // Upewnij się, że ten zasób istnieje!
            .setContentTitle(title)
            .setContentText(messageBody)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // ... reszta kodu z kanałem (jest OK) ...
        notificationManager.notify(requestCode, notificationBuilder.build())
    }
}