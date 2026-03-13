package com.example.lacco.activity

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lacco.MainActivity
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        SupabaseManager.init(this)

        lifecycleScope.launch {
            // Ponieważ nie używamy AndroidLocalStorage, isLoggedIn zawsze zwróci false przy starcie apki
            // co przekieruje nas do ekranu logowania z zapamiętanymi danymi
            if (SupabaseManager.isLoggedIn()) {
                startActivity(Intent(this@SplashActivity, MainActivity::class.java))
            } else {
                startActivity(Intent(this@SplashActivity, LoginActivity::class.java))
            }
            finish()
        }
    }
}
