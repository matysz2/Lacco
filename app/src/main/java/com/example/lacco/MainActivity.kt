package com.example.lacco

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.GridView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.lacco.activity.*
import com.example.lacco.activity.AiChatActivity // Import the new activity
import com.example.lacco.internet.Client
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch
import com.example.lacco.notifications.PushNotificationConfig
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.github.jan.supabase.postgrest.postgrest

class MainActivity : AppCompatActivity() {

    data class GridItem(val title: String, val iconRes: Int)

    private val categories = listOf(
        GridItem("Baza Klientów", R.drawable.ic_customers),
        GridItem("Plan Trasy", R.drawable.outline_map_search_24),
        GridItem("Strefa zamówień", android.R.drawable.ic_menu_agenda),
        GridItem("Stany Magazynowe", android.R.drawable.ic_menu_manage),
        GridItem("Moje Wyniki", android.R.drawable.ic_menu_recent_history),
        GridItem("Kalkulator", android.R.drawable.ic_menu_edit),
        GridItem("Dodaj Klienta", android.R.drawable.ic_input_add),
        GridItem("Zapytaj AI o Lakier", android.R.drawable.ic_menu_help) // Changed icon for AI
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. Toolbar i UI
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Lacco - Sprzedaż w zasięgu ręki!"

        lifecycleScope.launch {
            val handlowiec = SupabaseManager.getCurrentUserName()
            supportActionBar?.subtitle = "Zalogowany jako: $handlowiec"
        }

        // 2. Inicjalizacja powiadomień
        val config = PushNotificationConfig(this)
        config.initialize()

        checkNotificationPermissions()

        // 3. Sprawdzenie, czy aktywność została uruchomiona z powiadomienia
        handleNotificationIntent(intent)

        // 4. Obsługa przycisku wstecz
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showLogoutDialog()
            }
        })
        lifecycleScope.launch {
            try {
                SupabaseManager.client.postgrest.rpc("check_visit_expiration")
                Log.d("Lacco", "Statusy wizyt zostały odświeżone pomyślnie.")
            } catch (e: Exception) {
                Log.e("Lacco", "Błąd odświeżania: ${e.message}")
            }
        }
        // 5. Konfiguracja GridView
        val gridView = findViewById<GridView>(R.id.gridView)
        val adapter = object : ArrayAdapter<GridItem>(this, R.layout.grid_item, categories) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: layoutInflater.inflate(R.layout.grid_item, parent, false)

                // Pobieramy widoki z layoutu grid_item.xml
                val textView = view.findViewById<TextView>(R.id.itemText)
                val imageView = view.findViewById<android.widget.ImageView>(R.id.itemIcon) // Upewnij się, że masz takie ID w XML!

                val item = getItem(position)

                // PRZYPISANIE DANYCH:
                textView.text = item?.title
                item?.let {
                    imageView.setImageResource(it.iconRes) // To wstawi poprawną ikonę dla każdego kafelka!
                }

                return view
            }
        }
        gridView.adapter = adapter

        // 6. Kliknięcia w menu
        gridView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            when (categories[position].title) {
                "Baza Klientów" -> startActivity(Intent(this, ClientListActivity::class.java))
                "Strefa zamówień" -> startActivity(Intent(this, OrdersActivity::class.java))
                "Dodaj Klienta" -> showAddClientDialog()
                "Kalkulator" -> startActivity(Intent(this, CalculatorActivity::class.java))
                "Plan Trasy" -> startActivity(Intent(this, MapActivity::class.java))
                "Stany Magazynowe" -> startActivity(Intent(this, ProductListActivity::class.java))
                "Zapytaj AI o Lakier" -> startActivity(Intent(this, AiChatActivity::class.java)) // Launch AiChatActivity
                "Moje Wyniki" -> startActivity(Intent(this, MyResultsActivity::class.java))

                else -> Toast.makeText(this, "${categories[position].title} - wkrótce", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    // --- POPRAWIONA OBSŁUGA POWIADOMIENIA ---
    private fun handleNotificationIntent(intent: Intent?) {
        val orderNumber = intent?.getStringExtra("OPEN_ORDER_NUMBER")
        val orderBody = intent?.getStringExtra("OPEN_ORDER_BODY")

        if (orderNumber != null) {
            Log.d("LACCO_DEBUG", "MainActivity: Wyświetlam informację o zamówieniu: $orderNumber")

            AlertDialog.Builder(this)
                .setTitle("Aktualizacja statusu! 📦")
                // Pokazuje pełną treść: Numer, Status i Firmę
                .setMessage(orderBody ?: "Zamówienie nr $orderNumber zmieniło status.")
                .setPositiveButton("OK", null) // Tylko przycisk zamknięcia
                .setCancelable(false)
                .show()

            // Czyścimy dane, aby okno nie wyskoczyło ponownie po obrocie ekranu
            intent.removeExtra("OPEN_ORDER_NUMBER")
            intent.removeExtra("OPEN_ORDER_BODY")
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

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_cart -> {
                startActivity(Intent(this, CartActivity::class.java))
                true
            }
            R.id.action_logout -> {
                showLogoutDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Wylogowanie")
            .setMessage("Czy chcesz wrócić do ekranu logowania?")
            .setPositiveButton("Tak") { _, _ -> logout() }
            .setNegativeButton("Anuluj", null)
            .show()
    }

    private fun logout() {
        lifecycleScope.launch {
            SupabaseManager.signOut()
            val intent = Intent(this@MainActivity, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()

        }
    }

    private fun showAddClientDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Nowy Klient - Stolarz")

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(60, 20, 60, 20)
        }

        val inputNazwa = android.widget.EditText(this).apply { hint = "Nazwa firmy (Wymagane)" }
        val inputTelefon = android.widget.EditText(this).apply {
            hint = "Telefon"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        val inputAdres = android.widget.EditText(this).apply { hint = "Adres (Ulica, Miasto)" }
        val inputOpis = android.widget.EditText(this).apply { hint = "Notatki" }

        layout.addView(inputNazwa)
        layout.addView(inputTelefon)
        layout.addView(inputAdres)
        layout.addView(inputOpis)

        builder.setView(layout)
        builder.setPositiveButton("Zapisz") { _, _ ->
            val nazwa = inputNazwa.text.toString()
            if (nazwa.isNotEmpty()) {
                lifecycleScope.launch {
                    val nowyKlient = Client(
                        nazwa_firmy = nazwa,
                        telefon = inputTelefon.text.toString(),
                        adres = inputAdres.text.toString(),
                        opis_notatki = inputOpis.text.toString(),
                        region = "Tarnów",
                        handlowiec = SupabaseManager.getCurrentUserId()?.toString(), // Ensure this is a String for Client model
                        status_wizyty = "Nowy",
                        czy_odwiedzony = false
                    )
                    if (SupabaseManager.insertClient(nowyKlient)) {
                        Toast.makeText(this@MainActivity, "Dodano pomyślnie!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        builder.setNegativeButton("Anuluj", null)
        builder.show()
    }
}