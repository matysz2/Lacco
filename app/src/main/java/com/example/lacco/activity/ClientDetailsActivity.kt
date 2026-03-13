package com.example.lacco.activity

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.lifecycle.lifecycleScope
import com.example.lacco.R
import com.example.lacco.internet.Client
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class ClientDetailsActivity : AppCompatActivity() {

    private lateinit var client: Client
    private val statusOptions = listOf("Nowy", "Stały klient", "Pilne", "Wymaga oferty", "Brak kontaktu")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client_details)

        val clientJson = intent.getStringExtra("client_data")
        if (clientJson == null) {
            finish()
            return
        }
        client = Json.decodeFromString<Client>(clientJson)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Edycja klienta"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val nameText = findViewById<TextView>(R.id.companyNameDetail)
        val statusSpinner = findViewById<Spinner>(R.id.statusSpinner)
        val notesEdit = findViewById<EditText>(R.id.notesEdit)
        val visitedCheck = findViewById<CheckBox>(R.id.visitedCheck)
        val saveBtn = findViewById<Button>(R.id.saveBtn)

        nameText.text = client.nazwa_firmy
        notesEdit.setText(client.opis_notatki)
        visitedCheck.isChecked = client.czy_odwiedzony ?: false

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        statusSpinner.adapter = adapter
        
        val currentStatusPos = statusOptions.indexOf(client.status_wizyty)
        if (currentStatusPos >= 0) statusSpinner.setSelection(currentStatusPos)

        saveBtn.setOnClickListener {
            val updatedClient = client.copy(
                status_wizyty = statusSpinner.selectedItem.toString(),
                opis_notatki = notesEdit.text.toString(),
                czy_odwiedzony = visitedCheck.isChecked
            )

            lifecycleScope.launch {
                try {
                    SupabaseManager.updateClient(updatedClient)
                    Toast.makeText(this@ClientDetailsActivity, "Zapisano zmiany", Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    Toast.makeText(this@ClientDetailsActivity, "Błąd zapisu: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}
