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
data class N8nResponse(
    val output: String
)
@Serializable
data class HandlowiecProfile(
    val first_name: String,
    val last_name: String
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
        startDate: String,
        endDate: String
    ): List<OrderWithItemsAndClient> {
        return try {
            val ordersWithRelations = client.from("zamowienia")
                .select(Columns.raw("*, pozycje_zamowienia(*), leady_stolarze(nazwa_firmy)")) {
                    filter {
                        eq("handlowiec_id", handlowiecId)
                        gte("created_at", startDate)
                        lte("created_at", endDate)
                        isIn("status", listOf("ZREALIZOWANE", "W TRAKCIE", "NOWE"))
                    }
                    order("created_at", order = io.github.jan.supabase.postgrest.query.Order.DESCENDING)
                }
                .decodeList<JsonObject>() // ZMIANA: JsonObject zamiast Map<String, Any?>

            val results = mutableListOf<OrderWithItemsAndClient>()

            ordersWithRelations.forEach { orderJson ->
                val orderRecord = OrderRecord(
                    id = orderJson["id"]?.jsonPrimitive?.content,
                    klientId = orderJson["klient_id"]?.jsonPrimitive?.int ?: -1,
                    status = orderJson["status"]?.jsonPrimitive?.content ?: "UNKNOWN",
                    sumaBrutto = orderJson["suma_brutto"]?.jsonPrimitive?.double ?: 0.0,
                    uwagi = orderJson["uwagi"]?.jsonPrimitive?.contentOrNull,
                    created_at = orderJson["created_at"]?.jsonPrimitive?.contentOrNull,
                    numer_zamowienia = orderJson["numer_zamowienia"]?.jsonPrimitive?.intOrNull
                )

                val clientInfo = orderJson["leady_stolarze"]?.jsonObject
                val clientName = clientInfo?.get("nazwa_firmy")?.jsonPrimitive?.content ?: "Nieznany klient"

                val orderItemsArray = orderJson["pozycje_zamowienia"]?.jsonArray
                val items = orderItemsArray?.map { it.jsonObject }?.map { itemJson ->
                    OrderItemRecord(
                        id = itemJson["id"]?.jsonPrimitive?.content,
                        zamowienieId = itemJson["zamowienie_id"]?.jsonPrimitive?.content,
                        produktId = itemJson["produkt_id"]?.jsonPrimitive?.content,
                        kolorId = itemJson["kolor_id"]?.jsonPrimitive?.intOrNull,
                        ilosc = itemJson["ilosc"]?.jsonPrimitive?.double ?: 0.0,
                        opakowanie = itemJson["opakowanie"]?.jsonPrimitive?.contentOrNull,
                        cenaZastosowana = itemJson["cena_zastosowana"]?.jsonPrimitive?.double ?: 0.0,
                        nazwa = itemJson["nazwa"]?.jsonPrimitive?.contentOrNull,
                        wartoscNetto = itemJson["wartosc_netto"]?.jsonPrimitive?.doubleOrNull
                    )
                } ?: emptyList()

                orderRecord.id?.let { orderId ->
                    results.add(
                        OrderWithItemsAndClient(
                            orderId = orderId,
                            orderNumber = orderRecord.numer_zamowienia,
                            createdAt = orderRecord.created_at,
                            sumaBrutto = orderRecord.sumaBrutto,
                            klientId = orderRecord.klientId,
                            clientName = clientName,
                            handlowiecId = handlowiecId,
                            items = items
                        )
                    )
                }
            }
            results
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd pobierania danych sprzedaży: ${e.message}", e)
            emptyList()
        }
    }
