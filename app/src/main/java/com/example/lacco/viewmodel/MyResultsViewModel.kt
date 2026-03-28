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

                // Obliczanie dynamiki (Growth) i statusu
                val (growthString, statusText) = calculateGrowth(currentSummary.totalTurnover, prevSummary.totalTurnover)

                Log.d("Lacco_Final_Check", "MARZEC: ${currentSummary.totalTurnover} | LUTY: ${prevSummary.totalTurnover}")

                // Publikacja danych do UI
                _currentMonthSalesSummary.postValue(currentSummary.copy(
                    growthPercentage = growthString,
                    statusText = statusText 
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
    private fun getMonthRange(date: LocalDate): Pair<String, String> {
        val today = LocalDate.now()
        val start = date.withDayOfMonth(1).toString()

        // Logika: Jeśli sprawdzamy obecny miesiąc, zakończ na 'dzisiaj'.
        // Jeśli sprawdzamy przeszły miesiąc, zakończ na tym samym dniu co dziś (MTD).
        val end = if (date.month == today.month && date.year == today.year) {
            today.toString()
        } else {
            // Porównanie Month-to-Date dla poprzednich miesięcy
            val dayToCompare = minOf(today.dayOfMonth, date.lengthOfMonth())
            date.withDayOfMonth(dayToCompare).toString()
        }

        return Pair(start, end)
    }
    private fun calculateGrowth(currentTurnover: Double, previousTurnover: Double): Pair<String, String> {
        Log.d("Lacco_Growth_Debug", "Current: $currentTurnover, Previous: $previousTurnover")

        var statusText = "Brak zmian" // Domyślny status

        if (previousTurnover <= 0.0) {
            statusText = if (currentTurnover > 0.0) "Wzrost" else "Brak zmian"
            return Pair(if (currentTurnover > 0.0) "▲ +100%" else "0,0%", statusText)
        }

        val growth = ((currentTurnover - previousTurnover) / previousTurnover) * 100

        val formattedGrowth: String
        if (growth > 0 && growth < 0.1) {
            formattedGrowth = "+0,1%"
            statusText = "Wzrost"
        } else if (growth < 0 && growth > -0.1) {
            formattedGrowth = "-0,1%"
            statusText = "Spadek"
        } else {
            val sign = if (growth > 0) "+" else ""
            formattedGrowth = String.format(Locale("pl", "PL"), "%s%.1f%%", sign, growth)
            statusText = if (growth > 0) "Wzrost" else if (growth < 0) "Spadek" else "Brak zmian"
        }

        val finalGrowthString = if (growth > 0) "▲ $formattedGrowth" else "▼ $formattedGrowth"
        return Pair(finalGrowthString, statusText)
    }
}