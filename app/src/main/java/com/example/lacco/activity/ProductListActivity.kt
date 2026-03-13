package com.example.lacco.activity

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.internet.SupabaseManager
import com.example.lacco.data.ProductWithStock
import kotlinx.coroutines.launch
import kotlin.math.min

class ProductListActivity : AppCompatActivity() {

    private lateinit var adapter: ProductAdapter
    private var allProducts = listOf<ProductWithStock>()
    private var currentSearchQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_product_list)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Magazyn i Produkty"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val recyclerView = findViewById<RecyclerView>(R.id.productsRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ProductAdapter(mutableListOf())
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

        loadProducts()
    }

    private fun loadProducts() {
        lifecycleScope.launch {
            try {
                // 1. Pobieramy dane z Supabase
                val products = SupabaseManager.getProductsWithStock()
                allProducts = products

                // 2. Aktualizujemy dane w istniejącym adapterze
                adapter.updateData(products)

                android.util.Log.d("LACCO_DEBUG", "Załadowano ${products.size} produktów")

            } catch (e: Exception) {
                e.printStackTrace()
                val errorDetails = e.localizedMessage ?: e.message ?: "Nieznany błąd serylizacji"
                android.util.Log.e("LACCO_DEBUG", "Szczegóły błędu: $errorDetails")
                Toast.makeText(
                    this@ProductListActivity,
                    "Błąd danych: $errorDetails",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun applyFilters() {
        val filtered = allProducts.filter { product ->
            product.kod_produktu.contains(currentSearchQuery, ignoreCase = true) ||
                    product.nazwa.contains(currentSearchQuery, ignoreCase = true)
        }
        adapter.updateData(filtered)
    }

    inner class ProductAdapter(
        private var products: MutableList<ProductWithStock>
    ) : RecyclerView.Adapter<ProductAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val productCode: TextView = view.findViewById(R.id.productCode)
            val productName: TextView = view.findViewById(R.id.productName)
            val stockLevel: TextView = view.findViewById(R.id.stockLevel)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val product = products[position]

            holder.productCode.text = product.kod_produktu
            holder.productName.text = product.nazwa
            
            val qty = product.iloscDostepna
            holder.stockLevel.text = "$qty ${product.jm}"

            val color = if (qty <= 5) { // Example threshold for low stock
                ContextCompat.getColor(holder.itemView.context, R.color.red_stock_warning)
            } else {
                ContextCompat.getColor(holder.itemView.context, android.R.color.black)
            }
            holder.stockLevel.setTextColor(color)
        }

        override fun getItemCount() = products.size

        fun updateData(newProducts: List<ProductWithStock>) {
            products.clear()
            products.addAll(newProducts)
            notifyDataSetChanged()
        }
    }
}