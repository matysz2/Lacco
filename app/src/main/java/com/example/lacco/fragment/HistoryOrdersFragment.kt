package com.example.lacco.fragment // Upewnij się, że pakiet jest poprawny

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.lacco.R
import com.example.lacco.adapter.OrdersAdapter
import com.example.lacco.internet.OrderWithClient
import com.example.lacco.internet.SupabaseManager
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch

class HistoryOrdersFragment : Fragment(R.layout.fragment_orders_list) {

    private lateinit var adapter: OrdersAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var layoutEmpty: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<RecyclerView>(R.id.rvOrders)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        layoutEmpty = view.findViewById(R.id.layoutEmpty)

        // Reużywamy ten sam adapter co w bieżących zamówieniach
        adapter = OrdersAdapter { orderWithClient ->
            showOrderDetails(orderWithClient)
        }

        rv.layoutManager = LinearLayoutManager(context)
        rv.adapter = adapter

        swipeRefresh.setOnRefreshListener { loadHistoryData() }

        loadHistoryData()
    }

    private fun loadHistoryData() {
        viewLifecycleOwner.lifecycleScope.launch {
            swipeRefresh.isRefreshing = true
            try {
                val currentUserId = SupabaseManager.client.auth.currentUserOrNull()?.id
                if (currentUserId != null) {
                    val data = SupabaseManager.getHistoryOrdersForHandlowiec(currentUserId)
                    adapter.submitList(data)
                    layoutEmpty.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
                }
            } catch (e: Exception) {
                android.util.Log.e("LACCO_DEBUG", "Błąd historii: ${e.message}")
                Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                swipeRefresh.isRefreshing = false
            }
        }
    }

    private fun showOrderDetails(data: OrderWithClient) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val items = SupabaseManager.getOrderItems(data.order.id ?: "")
                val details = if (items.isEmpty()) "Brak pozycji." else {
                    items.joinToString("\n") { item ->
                        val isColor = item.kolorId != null
                        val nazwa = if (isColor) item.nazwa ?: "Kolor" else item.produkty?.nazwa ?: "Produkt"
                        "• $nazwa - ${item.ilosc} ${if (isColor) "KG" else (item.produkty?.jm ?: "szt.")}"
                    }
                }

                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Zamówienie: ${data.order.numer_zamowienia}")
                    .setMessage("Klient: ${data.klientNazwa}\n\n$details")
                    .setPositiveButton("Zamknij", null)
                    // KLUCZOWY PRZYCISK:
                    .setNeutralButton("Ponów zamówienie") { _, _ ->
                        if (items.isNotEmpty()) {
                            // Przygotowujemy pozycje (czyścimy ID zamówienia i wartości netto)
                            val newItems = items.map { oldItem ->
                                oldItem.copy(
                                    zamowienieId = null,
                                    wartoscNetto = null
                                    // Ceny zostaną przeliczone przez Trigger przy wysyłce
                                )
                            }
                            com.example.lacco.data.CartManager.addItems(newItems)
                            Toast.makeText(requireContext(), "Dodano pozycje do koszyka!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .show()
            } catch (e: Exception) {
                Toast.makeText(context, "Błąd: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}