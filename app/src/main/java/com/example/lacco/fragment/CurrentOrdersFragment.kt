package com.example.lacco.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.lacco.R
import com.example.lacco.adapter.OrdersAdapter
import com.example.lacco.internet.OrderWithClient
import com.example.lacco.internet.SupabaseManager
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
// DODAJ layout do konstruktora klasy
class CurrentOrdersFragment : Fragment(R.layout.fragment_orders_list) {

    private lateinit var adapter: OrdersAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var layoutEmpty: View

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Teraz findViewById na pewno znajdzie te widoki w R.layout.fragment_current_orders
        val rv = view.findViewById<RecyclerView>(R.id.rvOrders)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        layoutEmpty = view.findViewById(R.id.layoutEmpty)

        adapter = OrdersAdapter { orderWithClient ->
            showOrderDetails(orderWithClient)
        }

        rv.adapter = adapter
        swipeRefresh.setOnRefreshListener { loadOrders() }
        loadOrders()
    }

    private fun loadOrders() {
        viewLifecycleOwner.lifecycleScope.launch {
            swipeRefresh.isRefreshing = true
            try {
                // 1. Pobieramy ID aktualnie zalogowanego handlowca z Supabase Auth
                val currentUserId = SupabaseManager.client.auth.currentUserOrNull()?.id

                if (currentUserId != null) {
                    // 2. Wywołujemy nową wersję funkcji, która przyjmuje handlowiecId
                    val data = SupabaseManager.getActiveOrdersForHandlowiec(currentUserId)
                    adapter.submitList(data)
                    layoutEmpty.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
                } else {
                    Toast.makeText(context, "Błąd autoryzacji. Zaloguj się ponownie.", Toast.LENGTH_LONG).show()
                }

            } catch (e: Exception) {
                android.util.Log.e("LACCO_DEBUG", "Błąd ładowania: ${e.message}")
                Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun showOrderDetails(data: OrderWithClient) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val items = SupabaseManager.getOrderItems(data.order.id ?: "")
                val sumaCalkowitaNetto = items.sumOf { it.wartoscNetto ?: 0.0 }

                val details = if (items.isEmpty()) {
                    "Brak pozycji."
                } else {
                    items.joinToString("\n") { item ->
                        // 1. USTALANIE NAZWY: Jeśli produktId jest null, to znaczy że to KOLOR
                        val isColor = item.kolorId != null
                        val nazwaWyswietlana = if (isColor) {
                            item.nazwa ?: "Kolor nieznany"
                        } else {
                            item.produkty?.nazwa ?: item.nazwa ?: "Produkt nieznany"
                        }

                        // 2. USTALANIE JEDNOSTKI: Dla kolorów zawsze KG, dla produktów z relacji
                        val jednostka = if (isColor) "KG" else (item.produkty?.jm ?: "szt.")

                        val wNetto = item.wartoscNetto ?: 0.0

                        "• $nazwaWyswietlana\n  Ilość: ${item.ilosc} $jednostka | Suma: ${"%.2f".format(wNetto)} zł\n"
                    }
                }

                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Zamówienie nr ${data.order.numer_zamowienia ?: "---"}")
                    .setMessage("Klient: ${data.klientNazwa}\n" +
                            "Status: ${data.order.status}\n\n" +
                            "Pozycje:\n$details\n" +
                            "--------------------------\n" +
                            "ŁĄCZNIE NETTO: ${"%.2f".format(sumaCalkowitaNetto)} zł")
                    .setPositiveButton("Zamknij", null)
                    .show()

            } catch (e: Exception) {
                Toast.makeText(context, "Błąd pobierania szczegółów: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}