// --- METODY DLA MODUŁU WYNIKÓW ---

    /**
     * Pobiera podsumowanie sprzedaży i masę dla handlowca w danym okresie
     */
    suspend fun getSalesSummary(handlowiecId: String, startDate: String, endDate: String): SalesSummary {
        return try {
            // Pobieramy zamówienia wraz z ich pozycjami, aby policzyć masę
            val ordersWithItems = client.from("zamowienia")
                .select(Columns.raw("suma_brutto, pozycje_zamowienia(ilosc)")) {
                    filter {
                        eq("handlowiec_id", handlowiecId)
                        gte("created_at", startDate)
                        lte("created_at", endDate)
                        isIn("status", listOf("NOWE", "W TRAKCIE", "ZREALIZOWANE"))
                    }
                }.decodeList<Map<String, Any?>>()

            var turnover = 0.0
            var mass = 0.0

            ordersWithItems.forEach { order ->
                turnover += (order["suma_brutto"] as? Double) ?: 0.0
                val items = order["pozycje_zamowienia"] as? List<Map<String, Any?>>
                items?.forEach { item ->
                    mass += (item["ilosc"] as? Double) ?: 0.0
                }
            }

            // Pobieramy liczbę wizyt (zakładając, że masz tabelę 'wizyty' lub logi)
            // Jeśli wizyty trzymasz w 'historia_ruchow' lub dedykowanej tabeli:
            val visits = getVisitCount(handlowiecId, startDate, endDate)

            SalesSummary(totalTurnover = turnover, totalMass = mass, visitCount = visits)
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd SalesSummary: ${e.message}")
            SalesSummary()
        }
    }

    /**
     * Liczy wizyty u stolarzy w danym okresie.
     * Zakładam istnienie tabeli 'wizyty_log' (jeśli jej nie masz, podaj nazwę tabeli wizyt)
     */
// Wewnątrz obiektu SupabaseManager
    suspend fun getVisitCount(handlowiecId: String, startDate: String, endDate: String): Int {
        return try {
            val response = client.from("leady_stolarze").select {
                filter {
                    eq("handlowiec", handlowiecId.trim())
                    gte("ostatnia_wizyta", startDate)
                    lte("ostatnia_wizyta", endDate)
                }
                count(io.github.jan.supabase.postgrest.query.Count.EXACT)
            }
            response.countOrNull()?.toInt() ?: 0
        } catch (e: Exception) {
            Log.e("SupabaseManager", "Błąd getVisitCount: ${e.message}")
            0
        }
    }


    suspend fun getVisitedClientsNames(handlowiecId: String, startDate: String, endDate: String): List<String> {
        return try {
            // Używamy Columns.raw, aby przekazać nazwę kolumny jako String
            val response = client.from("leady_stolarze").select(Columns.raw("nazwa_firmy")) {
                filter {
                    eq("handlowiec", handlowiecId.trim())
                    gte("ostatnia_wizyta", startDate)
                    lte("ostatnia_wizyta", endDate)
                }
            }

            val data = response.decodeList<VisitedCompany>()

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
            val data = client.from("zamowienia")
                .select(Columns.raw("klient_id, suma_brutto, leady_stolarze(nazwa_firmy)")) {
                    filter {
                        eq("handlowiec_id", handlowiecId)
                        gte("created_at", startDate)
                        lte("created_at", endDate)
                    }
                }.decodeList<Map<String, Any?>>()

            val clientTotals = data.groupBy { it["klient_id"] }
                .mapValues { entry -> entry.value.sumOf { (it["suma_brutto"] as? Double) ?: 0.0 } }

            val topClientId = clientTotals.maxByOrNull { it.value }?.key ?: return null
            val topClientName = (data.find { it["klient_id"] == topClientId }?.get("leady_stolarze") as? Map<*, *>)?.get("nazwa_firmy") as? String

            ClientSales(topClientId as Int, topClientName ?: "Nieznany", clientTotals[topClientId] ?: 0.0)
        } catch (e: Exception) { null }
    }

    /**
     * Pobiera najczęściej kupowany produkt (Top produkt)
     */
    suspend fun getTopProduct(handlowiecId: String, startDate: String, endDate: String): ProductSalesItem? {
        return try {
            val items = client.from("pozycje_zamowienia")
                .select(Columns.raw("produkt_id, ilosc, nazwa, zamowienia!inner(handlowiec_id, created_at)")) {
                    filter {
                        eq("zamowienia.handlowiec_id", handlowiecId)
                        gte("zamowienia.created_at", startDate)
                        lte("zamowienia.created_at", endDate)
                    }
                }.decodeList<Map<String, Any?>>()

            val productTotals = items.groupBy { it["produkt_id"] }
                .mapValues { entry -> entry.value.sumOf { (it["ilosc"] as? Double) ?: 0.0 } }

            val topProductId = productTotals.maxByOrNull { it.value }?.key as? String ?: return null
            val productName = items.find { it["produkt_id"] == topProductId }?.get("nazwa") as? String

            ProductSalesItem(
                topProductId,
                productName ?: "Produkt",
                productTotals[topProductId] ?: 0.0
            )
        } catch (e: Exception) { null }
    }

}
