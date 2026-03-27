package com.example.lacco.internet
import android.content.Context
import android.util.Log
import com.example.lacco.data.ProductWithStock
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import com.example.lacco.BuildConfig
import com.example.lacco.data.ClientSales
import java.util.UUID // Keep UUID import for AiChatHistory
import java.time.OffsetDateTime // Keep OffsetDateTime for AiChatHistory
import com.example.lacco.data.OrderWithItemsAndClient // New import
import com.example.lacco.data.ProductSalesItem
import com.example.lacco.data.SalesSummary
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import java.time.LocalDate

// --- MODELE DANYCH ---

@Serializable
data class UserProfile(val id: String, val first_name: String? = null, val last_name: String? = null, val email: String? = null, val role: String? = null)

@Serializable
data class ColorRecord(
    val id: Int,
    @SerialName("kod_koloru") val kod_koloru: String,
    @SerialName("nazwa_koloru") val nazwa_koloru: String? = null,
    @SerialName("cena_za_kg") val cena_za_kg: Double, // Twoja cena bazowa
    val jm: String? = "kg",
    val grupa: String? = null,
    @SerialName("cena_a") val cena_a: Double? = null,
    @SerialName("cena_b") val cena_b: Double? = null,
    @SerialName("cena_c") val cena_c: Double? = null
)
@kotlinx.serialization.Serializable
data class VisitedCompany(
    @kotlinx.serialization.SerialName("nazwa_firmy")
    val name: String
)
@Serializable
data class VisitResponse(
    @SerialName("id") val id: Int,
    @SerialName("ostatnia_wizyta") val ostatniaWizyta: String? = null
)
@Serializable
data class N8nResponse(
    val output: String
)
@Serializable
data class HandlowiecProfile(
    val first_name: String,
    val last_name: String
)
@Serializable
data class SalesGoal(
    @SerialName("financial_goal")
    val financialGoal: Double = 0.0,

    @SerialName("volume_goal")
    val volumeGoal: Double = 0.0
)
@Serializable
data class Client(
    val id: Int? = null,
    val nazwa_firmy: String,
    val telefon: String? = null,
    val adres: String? = null,
    val region: String? = null,
    val handlowiec: String? = null,
    val data_pozyskania: String? = null,
    val czy_odwiedzony: Boolean? = false,
    val status_wizyty: String? = "Nowy",
    val opis_notatki: String? = null,
    val data_ostatniej_edycji: String? = null,
    val nawigacja: String? = null,
    val strona_www: String? = null,
    val grupa_cenowa: Int? = null,
    val ostatnia_wizyta: String? = null // DODAJ TO POLE
)

// Modele obsługujące relację ze zdjęć
@Serializable
data class OrderRecord(
    @SerialName("id") val id: String? = null,
    @SerialName("klient_id") val klientId: Int, // ZMIANA: Int zamiast String
    @SerialName("status") val status: String = "NOWE",
    @SerialName("suma_brutto") val sumaBrutto: Double,
    @SerialName("uwagi") val uwagi: String? = null,
    @SerialName("created_at") val created_at: String? = null,
    @SerialName("numer_zamowienia") val numer_zamowienia: Int? = null
)

@Serializable
data class OrderItemRecord(
    val id: String? = null,
    @SerialName("zamowienie_id")
    val zamowienieId: String? = null,

    @SerialName("produkt_id")
    val produktId: String? = null, // UUID (dla produktów)

    @SerialName("kolor_id")
    val kolorId: Int? = null, // ID liczbowe (dla kolorów)

    val ilosc: Double = 0.0,
    val opakowanie: String? = null,

    @SerialName("cena_zastosowana")
    val cenaZastosowana: Double = 0.0,

    val nazwa: String? = null, // Nazwa wpisywana ręcznie/kod koloru

    @SerialName("wartosc_netto")
    val wartoscNetto: Double? = 0.0,

    @Transient
    val produkty: ProduktRelacja? = null
)
@Serializable
data class ProduktRelacja(
    val nazwa: String? = null,
    val jm: String? = null // DODAJ TO POLE - jednostka miary z tabeli produkty
)
@Serializable
data class CustomerPrice(
    val id: String? = null,
    @SerialName("klient_id")
    val klientId: Int,
    @SerialName("produkt_id")
    val produktId: String,
    @SerialName("cena_specjalna")
    val cenaSpecjalna: Double
)
@Serializable
data class OrderWithClient(
    // Mapowanie głównego rekordu zamówienia
    @SerialName("order")
    val order: OrderRecord,

    // Klucz musi być identyczny jak nazwa tabeli w zapytaniu .select()
    @SerialName("leady_stolarze")
    val klient: KlientInfo? = null
) {
    /**
     * Wygodny dostęp do nazwy firmy.
     * Jeśli relacja zwróci null, wyświetli bezpieczny komunikat.
     */
    val klientNazwa: String
        get() = klient?.nazwaFirmy ?: "Brak danych kontrahenta"
}

