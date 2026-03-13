package com.example.lacco.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lacco.MainActivity
import com.example.lacco.R
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        SupabaseManager.init(this)

        val emailEdit = findViewById<EditText>(R.id.email)
        val passwordEdit = findViewById<EditText>(R.id.password)
        val loginBtn = findViewById<Button>(R.id.loginBtn)
        val loadingOverlay = findViewById<FrameLayout>(R.id.loadingOverlay)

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

                // Pokaż ładowanie i zablokuj przycisk
                loadingOverlay.visibility = View.VISIBLE
                loginBtn.isEnabled = false

                lifecycleScope.launch {
                    try {
                        Log.d("LACCO_DEBUG", "Próba logowania dla: $email")
                        SupabaseManager.signIn(email, password)

                        val success = SupabaseManager.fetchUserProfile()

                        if (success) {
                            Log.d("LACCO_DEBUG", "Logowanie i profil OK. Wchodzimy!")
                            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                            finish()
                        } else {
                            loadingOverlay.visibility = View.GONE
                            loginBtn.isEnabled = true
                            Toast.makeText(this@LoginActivity, "Błąd: Brak profilu handlowca", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        loadingOverlay.visibility = View.GONE
                        loginBtn.isEnabled = true
                        Log.e("LACCO_DEBUG", "Błąd logowania: ${e.localizedMessage}")
                        Toast.makeText(this@LoginActivity, "Błąd danych logowania lub brak sieci", Toast.LENGTH_LONG).show()
                    }
                }
            } else {
                Toast.makeText(this, "Mateuszu, wypełnij wszystkie pola!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
