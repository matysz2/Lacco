package com.example.lacco.data
import kotlinx.serialization.Serializable

class Order {

    @Serializable
    data class Order(
        val klient_id: String,
        val status: String = "Nowe",
        val suma_brutto: Double,
        val uwagi: String // To pole 'Nawiąż' lub dodatkowy komentarz
    )

    @Serializable
    data class OrderPosition(
        val zamowiej_id: String, // Klucz obcy do Zamowienia
        val produkt_id: String,
        val ilosc: Double
    )
}