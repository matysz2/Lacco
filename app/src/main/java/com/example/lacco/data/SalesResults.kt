package com.example.lacco.data

import kotlinx.serialization.Serializable
import com.example.lacco.internet.OrderItemRecord

@Serializable
data class SalesSummary(
    val totalTurnover: Double = 0.0,
    val totalMass: Double = 0.0,
    val visitCount: Int = 0,
    val growthPercentage: String? = null, // Dodano pole dla dynamiki
    val statusText: String? = null // TO POLE MUSI TU BYĆ
)

@Serializable
data class ClientSales(
    val clientId: Int,
    val clientName: String,
    val totalSales: Double
)

@Serializable
data class ProductSalesItem(
    val productId: String, // Assuming product ID is String/UUID
    val productName: String,
    val totalQuantitySold: Double // Assuming 'ilosc' directly maps to quantity/mass
)

// Data class to hold combined order and item data for easier processing
@Serializable
data class OrderWithItemsAndClient(
    val orderId: String,
    val orderNumber: Int?,
    val createdAt: String?,
    val sumaBrutto: Double?,
    val klientId: Int, // Added client ID here
    val clientName: String,
    val handlowiecId: String?,
    val items: List<OrderItemRecord>
)