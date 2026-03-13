package com.example.lacco.data

// Tak powinien wyglądać CartManager.kt
object CartManager {
    val items: MutableList<OrderItem> = mutableListOf()

    fun clear() {
        items.clear()
    }
}