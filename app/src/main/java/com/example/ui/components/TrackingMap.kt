package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.RoadRoute
import com.example.data.RouteService
import com.example.model.GeoCoordinate
import java.util.Locale
import com.example.ui.theme.TerbInk
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

/** False until a real MAPS_API_KEY is set in .env; the free OpenStreetMap street map is used instead. */
val hasMapsKey: Boolean = BuildConfig.MAPS_API_KEY.let { it.isNotBlank() && it != "YOUR_GOOGLE_MAPS_API_KEY" }

internal fun GeoCoordinate.latLng() = LatLng(lat, lng)

/**
 * Pickup, drop-off, the road route between them and the courier's last real position (hidden until one
 * was received). Google Maps with a key, otherwise OpenStreetMap. A chip shows the road distance and time.
 */
@Composable
fun TrackingMap(origin: GeoCoordinate, destination: GeoCoordinate, courier: GeoCoordinate?, dark: Boolean, modifier: Modifier = Modifier) {
    var road by remember(origin, destination) { mutableStateOf<RoadRoute?>(null) }
    LaunchedEffect(origin, destination) { road = RouteService.road(origin, destination) }
    val line = road?.points ?: listOf(origin, destination)
    Box(modifier) {
        if (hasMapsKey) GoogleTrackingMap(origin, destination, courier, line, dark, Modifier.matchParentSize())
        else StreetMap(
            pins = listOfNotNull(
                MapPin("pickup", origin, PinKind.PICKUP), MapPin("dropoff", destination, PinKind.DROPOFF),
                courier?.let { MapPin("courier", it, PinKind.COURIER) }
            ),
            modifier = Modifier.matchParentSize().testTag("tracking_map"), route = line,
            focus = MapFocus.Fit(listOf(origin, destination)), focusKey = origin to destination
        )
        road?.let { r ->
            Text(
                String.format(Locale.US, "%.1f km · %d min", r.km, r.minutes),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun GoogleTrackingMap(origin: GeoCoordinate, destination: GeoCoordinate, courier: GeoCoordinate?, line: List<GeoCoordinate>, dark: Boolean, modifier: Modifier) {
    val camera = rememberCameraPositionState()
    val points = listOfNotNull(origin, destination, courier)
    GoogleMap(
        modifier = modifier.testTag("tracking_map"), cameraPositionState = camera,
        properties = remember(dark) { MapProperties(mapStyleOptions = MapStyleOptions(if (dark) TERB_DARK_MAP_STYLE_JSON else TERB_LIGHT_MAP_STYLE_JSON)) },
        uiSettings = remember { MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false) },
        onMapLoaded = {
            val b = LatLngBounds.builder().apply { points.forEach { include(it.latLng()) } }.build()
            camera.move(CameraUpdateFactory.newLatLngBounds(b, 120))
        }
    ) {
        Marker(state = remember(origin) { MarkerState(origin.latLng()) }, icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
        Marker(state = remember(destination) { MarkerState(destination.latLng()) }, icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        // The road route when the router answered, otherwise a straight guide line.
        Polyline(points = line.map { it.latLng() }, color = TerbInk.copy(alpha = 0.7f), width = 10f)
        if (courier != null) {
            val state = remember { MarkerState(courier.latLng()) }
            LaunchedEffect(courier) { state.position = courier.latLng() }
            Marker(state = state, icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW), zIndex = 1f)
        }
    }
}

internal const val TERB_LIGHT_MAP_STYLE_JSON = """[{"featureType":"poi.business","stylers":[{"visibility":"off"}]},{"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#fef3c7"}]}]"""
internal const val TERB_DARK_MAP_STYLE_JSON = """[
{"elementType":"geometry","stylers":[{"color":"#0f1520"}]},{"elementType":"labels.text.fill","stylers":[{"color":"#94a3b8"}]},
{"elementType":"labels.text.stroke","stylers":[{"color":"#0f1520"}]},{"featureType":"water","elementType":"geometry","stylers":[{"color":"#153452"}]},
{"featureType":"road","elementType":"geometry","stylers":[{"color":"#243044"}]},{"featureType":"poi.business","stylers":[{"visibility":"off"}]}]"""
