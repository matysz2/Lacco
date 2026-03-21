# Lacco - System Zarządzania Sprzedażą Lakierów

**Lacco** to profesjonalna aplikacja mobilna dedykowana dla handlowców i kierowników w branży lakierniczej. System automatyzuje procesy doradztwa technicznego (AI), monitoruje relacje z klientami (CRM) oraz analizuje wyniki sprzedaży w czasie rzeczywistym.

## 🚀 Kluczowe Funkcjonalności

- **Asystent AI:** Inteligentne doradztwo w zakresie doboru lakierów i rozwiązywania problemów technicznych u klienta.
- **Lada Stolarze (CRM):** Baza danych klientów z automatycznym systemem monitorowania wizyt (cykl 7-dniowy).
- **Twoje Wyniki:** Panel analityczny pokazujący realizację planu i aktywność w terenie (np. Tarnów i okolice).
- **Mapa Klientów:** Wizualizacja lokalizacji stolarzy zintegrowana z Google Maps / OSM.
- **Powiadomienia:** System Firebase Cloud Messaging dla ważnych komunikatów systemowych.

## 🛠️ Stos technologiczny

- **Język:** Kotlin (Android SDK)
- **Backend:** Supabase (PostgreSQL, Auth, Realtime)
- **Komunikacja:** Ktor Client, Serialization JSON
- **UI:** ViewBinding, Material Design
- **Lokalizacja:** Google Play Services Maps & Location

## 🔐 Bezpieczeństwo i Konfiguracja

Projekt wykorzystuje plik `local.properties` oraz dedykowaną klasę `Config.kt` (nieobjętą kontrolą wersji) do przechowywania kluczy API.

### Instrukcja uruchomienia:
1. Sklonuj repozytorium.
2. Stwórz plik `Config.kt` w pakiecie `com.example.lacco`.
3. Wpisz swoje klucze `SUPABASE_URL` oraz `SUPABASE_KEY`.
4. Wykonaj skrypt SQL znajdujący się w dokumentacji bazy, aby przygotować tabelę `lady_stolarze`.

## 📈 Rozwój projektu (Roadmap)

- [x] Integracja z Supabase i autoryzacja.
- [x] System automatycznego wygasania statusu wizyt (7 dni).
- [ ] Implementacja pełnego modułu "Twoje Wyniki".
- [ ] Rozbudowa bazy wiedzy AI o specyficzne karty techniczne lakierów.

---
© 2026 Lacco App - Rozwiązania dla Przemysłu Drzewnego.
