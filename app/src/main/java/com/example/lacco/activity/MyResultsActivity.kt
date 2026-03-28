package com.example.lacco.activity

import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import com.example.lacco.R
import com.example.lacco.viewmodel.MyResultsViewModel
import com.google.android.material.snackbar.Snackbar
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class MyResultsActivity : AppCompatActivity() {

    // Inicjalizacja ViewModelu - upewnij się, że masz zależności ktx w build.gradle
    private val viewModel: MyResultsViewModel by viewModels()

    // Elementy UI
    private lateinit var toolbar: Toolbar
    private lateinit var scrollView: NestedScrollView
    private lateinit var tvVisitsCurrent: TextView
    private lateinit var tvVisitedCompaniesList: TextView
    private lateinit var tvCurrentTurnover: TextView
    private lateinit var tvTotalMass: TextView
    private lateinit var tvTrendIndicator: TextView
    private lateinit var tvMonthName: TextView
    private lateinit var tvTotalMassMonthName: TextView
    private lateinit var progressBarFinancialGoal: ProgressBar
    private lateinit var tvFinancialProgress: TextView
    private lateinit var progressBarVolumeGoal: ProgressBar
    private lateinit var tvVolumeProgress: TextView
    private lateinit var tvMoMResult: TextView
    private lateinit var tvPreviousMonthName: TextView
    private lateinit var tvBestClient: TextView
    private lateinit var tvTopProduct: TextView
    private lateinit var tvMoMStatus: TextView

    // Formatowanie waluty i liczb (PLN / kg)
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("pl", "PL"))
    private val numberFormat = NumberFormat.getNumberInstance(Locale("pl", "PL"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_results)

        try {
            initViews()
            setupToolbar()
            setStaticTexts()
            setupObservers()

            // WYWOŁANIE METODY Z VIEWMODELU
            viewModel.fetchResults()

        } catch (e: Exception) {
            Log.e("Lacco_Debug", "Błąd inicjalizacji: ${e.message}")
            showError("Nie udało się załadować raportu.")
        }
    }

    private fun initViews() {
        toolbar = findViewById(R.id.toolbar)
        scrollView = findViewById(R.id.scrollView)
        tvCurrentTurnover = findViewById(R.id.tvCurrentTurnover)
        tvTotalMass = findViewById(R.id.tvTotalMass)
        tvTrendIndicator = findViewById(R.id.tvTrendIndicator)
        tvMonthName = findViewById(R.id.tvMonthName)
        tvTotalMassMonthName = findViewById(R.id.tvTotalMassMonthName)
        progressBarFinancialGoal = findViewById(R.id.progressBarFinancialGoal)
        tvFinancialProgress = findViewById(R.id.tvFinancialProgress)
        progressBarVolumeGoal = findViewById(R.id.progressBarVolumeGoal)
        tvVolumeProgress = findViewById(R.id.tvVolumeProgress)
        tvMoMResult = findViewById(R.id.tvMoMResult)
        tvPreviousMonthName = findViewById(R.id.tvPreviousMonthName)
        tvBestClient = findViewById(R.id.tvBestClient)
        tvTopProduct = findViewById(R.id.tvTopProduct)
        tvVisitsCurrent = findViewById(R.id.tvVisitsCurrent)
        tvVisitedCompaniesList = findViewById(R.id.tvVisitedCompaniesList)
        tvMoMStatus = findViewById(R.id.tvMoMStatus)
    }

    private fun setupToolbar() {
        setSupportActionBar(toolbar)
        supportActionBar?.apply {
            title = "Raport Sprzedaży"
            setDisplayHomeAsUpEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back_white_24dp)
        }
    }

    private fun setStaticTexts() {
        val locale = Locale("pl", "PL")
        val now = LocalDate.now()
        val currentMonth = now.format(DateTimeFormatter.ofPattern("MMMM", locale)).replaceFirstChar { it.uppercase() }
        val previousMonth = now.minusMonths(1).format(DateTimeFormatter.ofPattern("MMMM", locale)).replaceFirstChar { it.uppercase() }

        tvMonthName.text = currentMonth
        tvTotalMassMonthName.text = currentMonth
        tvPreviousMonthName.text = previousMonth
    }

    private fun setupObservers() {
        // Obserwowanie głównego podsumowania (Obecny miesiąc)
        viewModel.currentMonthSalesSummary.observe(this) { summary ->
            summary?.let {
                tvCurrentTurnover.text = currencyFormat.format(it.totalTurnover)
                tvTotalMass.text = "${numberFormat.format(it.totalMass)} kg"
                tvVisitsCurrent.text = it.visitCount.toString()

                // --- LOGIKA TRENDU I STATUSU ---
                val trend = it.growthPercentage ?: "0.0%"
                val status = it.statusText ?: "Brak zmian" // Tekst z ViewModelu
                val isNegative = trend.contains("-")

                // Główny wskaźnik trendu (ten ze strzałką)
                tvTrendIndicator.text = trend
                tvTrendIndicator.setTextColor(ContextCompat.getColor(this,
                    if (isNegative) R.color.red_700 else R.color.green_700))

                // Dynamiczna karta MoM (Porównanie miesiąc do miesiąca)
                tvMoMStatus.text = status
                tvMoMStatus.setTextColor(ContextCompat.getColor(this,
                    if (isNegative) R.color.red_700 else R.color.green_700))

                tvMoMResult.text = "Twój wynik jest o $trend ${if (isNegative) "niższy" else "wyższy"} niż w poprzednim miesiącu."

                // Odświeżenie pasków postępu
                val goals = viewModel.userGoals.value
                updateGoals(it.totalTurnover, it.totalMass, goals?.financialGoal ?: 0.0, goals?.volumeGoal ?: 0.0)
            }
        }
        // Obserwowanie celów
        viewModel.userGoals.observe(this) { goals ->
            goals?.let {
                val current = viewModel.currentMonthSalesSummary.value
                updateGoals(current?.totalTurnover ?: 0.0, current?.totalMass ?: 0.0, it.financialGoal, it.volumeGoal)
            }
        }

        // Gwiazdy miesiąca (Klient i Produkt)
        viewModel.bestClient.observe(this) { client ->
            tvBestClient.text = client?.clientName ?: "Brak danych"
        }

        viewModel.topProduct.observe(this) { product ->
            tvTopProduct.text = product?.productName ?: "Brak danych"
        }

        // Lista wizyt
        viewModel.visitedCompanies.observe(this) { firmy ->
            if (!firmy.isNullOrEmpty()) {
                tvVisitedCompaniesList.text = firmy.joinToString("\n") { "• $it" }
                tvVisitedCompaniesList.visibility = View.VISIBLE
            } else {
                tvVisitedCompaniesList.text = "Brak wizyt w tym okresie"
            }
        }

        // Błędy
        viewModel.errorMessage.observe(this) { it?.let { showError(it) } }
    }

    private fun updateGoals(currentTurnover: Double, currentMass: Double, targetTurnover: Double, targetMass: Double) {
        // Domyślne cele, jeśli w bazie jest 0 (perspektywiczne podejście)
        val safeFin = if (targetTurnover > 0.0) targetTurnover else 100000.0
        val safeVol = if (targetMass > 0.0) targetMass else 5000.0

        val finPercent = ((currentTurnover / safeFin) * 100).toInt().coerceIn(0, 100)
        val volPercent = ((currentMass / safeVol) * 100).toInt().coerceIn(0, 100)

        animateProgressBar(progressBarFinancialGoal, finPercent)
        tvFinancialProgress.text = "$finPercent%"

        animateProgressBar(progressBarVolumeGoal, volPercent)
        tvVolumeProgress.text = "$volPercent%"
    }

    private fun animateProgressBar(progressBar: ProgressBar, toProgress: Int) {
        ObjectAnimator.ofInt(progressBar, "progress", progressBar.progress, toProgress).apply {
            duration = 1000
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun showError(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(ContextCompat.getColor(this, R.color.red_700))
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}