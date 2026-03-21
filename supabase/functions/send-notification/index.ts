import { serve } from "https://deno.land/std@0.168.0/http/server.ts"
import { createClient } from "https://esm.sh/@supabase/supabase-js@2"
import { create, getNumericDate } from "https://deno.land/x/djwt@v2.8/mod.ts"

serve(async (req) => {
  try {
    const { record, old_record } = await req.json()

    // 1. Sprawdzenie zmiany statusu
    const oldStatus = old_record?.status?.toLowerCase()
    const newStatus = record?.status?.toLowerCase()
    
    if (oldStatus === newStatus) {
      return new Response("Brak zmiany", { status: 200 })
    }

    // 2. Klient Supabase
    const supabase = createClient(
      Deno.env.get('SUPABASE_URL') ?? '',
      Deno.env.get('SUPABASE_SERVICE_ROLE_KEY') ?? ''
    )

    // 3. Pobranie tokena FCM z tabeli profiles
    const { data: profile } = await supabase
      .from('profiles')
      .select('fcm_token')
      .eq('id', record.handlowiec_id)
      .single()

    if (!profile?.fcm_token) {
      console.log("Brak tokena dla handlowca:", record.handlowiec_id)
      return new Response("Brak tokena", { status: 200 })
    }

    // --- NOWY KROK: Pobranie nazwy firmy z tabeli leady_stolarze ---
    const { data: stolarz } = await supabase
      .from('leady_stolarze')
      .select('nazwa_firmy')
      .eq('id', record.klient_id)
      .single()

    const nazwaFirmy = stolarz?.nazwa_firmy || "Klient nieznany"

    // 4. Autoryzacja Google (JWT)
    const serviceAccount = JSON.parse(Deno.env.get('FIREBASE_SERVICE_ACCOUNT_KEY') || '{}')
    
    const jwt = await create(
      { alg: "RS256", typ: "JWT" },
      {
        iss: serviceAccount.client_email,
        sub: serviceAccount.client_email,
        aud: "https://oauth2.googleapis.com/token",
        iat: getNumericDate(0),
        exp: getNumericDate(3600),
        scope: "https://www.googleapis.com/auth/firebase.messaging",
      },
      await crypto.subtle.importKey(
        "pkcs8",
        Uint8Array.from(atob(serviceAccount.private_key.replace(/-----(BEGIN|END) PRIVATE KEY-----|\n/g, "")), c => c.charCodeAt(0)),
        { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
        false,
        ["sign"]
      )
    )

    const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
      method: "POST",
      body: new URLSearchParams({ grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer", assertion: jwt }),
    })
    
    const { access_token } = await tokenRes.json()

    // 5. WYSYŁKA DO GOOGLE (Konfiguracja Data-only dla Androida)
    const fcmResponse = await fetch(
      `https://fcm.googleapis.com/v1/projects/${serviceAccount.project_id}/messages:send`,
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Authorization': `Bearer ${access_token}`,
        },
        body: JSON.stringify({
          message: {
            token: profile.fcm_token,
            // UWAGA: Nie używamy sekcji "notification", aby Android zawsze wywołał onMessageReceived
            data: {
              title: "Lacco: Zmiana statusu! 📦",
              body: `Zamówienie ${record.numer_zamowienia} ma status: ${record.status} dla: ${nazwaFirmy}`,
              OPEN_ORDER_NUMBER: record.numer_zamowienia.toString(),
              type: "ORDER_UPDATE"
            },
            android: {
              priority: "high"
            }
          }
        }),
      }
    )

    const result = await fcmResponse.json()
    console.log("SUKCES GOOGLE:", JSON.stringify(result))
    return new Response(JSON.stringify(result), { status: 200 })

  } catch (err) {
    console.error("BŁĄD:", err.message)
    return new Response(err.message, { status: 500 })
  }
})