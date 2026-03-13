package com.example.lacco.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductWithStock(
    val id: String,
    @SerialName("kod_produktu") val kod_produktu: String = "",
    val nazwa: String = "",
    val jm: String = "",
    val cena: Double? = 0.0, // Zmieniono z cena_produ na cena
    val opakowanie: Double? = null,
    @SerialName("stany_magazynowe") val stany: StockInfo? = null
) {
    val iloscDostepna: Double get() = stany?.ilosc_dostepna ?: 0.0
}

@Serializable
data class StockInfo(
    @SerialName("ilosc_dostepna") val ilosc_dostepna: Double = 0.0,
    @SerialName("stan_minimalny") val stan_minimalny: Double = 0.0
)