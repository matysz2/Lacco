package com.example.lacco.data

import com.example.lacco.internet.OrderItemRecord

// Tak powinien wyglądać CartManager.kt
object CartManager {
    val items: MutableList<OrderItemRecord> = mutableListOf()

    fun clear() {
        items.clear()
    }
    // W CartManager.kt
    fun addItems(newItems: List<OrderItemRecord>) {
        items.addAll(newItems)
    }
}