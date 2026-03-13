package com.example.lacco.activity
import OrdersPagerAdapter
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import com.example.lacco.R
import com.google.android.material.tabs.TabLayoutMediator

class OrdersActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_orders)

        val toolbar = findViewById<Toolbar>(R.id.toolbarOrders)
        setSupportActionBar(toolbar)
        supportActionBar?.title = "Zamówienia"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val viewPager = findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.viewPagerOrders)
        val tabLayout = findViewById<com.google.android.material.tabs.TabLayout>(R.id.tabLayoutOrders)

        viewPager.adapter = OrdersPagerAdapter(this)

        // Łączenie Tabów z ViewPagerem
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Nowe"
                1 -> "Bieżące"
                2 -> "Historia"
                else -> ""
            }
        }.attach()
    }
}