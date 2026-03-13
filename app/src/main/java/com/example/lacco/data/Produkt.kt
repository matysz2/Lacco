package com.example.lacco.data

data class Produkt(
    val id: String,
    val nazwa: String,
    val cena: Double,
    val opakowanie: String,
    val stanMagazynowy: Double = 0.0
)