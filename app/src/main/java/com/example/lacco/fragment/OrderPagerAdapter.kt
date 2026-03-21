import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.lacco.fragment.CurrentOrdersFragment
import com.example.lacco.fragment.HistoryOrdersFragment
import com.example.lacco.fragment.NewOrderFragment

class OrdersPagerAdapter(fragmentActivity: FragmentActivity) : FragmentStateAdapter(fragmentActivity) {
    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> NewOrderFragment()      // Formularz zamówienia
            1 -> CurrentOrdersFragment()  // Lista aktywnych (status: nowe/w realizacji)
            2 -> HistoryOrdersFragment()  // Archiwum (status: zakończone)
            else -> NewOrderFragment()
        }
    }
}