package com.example.lacco.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.lacco.MainActivity
import com.example.lacco.R
import com.example.lacco.internet.SupabaseManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginActivity : AppCompatActivity() {

    private var pendingOrderNumber: String? = null
    private var pendingOrderBody: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        Log.d("LACCO_DEBUG", "LoginActivity: onCreate called.")

        // 1. Pobranie danych z Intentu (zarówno Direct jak i z Extras)
        handleIntentData(intent)
        dumpIntentExtras(intent, "onCreate")

        SupabaseManager.init(this)
        checkNotificationPermissions()

        val emailEdit = findViewById<EditText>(R.id.email)
        val passwordEdit = findViewById<EditText>(R.id.password)
        val loginBtn = findViewById<Button>(R.id.loginBtn)
        val loadingOverlay = findViewById<FrameLayout>(R.id.loadingOverlay)

        // Wczytanie zapamiętanych danych logowania
        val sharedPref = getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        emailEdit.setText(sharedPref.getString("email", ""))
        passwordEdit.setText(sharedPref.getString("password", ""))

        loginBtn.setOnClickListener {
            val email = emailEdit.text.toString().trim()
            val password = passwordEdit.text.toString().trim()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                sharedPref.edit().apply {
                    putString("email", email)
                    putString("password", password)
                    apply()
                }

                loadingOverlay.visibility = View.VISIBLE
                loginBtn.isEnabled = false

                lifecycleScope.launch {
                    try {
                        Log.d("LACCO_DEBUG", "Próba logowania: $email")
                        SupabaseManager.signIn(email, password)

                        val profile = SupabaseManager.fetchUserProfile()

                        if (profile != null) {
                            updateFcmTokenSafe()

                            val mainIntent = Intent(this@LoginActivity, MainActivity::class.java)

                            // 2. Przekazanie kompletu danych o zamówieniu do MainActivity
                            if (pendingOrderNumber != null) {
                                mainIntent.putExtra("OPEN_ORDER_NUMBER", pendingOrderNumber)
                                mainIntent.putExtra("OPEN_ORDER_BODY", pendingOrderBody)
                                Log.d("LACCO_DEBUG", "LoginActivity: Przekazuję do Main: $pendingOrderNumber | $pendingOrderBody")
                            }

                            startActivity(mainIntent)
                            finish()
                        } else {
                            resetUI(loadingOverlay, loginBtn)
                            Toast.makeText(this@LoginActivity, "Błąd: Brak profilu w bazie!", Toast.LENGTH_LONG).show()
                        }

                    } catch (e: Exception) {
                        resetUI(loadingOverlay, loginBtn)
                        Log.e("LACCO_DEBUG", "Błąd logowania: ${e.message}")
                        Toast.makeText(this@LoginActivity, "Błąd logowania. Sprawdź internet lub dane.", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "Uzupełnij email i hasło!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        Log.d("LACCO_DEBUG", "LoginActivity: onNewIntent called.")
        handleIntentData(intent)
        dumpIntentExtras(intent, "onNewIntent")
    }

    private fun handleIntentData(intent: Intent?) {
        // Próba pobrania bezpośredniego oraz z bundle'a extras
        pendingOrderNumber = intent?.getStringExtra("OPEN_ORDER_NUMBER")
            ?: intent?.extras?.getString("OPEN_ORDER_NUMBER")

        pendingOrderBody = intent?.getStringExtra("OPEN_ORDER_BODY")
            ?: intent?.extras?.getString("OPEN_ORDER_BODY")

        if (pendingOrderNumber != null) {
            Log.d("LACCO_DEBUG", "LoginActivity: Wykryto zamówienie: $pendingOrderNumber")
        }
    }

    private suspend fun updateFcmTokenSafe() {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            Log.d("LACCO_DEBUG", "Pobrano token FCM: $token")
            SupabaseManager.updateFcmToken(token)
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Nie udało się zaktualizować tokena: ${e.message}")
        }
    }

    private fun checkNotificationPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }
    }

    private fun resetUI(overlay: FrameLayout, button: Button) {
        overlay.visibility = View.GONE
        button.isEnabled = true
    }

    private fun dumpIntentExtras(intent: Intent?, source: String) {
        if (intent == null) {
            Log.d("LACCO_DEBUG", "LoginActivity: $source - Intent is null.")
            return
        }
        val extras = intent.extras
        if (extras == null) {
            Log.d("LACCO_DEBUG", "LoginActivity: $source - Intent has no extras.")
            return
        }
        Log.d("LACCO_DEBUG", "LoginActivity: $source - Intent Extras:")
        for (key in extras.keySet()) {
            val value = extras.get(key)
            Log.d("LACCO_DEBUG", "  $key: $value (${value?.javaClass?.simpleName})")
        }
    }
}