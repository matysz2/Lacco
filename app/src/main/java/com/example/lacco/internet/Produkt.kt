package com.example.lacco.internet

import android.annotation.SuppressLint
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class Product(
    val id: Int? = null,
    @SerialName("kod_produktu") val kod: String,
    val nazwa: String? = null,
    val jm: String? = null,
    val opakowanie: Double? = null, // To pole z bazy!
    @SerialName("cena_produktu") val cena: Double? = null
)

data class ColorRecipe(
    val id: Int? = null,
    @SerialName("kod_koloru") val kod_koloru: String,
    @SerialName("nazwa_koloru") val nazwa_koloru: String,
    @SerialName("cena_za_kg") val cena_za_kg: Double,
    val grupa_cenowa: String? = null,
    val jm: String? = "KG"
)