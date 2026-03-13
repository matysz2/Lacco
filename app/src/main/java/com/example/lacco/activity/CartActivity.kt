package com.example.lacco.activity

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.adapter.CartAdapter
import com.example.lacco.data.CartManager
import com.example.lacco.internet.OrderItemRecord
import com.example.lacco.internet.OrderRecord
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch

class CartActivity : AppCompatActivity() {

    private lateinit var adapter: CartAdapter
    private var selectedKlientId: String? = null
    private var selectedKlientNazwa: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        // Odbieramy dane przekazane przy otwieraniu koszyka
        selectedKlientId = intent.getStringExtra("KLIENT_ID")
        selectedKlientNazwa = intent.getStringExtra("KLIENT_NAZWA")

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            // Ustawiamy nazwę klienta w Toolbarze
            title = selectedKlientNazwa ?: "Nowe Zamówienie"
        }

        val rv = findViewById<RecyclerView>(R.id.rvCartItems)
        val btnClear = findViewById<Button>(R.id.btnClearCart)
        val btnSend = findViewById<Button>(R.id.btnSendOrder)
        val etComment = findViewById<EditText>(R.id.etOrderComment)

        rv.layoutManager = LinearLayoutManager(this)
        adapter = CartAdapter(CartManager.items) { index ->
            CartManager.items.removeAt(index)
            adapter.notifyItemRemoved(index)
            adapter.notifyItemRangeChanged(index, CartManager.items.size)
        }
        rv.adapter = adapter

        btnClear.setOnClickListener {
            CartManager.clear()
            adapter.notifyDataSetChanged()
            Toast.makeText(this, "Koszyk pusty", Toast.LENGTH_SHORT).show()
        }

        btnSend.setOnClickListener {
            val kId = selectedKlientId
            if (kId == null) {
                Toast.makeText(this, "Błąd: Brak wybranego klienta!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (CartManager.items.isEmpty()) {
                Toast.makeText(this, "Koszyk jest pusty!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            realizujWysylke(kId, etComment.text.toString())
        }
    }

    private fun realizujWysylke(klientId: String, komentarz: String) {
        lifecycleScope.launch {
            // Obliczamy sumę brutto
            val suma = CartManager.items.sumOf { it.ilosc * it.cenaZastosowana }

            // Wewnątrz realizujWysylke w CartActivity
            val idKlientaInt = selectedKlientId?.toIntOrNull() ?: 0

            val order = OrderRecord(
                klientId = idKlientaInt, // Przekazujemy Int
                sumaBrutto = suma,
                uwagi = komentarz
            )

            // Wewnątrz CartActivity.kt w metodzie realizujWysylke:
            val items = CartManager.items.map {
                OrderItemRecord(
                    zamowienieId = "",
                    produktId = it.produktId,
                    ilosc = it.ilosc,
                    cenaZastosowana = it.cenaZastosowana // Dodaj to pole!
                )
            }

            val sukces = SupabaseManager.submitOrder(order, items)

            if (sukces) {
                Toast.makeText(this@CartActivity, "Zamówienie wysłane!", Toast.LENGTH_LONG).show()
                CartManager.clear()
                finish()
            } else {
                Toast.makeText(this@CartActivity, "Błąd wysyłki. Spróbuj ponownie.", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}