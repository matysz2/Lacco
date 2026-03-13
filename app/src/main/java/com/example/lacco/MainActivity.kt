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
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.lacco.activity.ClientListActivity
import com.example.lacco.activity.LoginActivity
import com.example.lacco.activity.ProductListActivity
import com.example.lacco.activity.MapActivity
import com.example.lacco.activity.CalculatorActivity
import com.example.lacco.activity.OrdersActivity
import com.example.lacco.activity.CartActivity // Added this import
import com.example.lacco.internet.Client
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    data class GridItem(val title: String, val iconRes: Int)

    private val categories = listOf(
        GridItem("Baza Klientów", android.R.drawable.ic_menu_myplaces),
        GridItem("Plan Trasy", android.R.drawable.ic_dialog_map),
        GridItem("Strefa zamówień", android.R.drawable.ic_menu_agenda),
        GridItem("Stany Magazynowe", android.R.drawable.ic_menu_manage),
        GridItem("Moje Wyniki", android.R.drawable.ic_menu_recent_history),
        GridItem("Kalkulator", android.R.drawable.ic_menu_edit),
        GridItem("Dodaj Klienta", android.R.drawable.ic_input_add)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Lacco"

        // Dodanie obsługi przycisku wstecz
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showLogoutDialog()
            }
        })

        val gridView = findViewById<GridView>(R.id.gridView)

        val adapter = object : ArrayAdapter<GridItem>(this, R.layout.grid_item, categories) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: layoutInflater.inflate(R.layout.grid_item, parent, false)

                val textView = view.findViewById<TextView>(R.id.itemText)

                val item = getItem(position)
                textView.text = item?.title

                return view
            }
        }

        gridView.adapter = adapter

        gridView.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            when (categories[position].title) {
                "Baza Klientów" -> {
                    startActivity(Intent(this, ClientListActivity::class.java))
                }
                "Strefa zamówień" -> {
                    startActivity(Intent(this, OrdersActivity::class.java)) // Changed to OrdersActivity
                }
                "Dodaj Klienta" -> {
                    showAddClientDialog()
                }
                "Kalkulator" -> {
                    startActivity(Intent(this, CalculatorActivity::class.java))
                }
                "Plan Trasy" -> {
                    startActivity(Intent(this, MapActivity::class.java))
                }
                "Stany Magazynowe" -> {
                    startActivity(Intent(this, ProductListActivity::class.java))
                }
                "Moje Wyniki" -> {
                    Toast.makeText(this, "Moje Wyniki - wkrótce", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_cart -> { // Added this branch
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
            .setPositiveButton("Tak") { _, _ ->
                logout()
            }
            .setNegativeButton("Nie", null)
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
        val inputOpis = android.widget.EditText(this).apply { hint = "Notatki (np. co stosuje?)" }

        layout.addView(inputNazwa)
        layout.addView(inputTelefon)
        layout.addView(inputAdres)
        layout.addView(inputOpis)

        builder.setView(layout)

        builder.setPositiveButton("Zapisz") { _, _ ->
            val nazwa = inputNazwa.text.toString()
            if (nazwa.isEmpty()) {
                Toast.makeText(this, "Nazwa firmy jest obowiązkowa", Toast.LENGTH_SHORT).show()
                return@setPositiveButton
            }

            lifecycleScope.launch {
                val nowyKlient = Client(
                    nazwa_firmy = nazwa,
                    telefon = inputTelefon.text.toString(),
                    adres = inputAdres.text.toString(),
                    opis_notatki = inputOpis.text.toString(),
                    region = "Tarnów",
                    handlowiec = SupabaseManager.getCurrentUserId(),
                    status_wizyty = "Nowy",
                    czy_odwiedzony = false
                )

                val sukces = SupabaseManager.insertClient(nowyKlient)
                if (sukces) {
                    Toast.makeText(this@MainActivity, "Dodano pomyślnie!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "Błąd zapisu w bazie", Toast.LENGTH_SHORT).show()
                }
            }
        }

        builder.setNegativeButton("Anuluj", null)
        builder.show()
    }
}