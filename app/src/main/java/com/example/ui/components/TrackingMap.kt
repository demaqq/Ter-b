package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.BuildConfig
import com.example.model.GeoCoordinate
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

/** False until a real MAPS_API_KEY is set in .env; the built-in drawn map of Addis is used instead. */
val hasMapsKey: Boolean = BuildConfig.MAPS_API_KEY.let { it.isNotBlank() && it != "YOUR_GOOGLE_MAPS_API_KEY" }

internal fun GeoCoordinate.latLng() = LatLng(lat, lng)

/** Pickup, drop-off and the courier's last real position. The courier is hidden until a position was received. */
@Composable
fun TrackingMap(origin: GeoCoordinate, destination: GeoCoordinate, courier: GeoCoordinate?, dark: Boolean, modifier: Modifier = Modifier) {
    if (!hasMapsKey) {
        AddisCartographicMap(
            modifier = modifier.testTag("tracking_map"), style = if (dark) AddisMapStyle.NIGHT else AddisMapStyle.DAYLIGHT,
            routeOrigin = origin, routeDest = destination, courierCoord = courier
        )
        return
    }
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
        // A straight guide line, not a road route.
        Polyline(points = listOf(origin.latLng(), destination.latLng()), color = TerbInk.copy(alpha = 0.35f), width = 6f)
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
