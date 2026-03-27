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
import java.util.Locale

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
     * Gwarantuje szczelność przedziałów czasowych dla miesięcy.
     */
    fun fetchResults() {
        viewModelScope.launch {
            try {
                val userId = SupabaseManager.getCurrentUserId() ?: run {
                    Log.e("Lacco_Debug", "Brak ID użytkownika - przerywam ładowanie.")
                    _errorMessage.postValue("Błąd: Sesja wygasła.")
                    return@launch
                }

                val today = LocalDate.now()

                // --- UŻYCIE TWOJEJ FUNKCJI getMonthRange ---
                val (currentStart, currentEnd) = getMonthRange(today)
                val (prevStart, prevEnd) = getMonthRange(today.minusMonths(1))

                Log.d("Lacco_Debug", "Pobieranie danych: Bieżący ($currentStart - $currentEnd), Poprzedni ($prevStart - $prevEnd)")

                // --- POBIERANIE DANYCH GŁÓWNYCH ---
                val currentSummary = SupabaseManager.getSalesSummary(userId, currentStart, currentEnd)
                val prevSummary = SupabaseManager.getSalesSummary(userId, prevStart, prevEnd)

                // Obliczanie dynamiki (Growth)
                val growthString = calculateGrowth(currentSummary.totalTurnover, prevSummary.totalTurnover)

                Log.d("Lacco_Final_Check", "MARZEC: ${currentSummary.totalTurnover} | LUTY: ${prevSummary.totalTurnover}")

                // Publikacja danych do UI
                _currentMonthSalesSummary.postValue(currentSummary.copy(
                    growthPercentage = growthString
                ))
                _previousMonthSalesSummary.postValue(prevSummary)

                // --- POBIERANIE STATYSTYK SZCZEGÓŁOWYCH ---
                val bestClientResult = SupabaseManager.getBestClient(userId, currentStart, currentEnd)
                _bestClient.postValue(bestClientResult)

                val topProductResult = SupabaseManager.getTopProduct(userId, currentStart, currentEnd)
                _topProduct.postValue(topProductResult)

                val visited = try {
                    SupabaseManager.getVisitedClientsNames(userId, currentStart, currentEnd)
                } catch (e: Exception) {
                    Log.e("Lacco_Debug", "Błąd przy getVisitedClientsNames: ${e.message}")
                    emptyList<String>()
                }
                _visitedCompanies.postValue(visited)

                val goals = SupabaseManager.getUserGoals(userId)
                _userGoals.postValue(goals)

                Log.d("Lacco_Debug", "Proces fetchResults zakończony. Dynamika: $growthString")

            } catch (e: Exception) {
                Log.e("Lacco_Debug", "Błąd krytyczny w fetchResults: ${e.message}", e)
                _errorMessage.postValue("Wystąpił błąd podczas odświeżania danych.")
            }
        }
    }

    // Twoja funkcja pomocnicza (upewnij się, że jest wewnątrz ViewModelu)
    private fun getMonthRange(date: LocalDate): Pair<String, String> {
        val start = date.withDayOfMonth(1).toString() // LocalDate.toString() zwraca format YYYY-MM-DD
        val end = date.withDayOfMonth(date.lengthOfMonth()).toString()
        return Pair(start, end)
    }
    /**
     * Precyzyjne obliczanie dynamiki wzrostu (Growth %).
     */
    private fun calculateGrowth(currentTurnover: Double, previousTurnover: Double): String {
        // LOGUJEMY CO WPADA DO ŚRODKA
        Log.d("Lacco_Growth_Debug", "Current: $currentTurnover, Previous: $previousTurnover")

        if (previousTurnover <= 0.0) {
            return if (currentTurnover > 0.0) "+100%" else "0,0%"
        }

        val growth = ((currentTurnover - previousTurnover) / previousTurnover) * 100

        // Jeśli różnica jest mniejsza niż 0.1, a nie jest zerem,
        // formatowanie %.1f może zaokrąglić to do 0,0%
        if (growth > 0 && growth < 0.1) return "+0,1%"
        if (growth < 0 && growth > -0.1) return "-0,1%"

        val sign = if (growth > 0) "+" else ""

        return String.format(Locale("pl", "PL"), "%s%.1f%%", sign, growth)
    }
}