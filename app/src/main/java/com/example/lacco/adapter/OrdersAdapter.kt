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
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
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
        if (isoString.isNullOrBlank()) return "---"
        return try {
            // OffsetDateTime automatycznie rozumie format ISO8601 z Supabase (z 'Z' lub offsetem)
            val odt = OffsetDateTime.parse(isoString)
            val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.getDefault())
            odt.format(formatter)
        } catch (e: Exception) {
            // Fallback: jeśli to prosty string bez strefy, próbujemy LocalDateTime
            try {
                val ldt = LocalDateTime.parse(isoString)
                ldt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
            } catch (e2: Exception) {
                // Ostateczny ratunek: wycinamy RRRR-MM-DD i zamieniamy na DD.MM.RRRR
                if (isoString.length >= 10) {
                    val parts = isoString.take(10).split("-")
                    if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else isoString.take(10)
                } else isoString ?: "---"
            }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<OrderWithClient>() {
        override fun areItemsTheSame(oldItem: OrderWithClient, newItem: OrderWithClient) =
            oldItem.order.id == newItem.order.id

        override fun areContentsTheSame(oldItem: OrderWithClient, newItem: OrderWithClient) =
            oldItem == newItem
    }
}