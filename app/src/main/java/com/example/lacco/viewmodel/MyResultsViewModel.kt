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
import java.time.temporal.TemporalAdjusters.previous
import java.util.concurrent.ThreadLocalRandom.current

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

    // --- GŁÓWNA FUNKCJA POBIERANIA ---
    fun fetchResults() {
        viewModelScope.launch {
            try {
                val userId = SupabaseManager.getCurrentUserId() ?: run {
                    Log.e("Lacco_Debug", "Brak ID użytkownika. Nie można pobrać wyników.")
                    _errorMessage.postValue("Błąd: Brak ID użytkownika.")
                    return@launch
                }
                val now = LocalDate.now()
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

                // Daty dla bieżącego miesiąca
                val currentStart = now.withDayOfMonth(1).format(formatter)
                val currentEnd = now.withDayOfMonth(now.lengthOfMonth()).format(formatter)

                // 2. Daty dla LUTEGO (Poprzedni) - KLUCZOWA POPRAWKA
                val lastMonth = LocalDate.now().minusMonths(1)
                val prevStart = lastMonth.withDayOfMonth(1).toString() // 2026-02-01
                val prevEnd = lastMonth.withDayOfMonth(lastMonth.lengthOfMonth()).toString() // 2026-02-28

                Log.d("Lacco_Debug", "Pobieram dane dla użytkownika: $userId od $currentStart do $currentEnd")

                // Pobieranie podsumowania sprzedaży dla bieżącego i poprzedniego miesiąca
                val currentSummaryFromSupabase = SupabaseManager.getSalesSummary(userId, currentStart, currentEnd)
                Log.d("Lacco_Debug", "currentSummaryFromSupabase: $currentSummaryFromSupabase")

                val prevSummaryFromSupabase = SupabaseManager.getSalesSummary(userId, prevStart, prevEnd)
                Log.d("Lacco_Debug", "prevSummaryFromSupabase: $prevSummaryFromSupabase")

                // Obliczanie dynamiki na podstawie wartości z SupabaseManager
                val currentSum = currentSummaryFromSupabase.totalTurnover
                val prevSum = prevSummaryFromSupabase.totalTurnover
                val dynamicsLabel = calculateDynamics(currentSum, prevSum)
                Log.d("Lacco_Debug", "Obliczona dynamika: $dynamicsLabel (Bieżąca suma: $currentSum, Poprzednia suma: $prevSum)")

                _currentMonthSalesSummary.postValue(
                    currentSummaryFromSupabase.copy(growthPercentage = dynamicsLabel)
                )
                Log.d("Lacco_Debug", "Ustawiono summary: $currentSummaryFromSupabase")
                _previousMonthSalesSummary.postValue(prevSummaryFromSupabase)
                Log.d("Lacco_Debug", "Ustawiono _previousMonthSalesSummary: ${_previousMonthSalesSummary.value}")

                val bestClientResult = SupabaseManager.getBestClient(userId, currentStart, currentEnd)
                _bestClient.postValue(bestClientResult)
                Log.d("Lacco_Debug", "Pobrano BestClient: $bestClientResult") // Logujesz wynik z Supabase, nie LiveData

                val topProductResult = SupabaseManager.getTopProduct(userId, currentStart, currentEnd)
                _topProduct.postValue(topProductResult)
                Log.d("Lacco_Debug", "Ustawiono _topProduct: ${_topProduct.value}")

                // Pobieranie odwiedzonych firm
                val visited = SupabaseManager.getVisitedClientsNames(userId, currentStart, currentEnd)
                _visitedCompanies.postValue(visited)
                Log.d("Lacco_Debug", "Ustawiono _visitedCompanies: ${_visitedCompanies.value}")

                Log.d("Lacco_Debug", "Suma Marzec: ${currentSummaryFromSupabase.totalTurnover}, Suma Luty: ${prevSummaryFromSupabase.totalTurnover}, Dynamika: $dynamicsLabel")

            } catch (e: Exception) {
                _errorMessage.postValue("Błąd: ${e.message}")
                Log.e("Lacco_Debug", "Błąd w fetchResults: ${e.message}", e)
            }
        }
    }

    // --- FUNKCJE POMOCNICZE (OBLICZENIA) ---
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
    }
