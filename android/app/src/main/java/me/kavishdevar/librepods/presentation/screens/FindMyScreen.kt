package me.kavishdevar.librepods.presentation.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.webkit.WebView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import me.kavishdevar.librepods.presentation.components.StyledToggle
import me.kavishdevar.librepods.presentation.viewmodel.AirPodsViewModel
import java.text.DateFormat
import java.util.Date

private data class MapPoint(val latitude: Double, val longitude: Double, val timeMillis: Long)

@Composable
fun FindMyScreen(viewModel: AirPodsViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val preferences = remember { context.getSharedPreferences("find_my", Context.MODE_PRIVATE) }
    var currentLocation by remember { mutableStateOf(readLastLocation(context)) }
    var separationAlerts by remember { mutableStateOf(preferences.getBoolean("separation_alerts", false)) }
    val storedPoint = remember(state.nearbyAirPods?.lastSeen) { readStoredPoint(preferences) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { currentLocation = readLastLocation(context) }

    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else {
            currentLocation = readLastLocation(context)
        }
    }
    LaunchedEffect(state.nearbyAirPods?.lastSeen, currentLocation) {
        val location = currentLocation ?: return@LaunchedEffect
        val nearby = state.nearbyAirPods ?: return@LaunchedEffect
        preferences.edit {
            putLong("last_lat_bits", location.latitude.toBits())
            putLong("last_lon_bits", location.longitude.toBits())
            putLong("last_seen", nearby.lastSeen)
        }
    }

    val point = state.nearbyAirPods?.let { nearby ->
        currentLocation?.let { MapPoint(it.latitude, it.longitude, nearby.lastSeen) }
    } ?: storedPoint
    val phoneHasUwb = remember { context.packageManager.hasSystemFeature("android.hardware.uwb") }
    val ownerSessionAvailable = false
    val rangingMethod = if (phoneHasUwb && ownerSessionAvailable) "UWB precision" else "Bluetooth signal"

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 84.dp))
        Text("Find My", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Devices", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))

        FindMyMap(point = point, current = currentLocation)
        Spacer(Modifier.height(12.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(state.deviceName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    point?.let { "Last seen near this phone · ${DateFormat.getDateTimeInstance().format(Date(it.timeMillis))}" }
                        ?: "No local or network location yet",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            point?.let {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        "geo:${it.latitude},${it.longitude}?q=${it.latitude},${it.longitude}".toUri(),
                                    )
                                )
                            }
                        },
                        enabled = point != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Directions") }
                    Button(onClick = {}, enabled = false, modifier = Modifier.weight(1f)) { Text("Play Sound") }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        NearbyGuidance(
            rssi = state.nearbyAirPods?.rssi,
            method = rangingMethod,
            phoneHasUwb = phoneHasUwb,
            ownerSessionAvailable = ownerSessionAvailable,
        )

        Spacer(Modifier.height(12.dp))
        StyledToggle(
            title = "Alerts",
            label = "Notify when left behind",
            description = "Uses the local verified AirPods BLE signal; network separation alerts require Apple Find My setup.",
            checked = separationAlerts,
            onCheckedChange = {
                separationAlerts = it
                preferences.edit { putBoolean("separation_alerts", it) }
            },
        )

        Spacer(Modifier.height(12.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(18.dp)) {
                Text("Apple Find My network", fontWeight = FontWeight.SemiBold)
                Text(
                    "Account sign-in, encrypted network reports, Lost Mode, and the AirPods case sound command are unavailable until LibrePods has a verified owner-session client.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = {}, enabled = false, modifier = Modifier.align(Alignment.End)) { Text("Set up iCloud") }
            }
        }

        Spacer(Modifier.height(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 20.dp))
    }
}

@Composable
private fun NearbyGuidance(
    rssi: Int?,
    method: String,
    phoneHasUwb: Boolean,
    ownerSessionAvailable: Boolean,
) {
    val strength = rssi?.let { ((it + 100f) / 60f).coerceIn(0f, 1f) } ?: 0f
    val guidance = when {
        rssi == null -> "Searching for the verified AirPods advertisement…"
        rssi >= -50 -> "Very close"
        rssi >= -65 -> "Close"
        rssi >= -80 -> "Nearby"
        else -> "Farther away"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(28.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Find Nearby", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text("$guidance · $method", color = MaterialTheme.colorScheme.primary)
            LinearProgressIndicator(progress = { strength }, modifier = Modifier.fillMaxWidth())
            Text(rssi?.let { "$it dBm" } ?: "No recent signal", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (phoneHasUwb && !ownerSessionAvailable) {
                Text(
                    "This phone has UWB, but the AirPods owner-session parameters are unavailable, so LibrePods automatically uses BLE.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun FindMyMap(point: MapPoint?, current: Location?) {
    val html = remember(point, current) { mapHtml(point, current) }
    Card(shape = RoundedCornerShape(28.dp)) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    tag = html
                    loadDataWithBaseURL("https://librepods.local/", html, "text/html", "UTF-8", null)
                }
            },
            update = {
                if (it.tag != html) {
                    it.tag = html
                    it.loadDataWithBaseURL("https://librepods.local/", html, "text/html", "UTF-8", null)
                }
            },
            onRelease = WebView::destroy,
            modifier = Modifier.fillMaxWidth().height(260.dp),
        )
    }
}

private fun mapHtml(point: MapPoint?, current: Location?): String {
    val centerLat = point?.latitude ?: current?.latitude ?: 0.0
    val centerLon = point?.longitude ?: current?.longitude ?: 0.0
    val zoom = if (point != null || current != null) 15 else 2
    val markers = buildString {
        current?.let { append("L.circleMarker([${it.latitude},${it.longitude}],{radius:8,color:'#1687ff'}).addTo(map).bindPopup('This phone');") }
        point?.let { append("L.marker([${it.latitude},${it.longitude}]).addTo(map).bindPopup('AirPods last seen near this phone');") }
    }
    return """
        <!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
        <style>html,body,#map{height:100%;margin:0;background:#dfe8ef}</style></head><body><div id="map"></div>
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script><script>
        const map=L.map('map',{zoomControl:false}).setView([$centerLat,$centerLon],$zoom);
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap'}).addTo(map);
        $markers
        </script></body></html>
    """.trimIndent()
}

private fun readStoredPoint(preferences: android.content.SharedPreferences): MapPoint? {
    if (!preferences.contains("last_lat_bits") || !preferences.contains("last_lon_bits")) return null
    return MapPoint(
        Double.fromBits(preferences.getLong("last_lat_bits", 0L)),
        Double.fromBits(preferences.getLong("last_lon_bits", 0L)),
        preferences.getLong("last_seen", 0L),
    )
}

private fun readLastLocation(context: Context): Location? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
    ) return null
    val manager = context.getSystemService(LocationManager::class.java)
    return manager.getProviders(true).mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
        .maxByOrNull(Location::getTime)
}