@Serializable
data class KlientInfo(
    // Mapowanie kolumny z tabeli leady_stolarze
    @SerialName("nazwa_firmy")
    val nazwaFirmy: String? = null
)

@Serializable
data class AiChatHistory(
    val id: String? = null,
    val created_at: String? = null,
    val user_id: String? = null,
    val user_message: String? = null,
    val ai_response: String? = null,
    val product_category: String? = null,
    val session_id: String? = null // DODAJ TĘ LINIĘ
)
// --- NOWE KLASY DANYCH DLA DESERIALIZACJI ZAPYTANIA SALES SUMMARY ---
@Serializable
data class OrderSummaryResponse(
    @SerialName("suma_brutto") val sumaBrutto: Double,
    @SerialName("created_at") val createdAt: String,
    @SerialName("pozycje_zamowienia") val pozycjeZamowienia: List<PositionQuantity> = emptyList()
)
@Serializable
data class PositionQuantity(
    val ilosc: Double
)
@Serializable
data class OrderItemSummary(
    val ilosc: Double = 0.0
)

// --- NOWE KLASY DANYCH DLA DESERIALIZACJI ZAPYTANIA BEST CLIENT ---
@Serializable
data class BestClientResponse(
    @SerialName("klient_id")
    val klientId: Int,
    @SerialName("suma_brutto")
    val sumaBrutto: Double,
    @SerialName("leady_stolarze")
    val leadyStolarze: ClientNameResponse? = null
)

@Serializable
data class ClientNameResponse(
    @SerialName("nazwa_firmy")
    val nazwaFirmy: String?
)

// --- NOWE KLASY DANYCH DLA DESERIALIZACJI ZAPYTANIA TOP PRODUCT ---
@Serializable
data class TopProductResponse(
    @SerialName("produkt_id")
    val produktId: String?,
    val ilosc: Double,
    val nazwa: String?,
    @SerialName("zamowienia")
    val zamowienia: OrderInfoResponse? = null
)

@Serializable
data class OrderInfoResponse(
    @SerialName("handlowiec_id")
    val handlowiecId: String?,
    @SerialName("created_at")
    val createdAt: String?
)

// --- MANAGER ---


object SupabaseManager {
    lateinit var client: SupabaseClient

