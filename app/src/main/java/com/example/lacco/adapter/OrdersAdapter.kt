package com.example.lacco.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.internet.OrderWithClient
import java.text.SimpleDateFormat
import java.util.*

class OrdersAdapter(private val onClick: (OrderWithClient) -> Unit) :
    ListAdapter<OrderWithClient, OrdersAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNumber: TextView = view.findViewById(R.id.tvOrderNumber)
        val tvStatus: TextView = view.findViewById(R.id.tvOrderStatus)
        val tvCustomer: TextView = view.findViewById(R.id.tvCustomerName)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvTotal: TextView = view.findViewById(R.id.tvOrderTotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val order = item.order

        // 1. Numer zamówienia - perspektywiczny format roczny
        holder.tvNumber.text = order.numer_zamowienia?.let { "ZAM/2026/$it" }
            ?: "ZAM/TEMP/${order.id?.toString()?.take(5)}"

        // 2. Klient i Kwota Brutto
        holder.tvCustomer.text = item.klientNazwa
        holder.tvTotal.text = String.format("%.2f PLN", order.sumaBrutto)

        // 3. Data (sformatowana do dd.MM.yyyy)
        holder.tvDate.text = formatujDate(order.created_at)

        // 4. Logika statusu - zarządzanie kolorami (Zarządzanie Wizualne)
        val statusText = order.status?.uppercase() ?: "NIEZNANY"
        holder.tvStatus.text = statusText

        val statusColor = when (statusText) {
            "NOWE" -> Color.parseColor("#FF9800")       // Pomarańczowy - wymaga uwagi
            "W TRAKCIE" -> Color.parseColor("#2196F3")  // Niebieski - w procesie
            "ZREALIZOWANE", "GOTOWE", "DO ODBIORU" -> Color.parseColor("#4CAF50") // Zielony - sukces
            "ANULOWANE" -> Color.parseColor("#F44336")  // Czerwony - błąd/rezygnacja
            else -> Color.GRAY
        }
        holder.tvStatus.setTextColor(statusColor)

        // 5. Obsługa kliknięcia (przejście do szczegółów)
        holder.itemView.setOnClickListener { onClick(item) }
    }

    /**
     * Formatuje datę z ISO (Supabase) na czytelny format polski.
     */
    private fun formatujDate(isoString: String?): String {
        if (isoString == null) return "---"
        return try {
            // Supabase zwraca format ISO8601, np. 2026-03-16T21:00:00
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val date = parser.parse(isoString)
            formatter.format(date ?: Date())
        } catch (e: Exception) {
            // Fallback: jeśli parser zawiedzie, bierzemy pierwsze 10 znaków (data bez godziny)
            isoString.take(10)
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<OrderWithClient>() {
        override fun areItemsTheSame(oldItem: OrderWithClient, newItem: OrderWithClient) =
            oldItem.order.id == newItem.order.id

        override fun areContentsTheSame(oldItem: OrderWithClient, newItem: OrderWithClient) =
            oldItem == newItem
    }
}