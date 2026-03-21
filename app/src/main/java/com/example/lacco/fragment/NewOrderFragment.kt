package com.example.lacco.fragment

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.*
import android.view.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.adapter.ProduktyAdapter
import com.example.lacco.data.CartManager // POPRAWKA: Używamy CartManager
import com.example.lacco.data.Produkt
import com.example.lacco.internet.SupabaseManager
import com.example.lacco.activity.CartActivity // POPRAWKA: Import aktywności koszyka
import com.example.lacco.internet.OrderItemRecord
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class NewOrderFragment : Fragment() {

    // POPRAWKA: Zamiast selectedItems, używamy Singletona CartManager
    private var staticProducts = listOf<Produkt>() // Tylko lakiery z bazy
    private var selectedKlientId: Int? = null
    private var searchJob: Job? = null

    private lateinit var adapter: ProduktyAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var etProductSearch: EditText

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_new_order, container, false)
        progressBar = view.findViewById(R.id.progressBar)
        etProductSearch = view.findViewById(R.id.etProductSearch)
        val rv = view.findViewById<RecyclerView>(R.id.rvOrderItems)

        rv.layoutManager = LinearLayoutManager(requireContext())
        adapter = ProduktyAdapter(emptyList()) { showQuantityDialog(it) }
        rv.adapter = adapter

        // --- POPRAWKA: Dodajemy te wywołania w onCreateView ---
        setupToolbarMenu() // Dodaje ikonkę koszyka (order_menu.xml)
        setupCommentSection(view) // Obsługuje przycisk komentarza
        // -----------------------------------------------------

        setupSearch()
        inicjalizujDane()
        return view
    }

    // --- POPRAWKA: Nowa metoda dodająca menu z koszykiem ---
    private fun setupToolbarMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.order_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_cart -> {
                        // SPRAWDZENIE: Czy klient został wybrany?
                        if (selectedKlientId == null) {
                            Toast.makeText(
                                requireContext(),
                                "Najpierw wybierz klienta!",
                                Toast.LENGTH_SHORT
                            ).show()
                            return true
                        }

                        // Przechodzimy do CartActivity z danymi
                        val intent = Intent(requireContext(), CartActivity::class.java).apply {
                            // Przekazujemy ID jako String (bo Supabase lubi UUID/String)
                            putExtra("KLIENT_ID", selectedKlientId.toString())

                            // Pobieramy nazwę z Toolbaru lub zmiennej, jeśli ją przechowujesz
                            val nazwaFirmy =
                                (requireActivity() as? AppCompatActivity)?.supportActionBar?.title.toString()
                            putExtra("KLIENT_NAZWA", nazwaFirmy)
                        }
                        startActivity(intent)
                        true
                    }

                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    // --- POPRAWKA: Nowa metoda obsługująca przycisk komentarza ---
    private fun setupCommentSection(view: View) {
        val commentContainer = view.findViewById<View>(R.id.commentContainer)


    }

    private fun setupSearch() {
        etProductSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString()
                performSearch(query)
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    private fun performSearch(query: String) {
        searchJob?.cancel()
        searchJob = viewLifecycleOwner.lifecycleScope.launch {
            val filteredStatic =
                staticProducts.filter { it.nazwa.contains(query, ignoreCase = true) }

            if (query.length >= 3) {
                delay(300)
                val colors = SupabaseManager.searchColors(query).map {
                    Produkt(
                        id = "KOL_${it.id}",
                        nazwa = "${it.kod_koloru} - ${it.nazwa_koloru}",
                        cena = it.cena_za_kg ?: 0.0,
                        opakowanie = "KG",
                        // DODAJ TO: Kolory mają zawsze wysoki stan, by ich nie blokować
                        stanMagazynowy = 999.0
                    )
                }
                adapter.updateData(filteredStatic + colors)
            } else {
                adapter.updateData(filteredStatic)
            }
        }
    }

    private fun inicjalizujDane() {
        viewLifecycleOwner.lifecycleScope.launch {
            progressBar.visibility = View.VISIBLE
            try {
                val raw = SupabaseManager.getProductsWithStock()
                staticProducts = raw.map {
                    Produkt(
                        id = it.id,
                        nazwa = it.nazwa,
                        cena = it.cena ?: 0.0,
                        opakowanie = "${it.opakowanie ?: 1.0} ${it.jm}".trim(),
                        // DODAJ TO: Pobiera stan z modelu ProductWithStock
                        stanMagazynowy = it.iloscDostepna
                    )
                }
                adapter.updateData(staticProducts)

                val klienci = SupabaseManager.getClientsForCurrentHandlowiec()
                if (klienci.isNotEmpty()) pokazWyborKlienta(klienci)
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    private fun pokazWyborKlienta(klienci: List<com.example.lacco.internet.Client>) {
        val nazwy = klienci.map { it.nazwa_firmy }.toTypedArray()
        AlertDialog.Builder(requireContext()).setTitle("Wybierz klienta")
            .setItems(nazwy) { _, which ->
                val wybrany = klienci[which]
                selectedKlientId = wybrany.id
                (requireActivity() as? AppCompatActivity)?.supportActionBar?.title =
                    wybrany.nazwa_firmy
            }.setCancelable(false).show()
    }

    private fun showQuantityDialog(produkt: Produkt) {
        // 1. Bezpieczne sprawdzenie stanu (używamy ?. bezpiecznika)
        val idProduktu = produkt.id ?: return

        if (produkt.stanMagazynowy <= 0 && !idProduktu.startsWith("KOL_")) {
            AlertDialog.Builder(requireContext())
                .setTitle("Brak na magazynie")
                .setMessage("Produkt ${produkt.nazwa} jest obecnie niedostępny.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val domyslnaIlosc = produkt.opakowanie.split(" ")[0].toDoubleOrNull() ?: 1.0

        val input = EditText(requireContext()).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(domyslnaIlosc.toString())
            setSelection(text.length)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Dodaj do zamówienia")
            .setView(input)
            .setPositiveButton("Dodaj") { _, _ ->
                val qty = input.text.toString().toDoubleOrNull() ?: 0.0

                if (qty > 0) {
                    val isColor = idProduktu.startsWith("KOL_")

                    val orderItem = if (isColor) {
                        // Logika dla KOLORU
                        val cleanId = idProduktu.replace("KOL_", "").toIntOrNull()
                        OrderItemRecord(
                            produktId = null,
                            kolorId = cleanId,
                            ilosc = qty,
                            nazwa = produkt.nazwa,
                            opakowanie = "",
                            cenaZastosowana = 0.0
                        )
                    } else {
                        // Logika dla PRODUKTU
                        OrderItemRecord(
                            produktId = idProduktu,
                            kolorId = null,
                            ilosc = qty,
                            nazwa = produkt.nazwa,
                            opakowanie = produkt.opakowanie,
                            cenaZastosowana = produkt.cena
                        )
                    }

                    CartManager.items.add(orderItem)
                    Toast.makeText(context, "Dodano: ${produkt.nazwa}", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }
}