package com.example.lacco.activity

import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.lacco.R
import com.example.lacco.internet.SupabaseManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.util.Locale

class MapActivity : AppCompatActivity() {

    private lateinit var map: MapView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Konfiguracja biblioteki OSM
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))

        setContentView(R.layout.activity_map)

        map = findViewById(R.id.mapView)
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)

        // Ustawienie widoku na Twój region (Tarnów)
        val mapController = map.controller
        mapController.setZoom(12.0)
        val startPoint = GeoPoint(50.0121, 20.9858)
        mapController.setCenter(startPoint)

        loadClientsToMap()
    }

    private fun loadClientsToMap() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val klienci = SupabaseManager.getClientsForCurrentHandlowiec()

                for (klient in klienci) {
                    val adres = klient.adres
                    if (!adres.isNullOrBlank()) {
                        val punkt = getPointFromAddress(adres)

                        if (punkt != null) {
                            withContext(Dispatchers.Main) {
                                addMarker(punkt, klient.nazwa_firmy, adres)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                if (e !is CancellationException) {
                    Log.e("LACCO_DEBUG", "Błąd ładowania: ${e.message}")
                }
            }
        }
    }

    private fun getPointFromAddress(address: String): GeoPoint? {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocationName(address, 1)

            if (!addresses.isNullOrEmpty()) {
                val location = addresses[0]
                GeoPoint(location.latitude, location.longitude)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("LACCO_DEBUG", "Błąd geocodingu dla adresu: $address - ${e.message}")
            null
        }
    }

    private fun addMarker(point: GeoPoint, title: String, address: String) {
        val marker = Marker(map)
        marker.position = point
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marker.title = title
        marker.subDescription = "Adres: $address"

        marker.setOnMarkerClickListener { m, _ ->
            m.showInfoWindow()
            val btn = findViewById<Button>(R.id.btnNavigate)
            btn.visibility = View.VISIBLE
            btn.setOnClickListener { openNavigation(address) }
            map.controller.animateTo(m.position)
            true
        }
        map.overlays.add(marker)
        map.invalidate()
    }

    private fun openNavigation(address: String) {
        val uri = Uri.parse("google.navigation:q=$address")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        intent.setPackage("com.google.android.apps.maps")
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }
}
