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
import com.example.lacco.data.OrderItem

class CartAdapter(
    private val items: MutableList<OrderItem>,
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
        holder.etQty.setText(item.ilosc.toString())

        holder.etQty.addTextChangedListener {
            item.ilosc = it.toString().toDoubleOrNull() ?: 0.0
        }

        holder.btnDelete.setOnClickListener { onRemove(holder.adapterPosition) }
    }

    override fun getItemCount() = items.size
}