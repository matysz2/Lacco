package com.example.lacco.data
import kotlinx.serialization.Serializable

class Order {

    @Serializable
    data class Order(
        val klient_id: String,
        val status: String = "Nowe",
        val suma_brutto: Double,
        val uwagi: String, // To pole 'Nawiąż' lub dodatkowy komentarz
        val handlowiec_id:String,
        val handlowiec_nazwa:String,
        val numer_zamowienia:String? = null,
        val created_at:String? = null,
        val updated_at:String? = null
    )

    @Serializable
    data class OrderPosition(
        val zamowiej_id: String, // Klucz obcy do Zamowienia
        val produkt_id: String,
        val ilosc: Double,
        val cena_zastosowana: Double,
        val nazwa: String,
        val opakowanie: String

    )
}