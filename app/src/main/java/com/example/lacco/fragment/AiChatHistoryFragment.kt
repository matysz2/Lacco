package com.example.lacco.fragment

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.internet.AiChatHistory
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AiChatHistoryFragment : Fragment() {

    private lateinit var chatHistoryRecyclerView: RecyclerView
    private lateinit var emptyHistoryTextView: TextView
    private lateinit var historyAdapter: AiChatHistoryAdapter
    private val chatHistoryList = mutableListOf<AiChatHistory>()
    private val allMessagesRaw = mutableListOf<AiChatHistory>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_ai_chat_history, container, false)

        chatHistoryRecyclerView = view.findViewById(R.id.chatHistoryRecyclerView)
        emptyHistoryTextView = view.findViewById(R.id.emptyHistoryTextView)

        // Teraz przekazujemy dwie funkcje w klamrach
        historyAdapter = AiChatHistoryAdapter(
            chatHistoryList,
            { chat, position -> deleteHistoryItem(chat, position) }, // Pierwsza lambda: Usuwanie
            { chat -> showChatDetailDialog(chat) }                  // Druga lambda: Szczegóły
        )
        chatHistoryRecyclerView.layoutManager = LinearLayoutManager(context)
        chatHistoryRecyclerView.adapter = historyAdapter

        return view
    }

    override fun onResume() {
        super.onResume()
        loadChatHistory()
    }

    private fun loadChatHistory() {
        lifecycleScope.launch(Dispatchers.IO) {
            val userIdString = SupabaseManager.getCurrentUserId() ?: return@launch
            try {
                val history = SupabaseManager.getAiChatHistory(userIdString)

                withContext(Dispatchers.Main) {
                    // Zapisujemy wszystkie surowe dane do filtrowania później
                    allMessagesRaw.clear()
                    allMessagesRaw.addAll(history)

                    // Grupowanie dla widoku listy (pokazujemy tylko najnowszy wpis z każdej sesji)
                    val groupedHistory = history
                        .filter { it.session_id != null }
                        .groupBy { it.session_id }
                        .map { (_, messages) ->
                            messages.maxByOrNull { it.created_at ?: "" } !!
                        }
                        .sortedByDescending { it.created_at }

                    chatHistoryList.clear()
                    chatHistoryList.addAll(groupedHistory)
                    historyAdapter.notifyDataSetChanged()
                    updateUiForEmptyHistory(groupedHistory.isEmpty())
                }
            } catch (e: Exception) {
                Log.e("LACCO_DEBUG", "Błąd: ${e.message}")
            }
        }
    }
    // FUNKCJA USUWANIA
    private fun deleteHistoryItem(chat: AiChatHistory, position: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Usuń całą rozmowę")
            .setMessage("Czy na pewno chcesz usunąć tę rozmowę wraz ze wszystkimi wiadomościami?")
            .setPositiveButton("Usuń wszystko") { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    // Wywołujemy nową funkcję usuwania po sesji
                    val success = SupabaseManager.deleteFullChatSession(chat.session_id)

                    if (success) {
                        withContext(Dispatchers.Main) {
                            // Usuwamy z widoku tylko tę jedną kartę,
                            // bo ona reprezentuje całą sesję
                            chatHistoryList.removeAt(position)
                            historyAdapter.notifyItemRemoved(position)
                            updateUiForEmptyHistory(chatHistoryList.isEmpty())
                            Toast.makeText(context, "Rozmowa została usunięta", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
            .setNegativeButton("Anuluj", null)
            .show()
    }
    private fun updateUiForEmptyHistory(isEmpty: Boolean) {
        if (isEmpty) {
            chatHistoryRecyclerView.visibility = View.GONE
            emptyHistoryTextView.visibility = View.VISIBLE
        } else {
            chatHistoryRecyclerView.visibility = View.VISIBLE
            emptyHistoryTextView.visibility = View.GONE
        }
    }

    private fun showChatDetailDialog(selectedChat: AiChatHistory) {
        // 2. FILTROWANIE: Pobieramy wszystkie wiadomości z tej konkretnej sesji
        val entireChatSession = allMessagesRaw
            .filter { it.session_id == selectedChat.session_id }
            .sortedBy { it.created_at } // Sortujemy chronologicznie (od najstarszej)

        // 3. BUDOWANIE TREŚCI: Składamy całą rozmowę w jeden tekst
        val chatContent = StringBuilder()
        entireChatSession.forEach { chat ->
            chatContent.append("--- ${chat.created_at?.substring(11, 16)} ---\n")
            chatContent.append("TY: ${chat.user_message}\n")
            chatContent.append("AI: ${chat.ai_response}\n\n")
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Historia rozmowy")
            .setMessage(chatContent.toString())
            .setPositiveButton("Zamknij", null)
            .show()
    }

    class AiChatHistoryAdapter(
        private val history: List<AiChatHistory>,
        private val onDeleteClick: (AiChatHistory, Int) -> Unit, // Nowy parametr
        private val onItemClick: (AiChatHistory) -> Unit
    ) : RecyclerView.Adapter<AiChatHistoryAdapter.HistoryViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_ai_chat_history, parent, false)
            return HistoryViewHolder(view)
        }

        override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
            val chat = history[position]
            val shortDate = chat.created_at?.substring(0, 16)?.replace("T", " ") ?: "Brak daty"

            holder.historyDateTextView.text = shortDate
            holder.historyUserMessagePreview.text = chat.user_message

            holder.itemView.setOnClickListener { onItemClick(chat) }

            // Obsługa kosza
            holder.deleteImageView.setOnClickListener {
                onDeleteClick(chat, position)
            }
        }

        override fun getItemCount(): Int = history.size

        class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val historyDateTextView: TextView = itemView.findViewById(R.id.historyDateTextView)
            val historyUserMessagePreview: TextView = itemView.findViewById(R.id.historyUserMessagePreview)
            val deleteImageView: ImageView = itemView.findViewById(R.id.deleteHistoryIcon) // Dodaj ID w XML
        }
    }
}