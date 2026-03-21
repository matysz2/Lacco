package com.example.lacco.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CustomerPrice(
    val id: String? = null,
    @SerialName("klient_id")
    val klientId: Int,
    @SerialName("produkt_id")
    val produktId: String,
    @SerialName("cena_specjalna")
    val cenaSpecjalna: Double
)