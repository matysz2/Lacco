package com.example.lacco.data

import kotlinx.serialization.Serializable

@Serializable
data class OrderItem(
    val produktId: String,       // Zmienione z id
    val nazwa: String,
    var ilosc: Double,           // Musi być var (zmienialiśmy to wcześniej)
    val cenaZastosowana: Double, // Zmienione z cena
    val opakowanie: String? = null
)