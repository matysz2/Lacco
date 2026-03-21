package com.example.lacco.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.internet.OrderItemRecord

class CartAdapter(
    private val items: MutableList<OrderItemRecord>,
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvName: TextView = v.findViewById(R.id.tvCartItemName)
        val tvUnit: TextView = v.findViewById(R.id.tvCartItemUnit)
        val etQty: EditText = v.findViewById(R.id.etCartItemQty)
        val btnDelete: ImageButton = v.findViewById(R.id.btnRemoveItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return ViewHolder(v)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        holder.tvName.text = item.nazwa
        holder.tvUnit.text = item.opakowanie

        // Blokujemy chwilowo listener, aby uniknąć pętli przy ustawianiu tekstu
        holder.etQty.text = null
        holder.etQty.setText(item.ilosc.toString())

        holder.etQty.addTextChangedListener { text ->
            val newQty = text.toString().toDoubleOrNull() ?: 0.0
            val currentPos = holder.adapterPosition

            // Sprawdzamy, czy pozycja jest poprawna w momencie edycji
            if (currentPos != RecyclerView.NO_POSITION) {
                // Rozwiązanie problemu 'val cannot be reassigned':
                // Tworzymy kopię obiektu z nową ilością i podmieniamy w liście
                val updatedItem = items[currentPos].copy(ilosc = newQty)
                items[currentPos] = updatedItem

                // Opcjonalnie: Tutaj możesz powiadomić Activity o zmianie sumy zamówienia
            }
        }

        holder.btnDelete.setOnClickListener {
            val currentPos = holder.adapterPosition
            if (currentPos != RecyclerView.NO_POSITION) {
                onRemove(currentPos)
            }
        }
    }

    override fun getItemCount() = items.size
}