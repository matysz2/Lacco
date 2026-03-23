package com.example.lacco.activity

import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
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
    private lateinit var tvVisitedCompaniesList: TextView // Poprawione: lista nazw firm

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

        // Podsumowanie
        tvCurrentTurnover = findViewById(R.id.tvCurrentTurnover)
        tvTotalMass = findViewById(R.id.tvTotalMass)
        tvTrendIndicator = findViewById(R.id.tvTrendIndicator)
        tvMonthName = findViewById(R.id.tvMonthName)
        tvTotalMassMonthName = findViewById(R.id.tvTotalMassMonthName)

        // Cele
        progressBarFinancialGoal = findViewById(R.id.progressBarFinancialGoal)
        tvFinancialProgress = findViewById(R.id.tvFinancialProgress)
        progressBarVolumeGoal = findViewById(R.id.progressBarVolumeGoal)
        tvVolumeProgress = findViewById(R.id.tvVolumeProgress)

        // MoM
        tvMoMResult = findViewById(R.id.tvMoMResult)
        tvPreviousMonthName = findViewById(R.id.tvPreviousMonthName)

        // Gwiazdy
        tvBestClient = findViewById(R.id.tvBestClient)
        tvTopProduct = findViewById(R.id.tvTopProduct)

        // Aktywność handlowa
        tvVisitsCurrent = findViewById(R.id.tvVisitsCurrent)
        tvVisitedCompaniesList = findViewById(R.id.tvVisitedCompaniesList) // Powiązanie z nowym ID w XML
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
        val currentMonth = now.format(DateTimeFormatter.ofPattern("MMMM", locale))
        val previousMonth = now.minusMonths(1).format(DateTimeFormatter.ofPattern("MMMM", locale))

        val formattedCurrentMonth = currentMonth.replaceFirstChar { it.uppercase() }
        val formattedPreviousMonth = previousMonth.replaceFirstChar { it.uppercase() }

        tvMonthName.text = formattedCurrentMonth
        tvTotalMassMonthName.text = formattedCurrentMonth
        tvPreviousMonthName.text = formattedPreviousMonth
    }

    private fun setupObservers() {
        // 1. Dane bieżącego miesiąca
        viewModel.currentMonthSalesSummary.observe(this) { summary ->
            summary?.let {
                tvCurrentTurnover.text = currencyFormat.format(it.totalTurnover)
                tvTotalMass.text = "${numberFormat.format(it.totalMass)} kg"
                tvVisitsCurrent.text = it.visitCount.toString()
                updateGoals(it.totalTurnover, it.totalMass)
                calculateTrend()
            }
        }

        // 2. Dane poprzedniego miesiąca (do trendu)
        viewModel.previousMonthSalesSummary.observe(this) {
            calculateTrend()
        }

        // 3. Gwiazdy i Błędy
        viewModel.bestClient.observe(this) { client ->
            tvBestClient.text = client?.clientName ?: "Brak danych"
        }

        viewModel.topProduct.observe(this) { product ->
            tvTopProduct.text = product?.productName ?: "Brak danych"
        }

        viewModel.errorMessage.observe(this) { message ->
            message?.let { showError(it) }
        }

        // 4. NOWOŚĆ: Lista odwiedzonych firm
// 4. NOWOŚĆ: Lista odwiedzonych firm
        viewModel.visitedCompanies.observe(this) { firmy ->
            Log.d("Lacco_Debug", "Obserwator firm wykrył zmianę. Liczba firm: ${firmy?.size ?: 0}")

            if (!firmy.isNullOrEmpty()) {
                val seryjnyTekst = firmy.joinToString("\n") { "• $it" }
                tvVisitedCompaniesList.text = seryjnyTekst
                tvVisitedCompaniesList.visibility = View.VISIBLE
                Log.d("Lacco_Debug", "Tekst ustawiony: $seryjnyTekst")
            } else {
                tvVisitedCompaniesList.text = "Brak zarejestrowanych wizyt"
                Log.d("Lacco_Debug", "Lista firm była pusta lub null")
            }
        }
    }
    private fun updateGoals(turnover: Double, mass: Double) {
        val financialGoal = 100000.0
        val volumeGoal = 5000.0

        val finPercent = ((turnover / financialGoal) * 100).toInt().coerceIn(0, 100)
        val volPercent = ((mass / volumeGoal) * 100).toInt().coerceIn(0, 100)

        animateProgressBar(progressBarFinancialGoal, finPercent)
        tvFinancialProgress.text = "$finPercent%"

        if (finPercent >= 100) {
            progressBarFinancialGoal.progressTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.green_700))
        }

        animateProgressBar(progressBarVolumeGoal, volPercent)
        tvVolumeProgress.text = "$volPercent%"
    }

    private fun calculateTrend() {
        val current = viewModel.currentMonthSalesSummary.value ?: return
        val previous = viewModel.previousMonthSalesSummary.value ?: return

        if (previous.totalTurnover > 0) {
            val diff = current.totalTurnover - previous.totalTurnover
            val percentChange = (diff / previous.totalTurnover) * 100

            when {
                diff > 0 -> {
                    tvTrendIndicator.text = "▲ ${String.format("%.1f%%", percentChange)}"
                    tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.green_700))
                    tvMoMResult.text = "Wynik o ${String.format("%.0f%%", percentChange)} lepszy niż w zeszłym miesiącu. Dobra robota!"
                }
                diff < 0 -> {
                    tvTrendIndicator.text = "▼ ${String.format("%.1f%%", Math.abs(percentChange))}"
                    tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.red_700))
                    tvMoMResult.text = "Spadek o ${String.format("%.0f%%", Math.abs(percentChange))} względem zeszłego miesiąca."
                }
                else -> {
                    tvTrendIndicator.text = "— 0.0%"
                    tvTrendIndicator.setTextColor(ContextCompat.getColor(this, R.color.gray_700))
                    tvMoMResult.text = "Wynik identyczny jak w poprzednim miesiącu."
                }
            }
        } else {
            tvTrendIndicator.text = "Nowy okres"
            tvMoMResult.text = "Brak danych historycznych do porównania."
        }
    }

    private fun animateProgressBar(progressBar: ProgressBar, toProgress: Int) {
        val animation = ObjectAnimator.ofInt(progressBar, "progress", 0, toProgress)
        animation.duration = 1000
        animation.interpolator = DecelerateInterpolator()
        animation.start()
    }

    private fun showError(message: String) {
        val rootLayout = findViewById<View>(android.R.id.content)
        Snackbar.make(rootLayout, message, Snackbar.LENGTH_LONG)
            .setBackgroundTint(ContextCompat.getColor(this, R.color.red_700))
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}