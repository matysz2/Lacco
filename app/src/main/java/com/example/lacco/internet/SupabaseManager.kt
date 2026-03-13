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
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// --- MODELE DANYCH ---

@Serializable
data class UserProfile(val id: String, val first_name: String? = null, val last_name: String? = null, val email: String? = null, val role: String? = null)

@Serializable
data class ColorRecord(
    val id: Int,
    val kod_koloru: String? = null,
    val nazwa_koloru: String? = null,
    val cena_za_kg: Double? = 0.0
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
    val grupa_cenowa: Int? = null
)

// Modele obsługujące relację ze zdjęć
@Serializable
data class OrderRecord(
    @SerialName("id") val id: String? = null,
    @SerialName("klient_id") val klientId: Int, // ZMIANA: Int zamiast String
    @SerialName("status") val status: String = "NOWE",
    @SerialName("suma_brutto") val sumaBrutto: Double,
    @SerialName("uwagi") val uwagi: String? = null
)

@Serializable
data class OrderItemRecord(
    @SerialName("zamowienie_id") val zamowienieId: String, // Poprawiona literówka (było zamowiej)
    @SerialName("produkt_id") val produktId: String,
    @SerialName("ilosc") val ilosc: Double,
    @SerialName("cena_zastosowana") val cenaZastosowana: Double // Dodano, bo w SQL jest NOT NULL
)

// --- MANAGER ---

object SupabaseManager {
    lateinit var client: SupabaseClient

    fun init(context: Context) {
        if (::client.isInitialized) return
        client = createSupabaseClient(
            supabaseUrl = "https://xsojbzwydgdjtaabgygd.supabase.co",
            supabaseKey = "sb_publishable_T_3SgA41PVcfqRd9tABVBw_R74aCIP_"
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
    fun getCurrentUserId(): String? = client.auth.currentUserOrNull()?.id
    fun isLoggedIn(): Boolean = client.auth.currentSessionOrNull() != null

    suspend fun fetchUserProfile(): Boolean {
        val userId = getCurrentUserId() ?: return false
        return try {
            val profile = client.from("profiles").select { filter { eq("id", userId) } }.decodeSingleOrNull<UserProfile>()
            profile != null
        } catch (e: Exception) { false }
    }

    // --- KLIENCI ---
    suspend fun getClientsForCurrentHandlowiec(): List<Client> {
        val userId = getCurrentUserId() ?: return emptyList()
        return try {
            client.from("leady_stolarze").select { filter { eq("handlowiec", userId) } }.decodeList()
        } catch (e: Exception) { emptyList() }
    }

    suspend fun insertClient(newClient: Client): Boolean {
        return try { client.from("leady_stolarze").insert(newClient); true }
        catch (e: Exception) { Log.e("LACCO_DEBUG", "Błąd dodawania klienta: ${e.message}"); false }
    }

    // --- ZAMÓWIENIA (Kluczowa sekcja) ---
    suspend fun submitOrder(order: OrderRecord, items: List<OrderItemRecord>): Boolean {
        return try {
            // 1. Wstawienie do 'zamowienia' (małe litery!)
            val insertedOrder = client.from("zamowienia").insert(order) {
                select()
            }.decodeSingle<OrderRecord>()

            val newOrderId = insertedOrder.id ?: return false

            // 2. Przygotowanie pozycji z ceną i poprawnym ID zamówienia
            val itemsWithId = items.map { it.copy(zamowienieId = newOrderId) }

            // 3. Wstawienie do 'pozycje_zamowienia'
            client.from("pozycje_zamowienia").insert(itemsWithId)
            true
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd wysyłki: ${e.message}")
            false
        }
    }

    // --- PRODUKTY, KOLORY I EDYCJA ---
    // W SupabaseManager.kt upewnij się, że masz ten import:
// import io.github.jan.supabase.postgrest.query.Columns

// W obiekcie SupabaseManager:

    suspend fun getProductsWithStock(): List<ProductWithStock> {
        return try {
            // Usuwamy 'cena_produ' z zapytania, żeby sprawdzić czy reszta działa
            client.from("produkty").select(columns = io.github.jan.supabase.postgrest.query.Columns.raw("""
            id, 
            kod_produktu, 
            nazwa, 
            jm, 
            opakowanie,
            stany_magazynowe(ilosc_dostepna, stan_minimalny)
        """.trimIndent())) {}.decodeList<ProductWithStock>()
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
}