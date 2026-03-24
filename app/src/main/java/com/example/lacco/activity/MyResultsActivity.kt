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

    private val viewModel: MyResultsViewModel by viewModels()

    // UI Elements
    private lateinit var toolbar: Toolbar
    private lateinit var scrollView: NestedScrollView

    // Visits Card
    private lateinit var tvVisitsCurrent: TextView
    private lateinit var tvVisitedCompaniesList: TextView

    // Summary Card
    private lateinit var tvCurrentTurnover: TextView
    private lateinit var tvTotalMass: TextView
    private lateinit var tvTrendIndicator: TextView
    private lateinit var tvMonthName: TextView
    private lateinit var tvTotalMassMonthName: TextView

    // Goals Card
    private lateinit var progressBarFinancialGoal: ProgressBar
    private lateinit var tvFinancialProgress: TextView
    private lateinit var progressBarVolumeGoal: ProgressBar
    private lateinit var tvVolumeProgress: TextView

    // Analysis Card
    private lateinit var tvMoMResult: TextView
    private lateinit var tvPreviousMonthName: TextView

    // Stars Card
    private lateinit var tvBestClient: TextView
    private lateinit var tvTopProduct: TextView

    // Formatters
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("pl", "PL"))
    private val numberFormat = NumberFormat.getNumberInstance(Locale("pl", "PL"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_results)

        try {
            initViews()
            setupToolbar()
            setupObservers()
            setStaticTexts()

            // Rozpoczęcie pobierania danych
            viewModel.fetchResults()

        } catch (e: Exception) {
            Log.e("Lacco_Debug", "Błąd podczas inicjalizacji Activity: ${e.message}")
            showError("Wystąpił nieoczekiwany błąd podczas ładowania widoku.")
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
        // 1. Cele dynamiczne - pobierane z ViewModelu
        viewModel.userGoals.observe(this) { goals ->
            goals?.let {
                val currentSummary = viewModel.currentMonthSalesSummary.value
                updateGoals(
                    currentTurnover = currentSummary?.totalTurnover ?: 0.0,
                    currentMass = currentSummary?.totalMass ?: 0.0,
                    targetTurnover = it.financialGoal,
                    targetMass = it.volumeGoal
                )
            }
        }

        // 2. Dane bieżącego miesiąca
        viewModel.currentMonthSalesSummary.observe(this) { summary ->
            summary?.let {
                tvCurrentTurnover.text = currencyFormat.format(it.totalTurnover)
                tvTotalMass.text = "${numberFormat.format(it.totalMass)} kg"
                tvVisitsCurrent.text = it.visitCount.toString()

                // Bezpieczne przypisanie tekstu trendu
                val trendText = it.growthPercentage ?: "0%"
                tvTrendIndicator.text = trendText

                // Bezpieczne sprawdzenie koloru
                val isPositive = trendText.contains("+")
                tvTrendIndicator.setTextColor(ContextCompat.getColor(this,
                    if (isPositive) R.color.green_700 else R.color.red_700
                ))

                tvMoMResult.text = "Zmiana o $trendText względem ubiegłego miesiąca."

                val goals = viewModel.userGoals.value
                updateGoals(it.totalTurnover, it.totalMass,
                    goals?.financialGoal ?: 100000.0,
                    goals?.volumeGoal ?: 5000.0)
            }
        }

        // 3. Reszta obserwatorów
        viewModel.previousMonthSalesSummary.observe(this) { calculateTrend() }

        viewModel.bestClient.observe(this) { it?.let { tvBestClient.text = it.clientName } }

        viewModel.topProduct.observe(this) { it?.let { tvTopProduct.text = it.productName } }

        viewModel.errorMessage.observe(this) { it?.let { showError(it) } }

        viewModel.visitedCompanies.observe(this) { firmy ->
            if (!firmy.isNullOrEmpty()) {
                // Musisz wyciągnąć pole nazwa_firmy z każdego obiektu!
                tvVisitedCompaniesList.text = firmy.joinToString("\n") { "• $it" }
                tvVisitedCompaniesList.visibility = View.VISIBLE
            } else {
                tvVisitedCompaniesList.text = "Brak zarejestrowanych wizyt"
            }
        }
    }

    private fun updateGoals(currentTurnover: Double, currentMass: Double, targetTurnover: Double, targetMass: Double) {
        val finGoal = if (targetTurnover > 0) targetTurnover else 100000.0
        val volGoal = if (targetMass > 0) targetMass else 5000.0

        val finPercent = ((currentTurnover / finGoal) * 100).toInt().coerceIn(0, 100)
        val volPercent = ((currentMass / volGoal) * 100).toInt().coerceIn(0, 100)

        animateProgressBar(progressBarFinancialGoal, finPercent)
        tvFinancialProgress.text = "$finPercent%"

        // Kolorowanie paska (Zielony po osiągnięciu celu)
        val progressColor = if (finPercent >= 100) R.color.green_700 else R.color.purple_500
        progressBarFinancialGoal.progressTintList = ColorStateList.valueOf(ContextCompat.getColor(this, progressColor))

        animateProgressBar(progressBarVolumeGoal, volPercent)
        tvVolumeProgress.text = "$volPercent%"
    }

    private fun calculateTrend() {
        val current = viewModel.currentMonthSalesSummary.value ?: return
        val previous = viewModel.previousMonthSalesSummary.value ?: return

        if (previous.totalTurnover > 0) {
            val diff = current.totalTurnover - previous.totalTurnover
            val percentChange = (diff / previous.totalTurnover) * 100
            Log.d("Lacco_Debug", "Trend: Marzec=${current.totalTurnover}, Luty=${previous.totalTurnover}")
            if (diff > 0) {
                tvTrendIndicator.text = "▲ ${String.format("%.1f%%", percentChange)}"
                tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.green_700))
                tvMoMResult.text = "Wynik o ${String.format("%.0f%%", percentChange)} lepszy niż w zeszłym miesiącu."
            } else {
                tvTrendIndicator.text = "▼ ${String.format("%.1f%%", Math.abs(percentChange))}"
                tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.red_700))
                tvMoMResult.text = "Spadek o ${String.format("%.0f%%", Math.abs(percentChange))} względem zeszłego miesiąca."
            }
        }
    }

    private fun animateProgressBar(progressBar: ProgressBar, toProgress: Int) {
        val animation = ObjectAnimator.ofInt(progressBar, "progress", 0, toProgress)
        animation.duration = 1000
        animation.interpolator = DecelerateInterpolator()
        animation.start()
    }

    private fun showError(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(ContextCompat.getColor(this, R.color.red_700))
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}