    fun init(context: Context) {
        if (::client.isInitialized) return
        client = createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL, // Pobiera z local.properties
            supabaseKey = BuildConfig.SUPABASE_KEY  // Pobiera z local.properties
        ) {
            install(Auth)
            install(Postgrest)
        }
    }

    // --- AUTORYZACJA ---
    suspend fun signIn(e: String, p: String) = client.auth.signInWith(Email) { email = e; password = p }
    suspend fun signOut() {
        try { client.auth.signOut() } catch (e: Exception) { Log.e("LACCO_DEBUG", "Błąd wylogowania: ${e.message}") }
    }
    fun getCurrentUserId(): String? = client.auth.currentUserOrNull()?.id // Reverted to String?
    fun isLoggedIn(): Boolean = client.auth.currentSessionOrNull() != null

    suspend fun fetchUserProfile(): Boolean {
        val userId = getCurrentUserId() ?: return false
        return try {
            val profile = client.from("profiles").select { filter { eq("id", userId) } }.decodeSingleOrNull<UserProfile>() // Using String userId directly
            profile != null
        } catch (e: Exception) { false }
    }

    // --- KLIENCI ---
    suspend fun getClientsForCurrentHandlowiec(): List<Client> {
        val userId = getCurrentUserId() ?: return emptyList()
        return try {
            client.from("leady_stolarze").select { filter { eq("handlowiec", userId) } }.decodeList() // Using String userId directly
        } catch (e: Exception) { emptyList() }
    }

    suspend fun insertClient(newClient: Client): Boolean {
        return try { client.from("leady_stolarze").insert(newClient); true }
        catch (e: Exception) { Log.e("LACCO_DEBUG", "Błąd dodawania klienta: ${e.message}"); false }
    }

    // --- ZAMÓWIENIA (Kluczowa sekcja) ---
    suspend fun submitOrder(order: OrderRecord, items: List<OrderItemRecord>): Boolean {
        return try {
            // 1. Wstawiamy nagłówek zamówienia i pobieramy wstawiony rekord (z wygenerowanym ID)
            val insertedOrder = client.postgrest["zamowienia"]
                .insert(order) { select() }
                .decodeSingle<OrderRecord>()

            val newOrderId = insertedOrder.id ?: return false

            // 2. Mapujemy pozycje, przypisując im ID nowo utworzonego zamówienia
            val itemsWithId = items.map { it.copy(zamowienieId = newOrderId) }

            // --- DIAGNOSTYKA: LOGOWANIE DANYCH PRZED WYSYŁKĄ ---
            itemsWithId.forEach { item ->
                android.util.Log.d(
                    "LACCO_DEBUG",
                    "Wysyłam pozycję: ${item.nazwa} | " +
                            "kolor_id: ${item.kolorId} | " +
                            "produkt_id: ${item.produktId} | " +
                            "ilosc: ${item.ilosc}"
                )
            }

            // 3. Wstawiamy wszystkie pozycje zamówienia na raz
            client.postgrest["pozycje_zamowienia"].insert(itemsWithId)

            android.util.Log.d("LACCO_DEBUG", "Zamówienie $newOrderId wysłane pomyślnie.")
            true
        } catch (e: Exception) {
            // Logujemy pełny ślad błędu, aby wiedzieć co poszło nie tak
            android.util.Log.e("LACCO_DEBUG", "Błąd podczas składania zamówienia: ${e.message}", e)
            false
        }
    }
    suspend fun getActiveOrdersForHandlowiec(handlowiecId: String): List<OrderWithClient> { // Reverted to String
        // 1. Pobieramy zamówienia od najnowszego (DESCENDING po created_at lub id)
        val orders = client.from("zamowienia")
            .select {
                filter { eq("handlowiec_id", handlowiecId) // Using String handlowiecId directly
                    neq("status", "ZREALIZOWANE")
                    neq("status", "ANULOWANE")
                }
                // Sortowanie: najnowsze na górze
                order("created_at", order = io.github.jan.supabase.postgrest.query.Order.DESCENDING)
            }.decodeList<OrderRecord>()

        // 2. Pobieramy stolarzy (klientów)
        val stolarze = client.from("leady_stolarze")
            .select().decodeList<Client>()

        android.util.Log.d("LACCO_DEBUG", "Pobrano ${orders.size} zamówień dla handlowca: $handlowiecId")

        // 3. Łączymy dane w obiekty OrderWithClient
        return orders.map { order ->
            val firma = stolarze.find { it.id == order.klientId }
            OrderWithClient(
                order = order,
                klient = KlientInfo(nazwaFirmy = firma?.nazwa_firmy ?: "Nieznany klient")
            )
        }
    }
    suspend fun getProductsWithStock(): List<ProductWithStock> {
        return try {
            // Definiujemy kolumny w czytelny sposób, ale usuwamy białe znaki przed użyciem
            val rawColumns = "id,kod_produktu,nazwa,jm,opakowanie,stany_magazynowe!produkt_id(ilosc_dostepna,stan_minimalny)"

            client.from("produkty").select(
                columns = io.github.jan.supabase.postgrest.query.Columns.raw(rawColumns)
            ).decodeList<ProductWithStock>()

        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd pobierania: ${e.message}")
            emptyList()
        }
    }

    suspend fun searchColors(query: String): List<ColorRecord> {
        if (query.length < 2) return emptyList()
        return try {
            client.from("kolory").select {
                filter { or { ilike("kod_koloru", "%$query%"); ilike("nazwa_koloru", "%$query%") } }
                limit(20)
            }.decodeList<ColorRecord>()
        } catch (e: Exception) { emptyList() }
    }

    suspend fun updateClient(clientData: Client) {
        val clientId = clientData.id ?: return
        try {
            client.from("leady_stolarze").update(clientData) { filter { eq("id", clientId) } }
        } catch (e: Exception) { Log.e("LACCO_DEBUG", "Błąd aktualizacji klienta: ${e.message}"); throw e }
    }
    // Wewnątrz SupabaseManager
    suspend fun getActiveOrders(): List<OrderWithClient> {
        val orders = client.from("zamowienia").select {
            filter {
                or {
                    eq("status", "NOWE")
                    eq("status", "W TRAKCIE")
                }
            }
        }.decodeList<OrderRecord>()

        val klienci = getClientsForCurrentHandlowiec()

        return orders.map { order ->
            val klientData = klienci.find { it.id == order.klientId }
            // MUSISZ stworzyć obiekt KlientInfo, a nie podawać Stringa
            OrderWithClient(order, KlientInfo(nazwaFirmy = klientData?.nazwa_firmy ?: "Nieznany klient"))
        }.sortedByDescending { it.order.id }
    }
    suspend fun getOrderItems(orderId: String): List<OrderItemRecord> {
        return client.from("pozycje_zamowienia")
            .select(Columns.raw("*, produkty(nazwa, jm)")) { // Dodano jm
                filter {
                    eq("zamowienie_id", orderId)
                }
            }.decodeList<OrderItemRecord>()
    }

    suspend fun getHistoryOrdersForHandlowiec(handlowiecId: String): List<OrderWithClient> { // Reverted to String
        val orders = client.from("zamowienia")
            .select {
                filter {
                    eq("handlowiec_id", handlowiecId)
                    // POPRAWKA: Prawidłowa nazwa metody to isIn
                    isIn("status", listOf("ZREALIZOWANE", "ANULOWANE"))
                }
                order("created_at", order = io.github.jan.supabase.postgrest.query.Order.DESCENDING)
            }.decodeList<OrderRecord>()

        val stolarze = client.from("leady_stolarze")
            .select().decodeList<Client>()

        return orders.map { order ->
            val firma = stolarze.find { it.id == order.klientId }
            OrderWithClient(
                order = order,
                klient = KlientInfo(nazwaFirmy = firma?.nazwa_firmy ?: "Nieznany klient")
            )
        }
    }

    suspend fun getCurrentUserName(): String {
        return try {
            val userId = getCurrentUserId() ?: return "Lacco" // Using String userId directly

            // Pobieramy rekord, gdzie ID pasuje do zalogowanego handlowca
            val profile = client.from("profiles") // ZMIEŃ "profiles" na nazwę swojej tabeli
                .select {
                    filter { eq("id", userId) }
                }.decodeSingle<HandlowiecProfile>()

            "${profile.first_name} ${profile.last_name}"
        } catch (e: Exception) {
            android.util.Log.e("LACCO_DEBUG", "Błąd profilu: ${e.message}")
            "Lacco" // Fallback, gdyby coś poszło nie tak
        }
    }
    // W Twoim SupabaseManager.kt
    suspend fun updateFcmToken(token: String) {
        // KLUCZOWE: Sprawdzenie, czy lateinit property 'client' została już utworzona
        if (!::client.isInitialized) {
            Log.e("LACCO_DEBUG", "Supabase client nie jest jeszcze gotowy. Pomijam aktualizację tokena.")
            return
        }

        try {
            // 1. Pobieramy aktualną sesję
            val session = client.auth.currentSessionOrNull()
            val userId = session?.user?.id

            if (userId == null) {
                Log.e("LACCO_DEBUG", "Błąd: Brak zalogowanego użytkownika w sesji!")
                return
            }

            Log.d("LACCO_DEBUG", "Próba zapisu tokena: $token dla ID: $userId")

            // 2. Wykonujemy update bezpośrednio na tabeli profiles
            client.from("profiles").update(
                {
                    set("fcm_token", token)
                }
            ) {
                filter {
                    eq("id", userId)
                }
            }

            Log.d("LACCO_DEBUG", "Sukces: Token zaktualizowany w profilu użytkownika.")

        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd Supabase podczas zapisu tokena: ${e.localizedMessage}")
            e.printStackTrace()
        }
    }

    // --- AI CHAT HISTORY ---
    suspend fun insertAiChatHistory(chat: AiChatHistory): Boolean {
        return try {
            client.from("ai_chat_history").insert(chat)
            true
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd dodawania historii czatu AI: ${e.message}", e)
            false
        }
    }

    // Zmień (userId: UUID) na (userId: String)
    suspend fun getAiChatHistory(userId: String): List<AiChatHistory> {
        return try {
            // Dodajemy klamry {} po select, aby móc użyć filtrów
            client.from("ai_chat_history")
                .select {
                    filter {
                        eq("user_id", userId)
                    }
                }
                .decodeList<AiChatHistory>()
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Error fetching history: ${e.message}")
            emptyList()
        }
    }
    suspend fun deleteFullChatSession(sessionId: String?): Boolean {
        if (sessionId == null) return false

        return try {
            Log.d("LACCO_DEBUG", "Usuwanie całej sesji: $sessionId")

            // Zamiast eq("id", ...), używamy eq("session_id", ...)"
            client.from("ai_chat_history").delete {
                filter {
                    eq("session_id", sessionId)
                }
            }

            true
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd podczas usuwania sesji: ${e.message}")
            false
        }
    }

    suspend fun markAsVisited(stolarzId: Int): Boolean {
        return try {
            // Aktualizujemy flagę na TRUE i ustawiamy aktualną datę
            SupabaseManager.client.from("lady_stolarze").update(
                mapOf(
                    "czy_odwiedzony" to true,
                    "ostatnia_wizyta" to java.time.OffsetDateTime.now().toString()
                )
            ) {
                filter { eq("id", stolarzId) }
            }
            true
        } catch (e: Exception) {
            Log.e("Supabase", "Błąd aktualizacji wizyty: ${e.message}")
            false
        }
    }

    // --- NOWA FUNKCJA DLA MODUŁU 'MOJE WYNIKI' ---
    suspend fun getSalesDataForPeriod(
        handlowiecId: String,
        startDate: String, // Ten argument nazywa się 'startDate'
        endDate: String    // Ten argument nazywa się 'endDate'
    ): List<OrderWithClient> {
        return try {
            // Poprawa: używamy nazw 'startDate' i 'endDate' z argumentów powyżej
            val startTime = "${startDate}T00:00:00Z"
            val endTime = "${endDate}T23:59:59Z"

            Log.d("Lacco_Debug", "Pobieranie zamówień: $startTime do $endTime")



            // ... reszta kodu mapująca response

            val response = client.from("zamowienia")
                .select(Columns.raw("*, leady_stolarze(nazwa_firmy)")) {
                    filter {
                        eq("handlowiec_id", handlowiecId)
                        gte("created_at", startTime)
                        lte("created_at", endTime)
                        isIn("status", listOf("ZREALIZOWANE", "W TRAKCIE", "NOWE"))
                    }
                }

            val ordersJson = response.decodeList<JsonObject>()

            ordersJson.map { orderJson ->
                val originalOrder = OrderRecord(
                    id = orderJson["id"]?.jsonPrimitive?.content ?: "",
                    klientId = orderJson["klient_id"]?.jsonPrimitive?.intOrNull ?: -1,
                    status = orderJson["status"]?.jsonPrimitive?.content ?: "NOWE",
                    sumaBrutto = orderJson["suma_brutto"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                    created_at = orderJson["created_at"]?.jsonPrimitive?.contentOrNull,
                    numer_zamowienia = orderJson["numer_zamowienia"]?.jsonPrimitive?.intOrNull
                )

                val clientName = orderJson["leady_stolarze"]?.jsonObject?.get("nazwa_firmy")?.jsonPrimitive?.contentOrNull ?: "Nieznany"

                OrderWithClient(
                    order = originalOrder,
                    klient = KlientInfo(nazwaFirmy = clientName)
                )
            }
        } catch (e: Exception) {
            Log.e("Lacco_Debug", "Błąd getSalesDataForPeriod: ${e.message}")
            emptyList()
        }
    }
// --- METODY DLA MODUŁU WYNIKÓW ---

    /**
     * Pobiera podsumowanie sprzedaży i masę dla handlowca w danym okresie
     */
    suspend fun getSalesSummary(userId: String, start: String, end: String): SalesSummary {
        return try {
            // 1. Pobieramy zamówienia
            val allOrders = client.from("zamowienia")
                .select(Columns.raw("created_at, suma_brutto, pozycje_zamowienia(ilosc)")) {
                    filter { eq("handlowiec_id", userId) }
                }.decodeList<OrderSummaryResponse>()

            // 2. Filtrujemy dokładnie po tym, co przysłał ViewModel (który już uciął datę do dzisiaj)
            val filteredOrders = allOrders.filter { order ->
                val orderDate = order.createdAt.take(10)
                orderDate >= start && orderDate <= end
            }

            val visitsCount = getVisitCount(userId, start, end)
            val totalTurnover = filteredOrders.sumOf { it.sumaBrutto }
            val totalMass = filteredOrders.flatMap { it.pozycjeZamowienia }.sumOf { it.ilosc }

            Log.d("Lacco_Summary", "Wykorzystany zakres: $start - $end | Obrót: $totalTurnover")

            SalesSummary(
                totalTurnover = totalTurnover,
                totalMass = totalMass,
                visitCount = visitsCount,
                growthPercentage = null
            )
        } catch (e: Exception) {
            Log.e("Lacco_Error", "Błąd: ${e.message}")
            SalesSummary(0.0, 0.0, 0, null)
        }
    }
    /**
     * Liczy wizyty u stolarzy w danym okresie.
     * Zakładam istnienie tabeli 'wizyty_log' (jeśli jej nie masz, podaj nazwę tabeli wizyt)
     */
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

    suspend fun getVisitCount(handlowiecId: String, startDate: String, endDate: String): Int {
        return try {
            Log.d("Lacco_Debug_Supabase", "Pobieranie wizyt do policzenia: $handlowiecId ($startDate - $endDate)")

            // 1. Pobieramy listę (zamiast samego count), aby móc ją ręcznie przefiltrować
            val response = client.from("leady_stolarze")
                .select(Columns.raw("id, ostatnia_wizyta")) {
                    filter {
                        eq("handlowiec", handlowiecId.trim())
                        // Usuwamy gte/lte stąd, bo i tak nie działały poprawnie
                    }
                }.decodeList<VisitResponse>() // Musisz mieć prosty model VisitResponse

            // 2. Filtrujemy w Kotlinie po dacie (ignorując czas, tylko RRRR-MM-DD)
            val filteredCount = response.filter { visit ->
                val visitDate = visit.ostatniaWizyta?.take(10) ?: ""
                visitDate >= startDate && visitDate <= endDate
            }.size

            Log.d("Lacco_Debug_Supabase", "Znaleziono wizyt po filtrze ręcznym: $filteredCount")
            filteredCount
        } catch (e: Exception) {
            Log.e("SupabaseManager", "Błąd getVisitCount: ${e.message}")
            0
        }
    }


    suspend fun getVisitedClientsNames(handlowiecId: String, startDate: String, endDate: String): List<String> {
        return try {
            val startTime = "${startDate}T00:00:00+00"
            val endTime = "${endDate}T23:59:59+00"
            Log.d("Lacco_Debug_Supabase", "FILTR getVisitedClientsNames SQL: $startTime - $endTime")

            // Używamy Columns.raw, aby przekazać nazwę kolumny jako String
            val response = client.from("leady_stolarze").select(Columns.raw("nazwa_firmy")) {
                filter {
                    eq("handlowiec", handlowiecId.trim())
                    gte("ostatnia_wizyta", startTime)
                    lte("ostatnia_wizyta", endTime)
                }
            }
            Log.d("Lacco_Debug_Supabase", "getVisitedClientsNames - raw response: ${response.data}")
            val data = response.decodeList<VisitedCompany>()
            Log.d("Lacco_Debug_Supabase", "getVisitedClientsNames - decoded data: $data")

            data.map { it.name }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()

        } catch (e: Exception) {
            Log.e("SupabaseManager", "Błąd pobierania firm: ${e.message}")
            emptyList()
        }
    }
    /**
     * Pobiera najlepszego klienta (Największy odbiorca)
     */
    suspend fun getBestClient(handlowiecId: String, startDate: String, endDate: String): ClientSales? {
        return try {
            val startTime = "${startDate}T00:00:00+00"
            val endTime = "${endDate}T23:59:59+00"
            Log.d("Lacco_Debug_Supabase", "FILTR getBestClient SQL: $startTime - $endTime")

            val response = client.from("zamowienia")
                .select(Columns.raw("klient_id, suma_brutto, leady_stolarze(nazwa_firmy)")) {
                    filter {
                        eq("handlowiec_id", handlowiecId)
                        gte("created_at", startTime)
                        lte("created_at", endTime)
                    }
                }
            Log.d("Lacco_Debug_Supabase", "getBestClient - raw response: ${response.data}")
            val data = response.decodeList<BestClientResponse>() // Zmiana na nową klasę danych
            Log.d("Lacco_Debug_Supabase", "getBestClient - decoded data: $data")

            val clientTotals = data.groupBy { it.klientId }
                .mapValues { entry -> entry.value.sumOf { it.sumaBrutto } }

            val topClientId = clientTotals.maxByOrNull { it.value }?.key ?: return null
            val topClientName = data.find { it.klientId == topClientId }?.leadyStolarze?.nazwaFirmy

            ClientSales(topClientId, topClientName ?: "Nieznany", clientTotals[topClientId] ?: 0.0)
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd getBestClient: ${e.message}", e)
            null
        }
    }

    /**
     * Pobiera najczęściej kupowany produkt (Top produkt)
     */
    suspend fun getTopProduct(userId: String, start: String, end: String): ProductSalesItem? {
        return try {
            val response = client.from("pozycje_zamowienia").select(Columns.raw("ilosc, produkty(nazwa), zamowienia!inner(handlowiec_id, created_at)")) {
                filter {
                    eq("zamowienia.handlowiec_id", userId)
                    gte("zamowienia.created_at", "${start}T00:00:00+00")
                    lte("zamowienia.created_at", "${end}T23:59:59+00")
                }
            }.decodeList<JsonObject>()

            val productStats = mutableMapOf<String, Double>()

            response.forEach { item ->
                // KLUCZOWA POPRAWKA: Sprawdzamy czy produkty nie są JsonNull
                val produktyNode = item["produkty"]
                if (produktyNode != null && produktyNode !is JsonNull) {
                    val name = produktyNode.jsonObject["nazwa"]?.jsonPrimitive?.contentOrNull ?: "Nieznany produkt"
                    val qty = item["ilosc"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    productStats[name] = productStats.getOrDefault(name, 0.0) + qty
                }
            }

            val top = productStats.maxByOrNull { it.value }
            if (top != null) {
// Zamień 0 na "0" (dodaj cudzysłów), aby zgadzał się typ String
                ProductSalesItem(productId = "0", productName = top.key, totalQuantitySold = top.value)            } else null

        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd getTopProduct: ${e.message}")
            null
        }
    }
    suspend fun getUserGoals(userId: String): SalesGoal? {
        return try {
            val response = client.from("sales_goals")
                .select {
                    filter {
                        eq("user_id", userId) // Tutaj 'eq' powinno zostać rozpoznane
                    }
                }
                .decodeSingleOrNull<SalesGoal>()

            Log.d("Lacco_Debug", "Pobrano cel z bazy: $response")
            response
        } catch (e: Exception) {
            Log.e("Lacco_Debug", "Błąd pobierania celów: ${e.message}")
            null
        }
    }
}