package com.example.lacco.fragment

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lacco.R
import com.example.lacco.internet.AiChatHistory
import com.example.lacco.internet.SupabaseManager
import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID
import java.time.OffsetDateTime

class AiChatFragment : Fragment() {

    private lateinit var chatRecyclerView: RecyclerView
    private lateinit var messageEditText: EditText
    private lateinit var sendButton: Button
    private lateinit var chatAdapter: ChatMessageAdapter

    private val chatMessages = mutableListOf<ChatMessage>()

    // GENERUJEMY ID SESJI: To ID będzie wspólne dla wszystkich wiadomości w tej sesji (od otwarcia fragmentu)
    private val currentSessionId = UUID.randomUUID().toString()

    private val httpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_ai_chat, container, false)

        chatRecyclerView = view.findViewById(R.id.chatRecyclerView)
        messageEditText = view.findViewById(R.id.messageEditText)
        sendButton = view.findViewById(R.id.sendButton)

        chatAdapter = ChatMessageAdapter(chatMessages)
        chatRecyclerView.layoutManager = LinearLayoutManager(context)
        chatRecyclerView.adapter = chatAdapter

        sendButton.setOnClickListener { sendChatMessage() }

        return view
    }

    private fun sendChatMessage() {
        val userMessage = messageEditText.text.toString().trim()
        if (userMessage.isNotEmpty()) {
            addMessage(userMessage, ChatMessageType.USER)
            messageEditText.text.clear()

            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val userIdString = SupabaseManager.getCurrentUserId()
                    if (userIdString == null) {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Błąd: Brak sesji", Toast.LENGTH_SHORT).show()
                        }
                        return@launch
                    }

                    // WYSYŁKA DO n8n
                    val response: HttpResponse = httpClient.post("http://158.180.18.82.sslip.io:5678/webhook/pytanie-lakiernik") {
                        contentType(ContentType.Application.Json)
                        setBody(mapOf("user_id" to userIdString, "message" to userMessage))
                    }

                    if (response.status.isSuccess()) {
                        val rawJson = response.bodyAsText()

                        // PARSOWANIE CZYSZCZĄCE JSON
                        val cleanAiResponse = try {
                            val jsonParser = Json { ignoreUnknownKeys = true }
                            val responseList = jsonParser.decodeFromString<List<Map<String, String>>>(rawJson)
                            responseList.firstOrNull()?.get("output") ?: "Brak treści odpowiedzi."
                        } catch (e: Exception) {
                            Log.e("LACCO_DEBUG", "Błąd parsowania JSON: ${e.message}")
                            rawJson
                        }

                        withContext(Dispatchers.Main) {
                            addMessage(cleanAiResponse, ChatMessageType.AI)
                            // ZAPISUJEMY Z SESSION_ID
                            saveChatToSupabase(userIdString, userMessage, cleanAiResponse, currentSessionId)
                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            addMessage("Błąd serwera n8n (${response.status.value})", ChatMessageType.AI)
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        Log.e("LACCO_DEBUG", "Błąd połączenia: ${e.message}")
                        addMessage("Błąd połączenia z ekspertem AI.", ChatMessageType.AI)
                    }
                }
            }
        }
    }

    private fun addMessage(text: String, type: ChatMessageType) {
        chatMessages.add(ChatMessage(text, type))
        chatAdapter.notifyItemInserted(chatMessages.size - 1)
        chatRecyclerView.scrollToPosition(chatMessages.size - 1)
    }

    private suspend fun saveChatToSupabase(userId: String, userMessage: String, aiResponse: String, sessionId: String) {
        // Obiekt historii z uwzględnieniem session_id
        val newChat = AiChatHistory(
            id = UUID.randomUUID().toString(),
            created_at = OffsetDateTime.now().toString(),
            user_id = userId,
            user_message = userMessage,
            ai_response = aiResponse,
            product_category = null,
            session_id = sessionId // To pole musi być dodane w klasie AiChatHistory
        )

        val success = SupabaseManager.insertAiChatHistory(newChat)

        if (!success) {
            withContext(Dispatchers.Main) {
                Log.e("LACCO_DEBUG", "Nie udało się zapisać rekordu w Supabase.")
            }
        }
    }

    data class ChatMessage(val text: String, val type: ChatMessageType)
    enum class ChatMessageType { USER, AI }

    class ChatMessageAdapter(private val messages: List<ChatMessage>) :
        RecyclerView.Adapter<ChatMessageAdapter.MessageViewHolder>() {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_chat_message, parent, false)
            return MessageViewHolder(view)
        }

        override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
            val message = messages[position]
            if (message.type == ChatMessageType.USER) {
                holder.userMessageTextView.visibility = View.VISIBLE
                holder.aiMessageTextView.visibility = View.GONE
                holder.userMessageTextView.text = message.text
            } else {
                holder.userMessageTextView.visibility = View.GONE
                holder.aiMessageTextView.visibility = View.VISIBLE
                holder.aiMessageTextView.text = message.text
            }
        }

        override fun getItemCount(): Int = messages.size

        class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val userMessageTextView: TextView = itemView.findViewById(R.id.userMessageTextView)
            val aiMessageTextView: TextView = itemView.findViewById(R.id.aiMessageTextView)
        }
    }
}