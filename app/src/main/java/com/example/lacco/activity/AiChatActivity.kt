package com.example.lacco.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.lacco.R
import com.example.lacco.fragment.AiChatFragment
import com.example.lacco.fragment.AiChatHistoryFragment
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class AiChatActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_chat)

        val toolbar: Toolbar = findViewById(R.id.toolbarAiChat)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)

        toolbar.setNavigationOnClickListener { 
            onBackPressedDispatcher.onBackPressed()
        }

        val tabLayout: TabLayout = findViewById(R.id.tabLayoutAiChat)
        val viewPager: ViewPager2 = findViewById(R.id.viewPagerAiChat)

        val adapter = AiChatPagerAdapter(supportFragmentManager, lifecycle)
        viewPager.adapter = adapter

        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Czat z AI"
                1 -> "Historia"
                else -> ""
            }
        }.attach()
    }

    private inner class AiChatPagerAdapter(fm: FragmentManager, lifecycle: Lifecycle) : FragmentStateAdapter(fm, lifecycle) {
        override fun getItemCount(): Int = 2

        override fun createFragment(position: Int): Fragment {
            return when (position) {
                0 -> AiChatFragment() // Fragment for new chat
                1 -> AiChatHistoryFragment() // Fragment for chat history
                else -> throw IllegalStateException("Invalid position")
            }
        }
    }
}
