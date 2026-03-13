package com.example.blueprint // ZMIEŃ NA SWÓJ PAKIET

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.lacco.R

class HistoryOrdersFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var layoutEmpty: LinearLayout
    // private lateinit var adapter: OrdersHistoryAdapter // Adapter stworzysz w kolejnym kroku

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_orders_list, container, false)

        initViews(view)
        setupRefresh()
        loadHistoryData()

        return view
    }

    private fun initViews(view: View) {
        recyclerView = view.findViewById(R.id.rvOrders)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        layoutEmpty = view.findViewById(R.id.layoutEmpty)

        recyclerView.layoutManager = LinearLayoutManager(context)
    }

    private fun setupRefresh() {
        swipeRefresh.setOnRefreshListener {
            loadHistoryData()
        }
    }

    private fun loadHistoryData() {
        swipeRefresh.isRefreshing = true

        // Tutaj wyślesz zapytanie do Supabase / n8n
        // SELECT * FROM zamowienia WHERE status IN ('zrealizowane', 'anulowane')

        // Symulacja zakończenia ładowania
        swipeRefresh.isRefreshing = false

        // Przykład obsługi pustego stanu:
        // if (historyList.isEmpty()) layoutEmpty.visibility = View.VISIBLE
        // else layoutEmpty.visibility = View.GONE
    }
}