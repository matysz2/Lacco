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
import com.example.lacco.internet.OrderRecord
import com.example.lacco.internet.OrderItemRecord // Używamy tylko tej wersji
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch
import kotlin.collections.map

class CartActivity : AppCompatActivity() {

    private lateinit var adapter: CartAdapter
    private var selectedKlientId: String? = null
    private var selectedKlientNazwa: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cart)

        selectedKlientId = intent.getStringExtra("KLIENT_ID")
        selectedKlientNazwa = intent.getStringExtra("KLIENT_NAZWA")

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            setDisplayHomeAsUpEnabled(true)
            title = selectedKlientNazwa ?: "Nowe Zamówienie"
        }

        val rv = findViewById<RecyclerView>(R.id.rvCartItems)
        val btnClear = findViewById<Button>(R.id.btnClearCart)
        val btnSend = findViewById<Button>(R.id.btnSendOrder)
        val etComment = findViewById<EditText>(R.id.etOrderComment)

        rv.layoutManager = LinearLayoutManager(this)

        // Inicjalizacja adaptera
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
            val suma = CartManager.items.sumOf { it.ilosc * it.cenaZastosowana }
            val idKlientaInt = klientId.toIntOrNull() ?: 0

            val order = OrderRecord(
                id = null,
                klientId = idKlientaInt,
                status = "NOWE",
                sumaBrutto = suma,
                uwagi = komentarz
            )

            val itemsToSend = CartManager.items.map { item ->
                // POPRAWKA: Rozpoznajemy kolor po tym, czy ma wypełnione kolorId
                // lub czy produktId zawiera "KOL_" (dla bezpieczeństwa wstecznego)
                val hasColorId = item.kolorId != null
                val isColorString = item.produktId?.startsWith("KOL") == true
                val isReallyColor = hasColorId || isColorString

                item.copy(
                    // Jeśli to kolor, produktId MUSI być null (UUID nie przyjmie "KOL_14")
                    produktId = if (isReallyColor) null else item.produktId,

                    // Jeśli to kolor, zachowujemy kolorId. Jeśli nie, null.
                    kolorId = if (isReallyColor) (item.kolorId ?: item.produktId?.replace("KOL_", "")?.toIntOrNull()) else null,

                    wartoscNetto = item.ilosc * item.cenaZastosowana,
                    zamowienieId = null
                )
            }

            val sukces = SupabaseManager.submitOrder(order, itemsToSend)

            if (sukces) {
                Toast.makeText(this@CartActivity, "Zamówienie wysłane pomyślnie!", Toast.LENGTH_LONG).show()
                CartManager.clear()
                finish()
            } else {
                Toast.makeText(this@CartActivity, "Błąd wysyłki. Sprawdź logi!", Toast.LENGTH_LONG).show()
            }
        }
    }
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}