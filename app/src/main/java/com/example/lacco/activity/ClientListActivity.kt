package com.example.lacco.activity

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.internet.Client
import com.example.lacco.internet.SupabaseManager
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ClientListActivity : AppCompatActivity() {

    private lateinit var adapter: ClientAdapter
    private var allClients = listOf<Client>()
    private var currentSearchQuery = ""
    private var currentStatusFilter = "Wszyscy"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_client_list)

        SupabaseManager.init(this)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Baza Klientów"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val recyclerView = findViewById<RecyclerView>(R.id.clientsRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ClientAdapter(mutableListOf()) { client ->
            openEditActivity(client)
        }
        recyclerView.adapter = adapter

        val searchEdit = findViewById<EditText>(R.id.searchEditText)
        searchEdit.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s.toString()
                applyFilters()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val chipGroup = findViewById<ChipGroup>(R.id.chipGroup)
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val chipId = checkedIds.firstOrNull()
            currentStatusFilter = if (chipId != null) {
                findViewById<Chip>(chipId).text.toString()
            } else {
                "Wszyscy"
            }
            applyFilters()
        }
    }

    override fun onResume() {
        super.onResume()
        loadClients()
    }

    private fun loadClients() {
        lifecycleScope.launch {
            try {
                allClients = SupabaseManager.getClientsForCurrentHandlowiec()
                applyFilters()
            } catch (e: Exception) {
                Toast.makeText(this@ClientListActivity, "Błąd pobierania: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun applyFilters() {
        val filtered = allClients.filter { client ->
            val matchesSearch = client.nazwa_firmy.contains(currentSearchQuery, ignoreCase = true) || 
                                (client.adres?.contains(currentSearchQuery, ignoreCase = true) ?: false)
            
            val matchesStatus = when (currentStatusFilter) {
                "Wszyscy" -> true
                "Nowi" -> client.status_wizyty == "Nowy"
                "Pilni" -> client.status_wizyty == "Pilne" || client.status_wizyty == "Wymaga oferty"
                else -> true
            }
            
            matchesSearch && matchesStatus
        }
        adapter.updateData(filtered)
    }

    private fun openEditActivity(client: Client) {
        val intent = Intent(this, ClientDetailsActivity::class.java)
        intent.putExtra("client_data", Json.encodeToString(client))
        startActivity(intent)
    }

    inner class ClientAdapter(
        private var clients: MutableList<Client>,
        private val onItemClick: (Client) -> Unit
    ) : RecyclerView.Adapter<ClientAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val companyName: TextView = view.findViewById(R.id.companyName)
            val statusTag: TextView = view.findViewById(R.id.statusTag)
            val addressText: TextView = view.findViewById(R.id.addressText)
            val notesPreview: TextView = view.findViewById(R.id.notesPreview)
            val btnCall: ImageButton = view.findViewById(R.id.btnCall)
            val btnNav: ImageButton = view.findViewById(R.id.btnNav)
            val btnNotes: ImageButton = view.findViewById(R.id.btnNotes)
            val btnVisit: ImageButton = view.findViewById(R.id.btnVisit)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_client, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val client = clients[position]
            val context = holder.itemView.context
            
            holder.companyName.text = client.nazwa_firmy
            holder.statusTag.text = client.status_wizyty ?: "Brak statusu"
            holder.addressText.text = client.adres ?: "Brak adresu"

            if (!client.opis_notatki.isNullOrBlank()) {
                holder.notesPreview.visibility = View.VISIBLE
                holder.notesPreview.text = client.opis_notatki
            } else {
                holder.notesPreview.visibility = View.GONE
            }

            val isVisited = client.czy_odwiedzony == true
            holder.btnVisit.setImageResource(if (isVisited) android.R.drawable.checkbox_on_background else android.R.drawable.checkbox_off_background)

            when (client.status_wizyty) {
                "Nowy" -> holder.statusTag.setTextColor(ContextCompat.getColor(context, android.R.color.holo_blue_dark))
                "Stały klient" -> holder.statusTag.setTextColor(ContextCompat.getColor(context, android.R.color.holo_green_dark))
                "Pilne", "Wymaga oferty" -> holder.statusTag.setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_dark))
                else -> holder.statusTag.setTextColor(ContextCompat.getColor(context, android.R.color.black))
            }

            holder.btnCall.setOnClickListener {
                client.telefon?.let { phone ->
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                    context.startActivity(intent)
                }
            }

            holder.btnNav.setOnClickListener {
                client.nawigacja?.let { navUrl ->
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(navUrl))
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Błędny link nawigacji", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            holder.btnNotes.setOnClickListener {
                showQuickNoteDialog(client)
            }

            holder.btnVisit.setOnClickListener {
                toggleVisitStatus(client)
            }

            holder.statusTag.setOnClickListener { showQuickStatusDialog(client) }
            
            // NOWA AKCJA: Szybka edycja adresu po kliknięciu w tekst adresu
            holder.addressText.setOnClickListener { showQuickAddressDialog(client) }

            holder.itemView.setOnClickListener { onItemClick(client) }
        }

        private fun showQuickStatusDialog(client: Client) {
            val statusOptions = arrayOf("Nowy", "Stały klient", "Pilne", "Wymaga oferty", "Brak kontaktu")
            AlertDialog.Builder(this@ClientListActivity)
                .setTitle("Zmień status: ${client.nazwa_firmy}")
                .setItems(statusOptions) { dialog, which ->
                    val newStatus = statusOptions[which]
                    val updated = client.copy(status_wizyty = newStatus)
                    saveClientUpdate(updated)
                    dialog.dismiss()
                }
                .show()
        }

        private fun showQuickNoteDialog(client: Client) {
            val editText = EditText(this@ClientListActivity)
            editText.setText(client.opis_notatki)
            editText.setPadding(40, 40, 40, 40)
            editText.setTextColor(android.graphics.Color.BLACK)

            AlertDialog.Builder(this@ClientListActivity)
                .setTitle("Notatka: ${client.nazwa_firmy}")
                .setView(editText)
                .setPositiveButton("Zapisz") { _, _ ->
                    val updated = client.copy(opis_notatki = editText.text.toString())
                    saveClientUpdate(updated)
                }
                .setNegativeButton("Anuluj", null)
                .show()
        }

        // NOWA FUNKCJA: Okno dialogowe do edycji adresu
        private fun showQuickAddressDialog(client: Client) {
            val editText = EditText(this@ClientListActivity)
            editText.setText(client.adres)
            editText.setPadding(40, 40, 40, 40)
            editText.setTextColor(android.graphics.Color.BLACK)

            AlertDialog.Builder(this@ClientListActivity)
                .setTitle("Edytuj adres: ${client.nazwa_firmy}")
                .setView(editText)
                .setPositiveButton("Zapisz") { _, _ ->
                    val updated = client.copy(adres = editText.text.toString())
                    saveClientUpdate(updated)
                }
                .setNegativeButton("Anuluj", null)
                .show()
        }

        private fun toggleVisitStatus(client: Client) {
            val updated = client.copy(czy_odwiedzony = !(client.czy_odwiedzony ?: false))
            saveClientUpdate(updated)
        }

        private fun saveClientUpdate(updatedClient: Client) {
            lifecycleScope.launch {
                try {
                    SupabaseManager.updateClient(updatedClient)
                    loadClients()
                } catch (e: Exception) {
                    Toast.makeText(this@ClientListActivity, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        override fun getItemCount() = clients.size

        fun updateData(newClients: List<Client>) {
            clients.clear()
            clients.addAll(newClients)
            notifyDataSetChanged()
        }
    }
}
