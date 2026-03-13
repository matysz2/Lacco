package com.example.lacco.activity

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.example.lacco.R

class CalculatorActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calculator)

        // Konfiguracja Toolbara
        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        supportActionBar?.title = "Kalkulator Zużycia"

        val etMetraz = findViewById<EditText>(R.id.etMetraz)
        val rgFinish = findViewById<RadioGroup>(R.id.rgFinish)
        val btnCalculate = findViewById<Button>(R.id.btnCalculate)
        val tvResult = findViewById<TextView>(R.id.tvResult)

        btnCalculate.setOnClickListener {
            val metrazInput = etMetraz.text.toString()

            if (metrazInput.isEmpty()) {
                Toast.makeText(this, "Proszę podać metraż", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val metraz = metrazInput.toDouble()
            val czyPolysk = rgFinish.checkedRadioButtonId == R.id.rbPolysk

            // LOGIKA: 1kg = 3m2
            val lakierKg = metraz / 3.0

            // PROPORCJE: Połysk 100%, Mat 50%
            val utwardzaczKg = if (czyPolysk) lakierKg else lakierKg * 0.5
            val sumaKg = lakierKg + utwardzaczKg

            val wynik = """
                WYNIK DLA %.1f m²:
                ----------------------------
                LAKIER (Baza): %.2f kg
                UTWARDZACZ: %.2f kg
                ----------------------------
                RAZEM: %.2f kg
            """.trimIndent().format(metraz, lakierKg, utwardzaczKg, sumaKg)

            tvResult.text = wynik
        }
    }

    // Obsługa strzałki powrotu w Toolbarze
    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}