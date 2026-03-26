package com.example.lacco.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lacco.data.ClientSales
import com.example.lacco.data.ProductSalesItem
import com.example.lacco.data.SalesSummary
import com.example.lacco.internet.SalesGoal
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MyResultsViewModel : ViewModel() {

    // --- STRUKTURA LIVEDATA ---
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

    private val _userGoals = MutableLiveData<SalesGoal>()
    val userGoals: LiveData<SalesGoal> = _userGoals

    /**
     * Główna funkcja pobierająca wyniki.
     * Porównuje okres od 1. dnia br. miesiąca do dziś z analogicznym okresem miesiąca poprzedniego.
     */
    fun fetchResults() {
        viewModelScope.launch {
            try {
                val userId = SupabaseManager.getCurrentUserId() ?: run {
                    Log.e("Lacco_Debug", "Brak ID użytkownika.")
                    _errorMessage.postValue("Błąd: Brak ID użytkownika.")
                    return@launch
                }

                val now = LocalDate.now()
                val currentDay = now.dayOfMonth
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

                // 1. Definicja okresów (Bieżący vs Poprzedni Like-for-Like)
                val currentStart = now.withDayOfMonth(1).format(formatter)
                val currentEnd = now.format(formatter)

                val lastMonth = now.minusMonths(1)
                val prevStart = lastMonth.withDayOfMonth(1).format(formatter)

                // Obsługa różnej liczby dni w miesiącach (np. 31 marca -> 28 lutego)
                val maxDayInPrevMonth = lastMonth.lengthOfMonth()
                val targetPrevDay = if (currentDay > maxDayInPrevMonth) maxDayInPrevMonth else currentDay
                val prevEnd = lastMonth.withDayOfMonth(targetPrevDay).format(formatter)

                Log.d("Lacco_Debug", "Pobieranie danych dla: $userId")
                Log.d("Lacco_Debug", "Okres bieżący: $currentStart - $currentEnd")
                Log.d("Lacco_Debug", "Okres poprzedni: $prevStart - $prevEnd")

                // 2. Pobieranie podsumowań z Supabase (PLN i KG)
                val currentSummary = SupabaseManager.getSalesSummary(userId, currentStart, currentEnd)
                val prevSummary = SupabaseManager.getSalesSummary(userId, prevStart, prevEnd)

                // 3. Obliczanie dynamiki (Trendu)
                val dynamicsMoney = calculateDynamics(currentSummary.totalTurnover, prevSummary.totalTurnover)
                val dynamicsMass = calculateDynamics(currentSummary.totalMass, prevSummary.totalMass)

                val trendLabel = "Dynamika (vs poprz. mies.): PLN $dynamicsMoney | KG $dynamicsMass"

                // 4. Publikacja wyników sprzedaży
                _currentMonthSalesSummary.postValue(
                    currentSummary.copy(growthPercentage = trendLabel)
                )
                _previousMonthSalesSummary.postValue(prevSummary)

                // 5. Pobieranie dodatkowych statystyk (Najlepszy klient, produkt, wizyty)
                val bestClientResult = SupabaseManager.getBestClient(userId, currentStart, currentEnd)
                _bestClient.postValue(bestClientResult)

                val topProductResult = SupabaseManager.getTopProduct(userId, currentStart, currentEnd)
                _topProduct.postValue(topProductResult)

                val visited = SupabaseManager.getVisitedClientsNames(userId, currentStart, currentEnd)
                _visitedCompanies.postValue(visited)

                // 6. Pobieranie celów sprzedażowych (jeśli funkcja istnieje w SupabaseManager)
                // Zakładam, że masz taką metodę, skoro była w pierwotnej strukturze
                try {
                    val goals = SupabaseManager.getUserGoals(userId)
                    _userGoals.postValue(goals)
                } catch (e: Exception) {
                    Log.w("Lacco_Debug", "Nie udało się pobrać celów: ${e.message}")
                }

                Log.d("Lacco_Debug", "Dane odświeżone pomyślnie. $trendLabel")

            } catch (e: Exception) {
                _errorMessage.postValue("Błąd połączenia z serwerem.")
                Log.e("Lacco_Debug", "Błąd w fetchResults: ${e.message}", e)
            }
        }
    }

    /**
     * Oblicza procentowy wzrost lub spadek między dwoma wartościami.
     */
    private fun calculateDynamics(current: Double, previous: Double): String {
        return when {
            previous <= 0.0 -> if (current > 0.0) "+100%" else "0,0%"
            else -> {
                val growth = ((current - previous) / previous) * 100
                val sign = if (growth > 0) "+" else ""
                "$sign${String.format("%.1f", growth)}%"
            }
        }
    }

    /**
     * Czyści komunikaty o błędach.
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}