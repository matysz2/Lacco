package com.example.lacco.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lacco.data.ClientSales
import com.example.lacco.data.OrderWithItemsAndClient
import com.example.lacco.data.ProductSalesItem
import com.example.lacco.data.SalesSummary
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MyResultsViewModel : ViewModel() {

    private val _currentMonthSalesSummary = MutableLiveData<SalesSummary>()
    val currentMonthSalesSummary: LiveData<SalesSummary> = _currentMonthSalesSummary

    private val _previousMonthSalesSummary = MutableLiveData<SalesSummary>()
    val previousMonthSalesSummary: LiveData<SalesSummary> = _previousMonthSalesSummary

    private val _bestClient = MutableLiveData<ClientSales?>()
    val bestClient: LiveData<ClientSales?> = _bestClient

    private val _topProduct = MutableLiveData<ProductSalesItem?>()
    val topProduct: LiveData<ProductSalesItem?> = _topProduct

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage


    private val _visitedCompanies = MutableLiveData<List<String>>()
    val visitedCompanies: LiveData<List<String>> = _visitedCompanies

    fun fetchResults() {
        viewModelScope.launch {
            val userId = SupabaseManager.getCurrentUserId()
            if (userId == null) {
                _errorMessage.postValue("Błąd: Użytkownik nie jest zalogowany.")
                return@launch
            }

            val now = LocalDate.now()
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

            // --- DANE BIEŻĄCEGO MIESIĄCA (MARZEC) ---
            val currentStart = now.withDayOfMonth(1).format(formatter)
            val currentEnd = now.withDayOfMonth(now.lengthOfMonth()).format(formatter)

            Log.d("Lacco_Debug", "Pobieram Marzec: $currentStart do $currentEnd")

            // 1. Pobieramy zamówienia i wizyty (licznik)
            val currentOrders = SupabaseManager.getSalesDataForPeriod(userId, currentStart, currentEnd)
            val currentVisitsCount = SupabaseManager.getVisitCount(userId, currentStart, currentEnd)

            // 2. NOWOŚĆ: Pobieramy listę nazw firm odwiedzonych w tym miesiącu
            val companies = SupabaseManager.getVisitedClientsNames(userId, currentStart, currentEnd)
            _visitedCompanies.postValue(companies) // To LiveData obsłużysz w Activity

            // 3. Składamy podsumowanie bieżące
            val currentSummary = calculateSalesSummary(currentOrders).copy(
                visitCount = currentVisitsCount
            )

            _currentMonthSalesSummary.postValue(currentSummary)
            _bestClient.postValue(findBestClient(currentOrders))
            _topProduct.postValue(findTopProduct(currentOrders))


            // --- DANE POPRZEDNIEGO MIESIĄCA (LUTY) ---
            // Pobieramy je TYLKO do celów porównawczych (strzałki trendu ▲/▼)
            val prevMonth = now.minusMonths(1)
            val prevStart = prevMonth.withDayOfMonth(1).format(formatter)
            val prevEnd = prevMonth.withDayOfMonth(prevMonth.lengthOfMonth()).format(formatter)

            val prevOrders = SupabaseManager.getSalesDataForPeriod(userId, prevStart, prevEnd)
            val prevVisitsCount = SupabaseManager.getVisitCount(userId, prevStart, prevEnd)

            val prevSummary = calculateSalesSummary(prevOrders).copy(
                visitCount = prevVisitsCount
            )

            // Wysyłamy, aby funkcja calculateTrend() w Activity miała punkt odniesienia
            _previousMonthSalesSummary.postValue(prevSummary)
        }
    }
    private fun calculateSalesSummary(orders: List<OrderWithItemsAndClient>): SalesSummary {
        var totalTurnover = 0.0
        var totalMass = 0.0

        orders.forEach { order ->
            totalTurnover += order.sumaBrutto ?: 0.0
            order.items.forEach { item ->
                totalMass += item.ilosc
            }
        }
        return SalesSummary(totalTurnover, totalMass)
    }

    private fun findBestClient(orders: List<OrderWithItemsAndClient>): ClientSales? {
        return orders.groupBy { it.klientId } // Group by client ID
            .map { (klientId, clientOrders) ->
                ClientSales(
                    clientId = klientId,
                    clientName = clientOrders.first().clientName,
                    totalSales = clientOrders.sumOf { it.sumaBrutto ?: 0.0 }
                )
            }
            .maxByOrNull { it.totalSales }
    }

    private fun findTopProduct(orders: List<OrderWithItemsAndClient>): ProductSalesItem? {
        return orders.flatMap { it.items }
            .groupBy { it.nazwa ?: "Nieznany Produkt" } // Group by product name
            .map { (productName, items) ->
                // product ID is optional, using first item's product ID for now
                ProductSalesItem(
                    productId = items.first().produktId ?: "unknown",
                    productName = productName,
                    totalQuantitySold = items.sumOf { it.ilosc }
                )
            }
            .maxByOrNull { it.totalQuantitySold }
    }
}