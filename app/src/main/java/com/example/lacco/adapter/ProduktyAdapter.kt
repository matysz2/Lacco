package com.example.lacco.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.data.Produkt // Added import for Produkt

class ProduktyAdapter(
    private var produkty: List<Produkt>,
    private val onItemClick: (Produkt) -> Unit
) : RecyclerView.Adapter<ProduktyAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNazwa: TextView = view.findViewById(R.id.tvNazwaProduktu)
        val tvOpakowanie: TextView = view.findViewById(R.id.tvOpakowanieInfo)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_produkt_wybor, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val produkt = produkty[position]
        holder.tvNazwa.text = produkt.nazwa
        holder.tvOpakowanie.text = "Opakowanie: ${produkt.opakowanie} kg/l"

        holder.itemView.setOnClickListener { onItemClick(produkt) }
    }

    override fun getItemCount() = produkty.size

    fun updateData(nowaLista: List<Produkt>) {
        produkty = nowaLista
        notifyDataSetChanged()
    }
}