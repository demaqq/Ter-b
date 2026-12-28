package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.ui.screens.TERB_DARK_MAP_STYLE_JSON
import com.example.ui.screens.TERB_LIGHT_MAP_STYLE_JSON
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbYellow
import com.example.ui.theme.TerbYellowDark
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun GoogleMapsRealView(
    modifier: Modifier = Modifier,
    originCoord: GeoCoordinate = GeoCoordinate(9.0105, 38.7618),
    destCoord: GeoCoordinate = GeoCoordinate(8.9952, 38.7884),
    courierProgress: Float = 0.45f,
    vehicleType: DeliveryVehicleType = DeliveryVehicleType.MOTORBIKE,
    isDelivered: Boolean = false,
    storeName: String = "Kategna Restaurant",
    customerAddress: String = "Bole Atlas, Addis Ababa",
    topCardOffset: Dp = 56.dp,
    onSwitchToVector: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val hasMapsApiKey = remember {
        val key = try { BuildConfig.MAPS_API_KEY } catch (_: Exception) { "" }
        key.isNotBlank() && key != "YOUR_GOOGLE_MAPS_API_KEY"
    }

    var useNativeSdk by remember(hasMapsApiKey) { mutableStateOf(hasMapsApiKey) }
    var mapStyle by remember { mutableStateOf(AddisMapStyle.DAYLIGHT) }
    var recenterTrigger by remember { mutableIntStateOf(0) }

    val clampedProgress = courierProgress.coerceIn(0f, 1f)
    val curLat = originCoord.lat + (destCoord.lat - originCoord.lat) * clampedProgress
    val curLng = originCoord.lng + (destCoord.lng - originCoord.lng) * clampedProgress

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (hasMapsApiKey && useNativeSdk) {
            NativeGoogleMapsSdkView(
                modifier = Modifier.fillMaxSize(),
                originCoord = originCoord,
                destCoord = destCoord,
                curLat = curLat,
                curLng = curLng,
                progress = clampedProgress,
                mapStyle = mapStyle,
                storeName = storeName,
                customerAddress = customerAddress,
                recenterTrigger = recenterTrigger
            )
        } else {
            AddisCartographicMap(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("tracking_cartographic_map"),
                style = mapStyle,
                showTraffic = true,
                showRoamingCouriers = true,
                routeOrigin = originCoord,
                routeDest = destCoord,
                courierProgress = clampedProgress,
                isDelivered = isDelivered,
                vehicleType = vehicleType,
                recenterTrigger = recenterTrigger,
                scaleBarBottomPadding = 58.dp
            )
        }

        // Compact Floating Tool Dock (Right)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 5.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp, top = topCardOffset * 0.4f)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (hasMapsApiKey) {
                    IconButton(
                        onClick = { useNativeSdk = !useNativeSdk },
                        modifier = Modifier.testTag("map_engine_toggle")
                    ) {
                        Text(
                            text = if (useNativeSdk) "SDK" else "MAP",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = if (useNativeSdk) GoogleBlue else TerbYellowDark
                        )
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                }

                IconButton(
                    onClick = {
                        val values = AddisMapStyle.values()
                        mapStyle = values[(mapStyle.ordinal + 1) % values.size]
                    },
                    modifier = Modifier.testTag("tracking_layer_toggle")
                ) {
                    Icon(
                        Icons.Default.Layers,
                        contentDescription = "Cycle Map Style",
                        tint = if (mapStyle != AddisMapStyle.DAYLIGHT) GoogleBlue else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }

                HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                IconButton(
                    onClick = { recenterTrigger++ },
                    modifier = Modifier.testTag("tracking_recenter_button")
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = "Recenter on Courier",
                        tint = GoogleBlue,
                        modifier = Modifier.size(19.dp)
                    )
                }

                if (onSwitchToVector != null) {
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    IconButton(
                        onClick = { onSwitchToVector() },
                        modifier = Modifier.testTag("tracking_switch_vector_button")
                    ) {
                        Icon(
                            Icons.Default.Speed,
                            contentDescription = "Switch to Navigation View",
                            tint = TerbYellowDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Bottom Google-Maps-Style Directions Bar
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(if (isDelivered) TerbEmerald else TerbYellow, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isDelivered) "Delivered • $customerAddress" else "To $customerAddress",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Pickup: $storeName",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = { openGoogleMapsNavigation(context, originCoord, destCoord) },
                    colors = ButtonDefaults.buttonColors(containerColor = GoogleBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("tracking_open_google_maps_button")
                ) {
                    Icon(
                        Icons.Default.Directions,
                        contentDescription = "Open in Google Maps App",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Directions",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun openGoogleMapsNavigation(
    context: Context,
    origin: GeoCoordinate,
    dest: GeoCoordinate
) {
    try {
        val gmmIntentUri = Uri.parse("google.navigation:q=${dest.lat},${dest.lng}&mode=d")
        val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val webUri = Uri.parse(
                "https://www.google.com/maps/dir/?api=1&origin=${origin.lat},${origin.lng}&destination=${dest.lat},${dest.lng}&travelmode=driving"
            )
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    } catch (_: Exception) {
        val webUri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&origin=${origin.lat},${origin.lng}&destination=${dest.lat},${dest.lng}"
        )
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
    }
}

@Composable
fun NativeGoogleMapsSdkView(
    modifier: Modifier = Modifier,
    originCoord: GeoCoordinate,
    destCoord: GeoCoordinate,
    curLat: Double,
    curLng: Double,
    progress: Float = 0.45f,
    mapStyle: AddisMapStyle = AddisMapStyle.DAYLIGHT,
    storeName: String,
    customerAddress: String,
    recenterTrigger: Int = 0
) {
    val courierLatLng = remember(curLat, curLng) { LatLng(curLat, curLng) }
    val originLatLng = remember(originCoord) { LatLng(originCoord.lat, originCoord.lng) }
    val destLatLng = remember(destCoord) { LatLng(destCoord.lat, destCoord.lng) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(courierLatLng, 14.0f)
    }

    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(courierLatLng, 15.0f),
                durationMs = 480
            )
        }
    }

    // Smooth curved 24-point route between origin and destination
    val routePoints = remember(originLatLng, destLatLng) {
        val dLat = destLatLng.latitude - originLatLng.latitude
        val dLng = destLatLng.longitude - originLatLng.longitude
        val ctrlLat = (originLatLng.latitude + destLatLng.latitude) / 2.0 - dLng * 0.22
        val ctrlLng = (originLatLng.longitude + destLatLng.longitude) / 2.0 + dLat * 0.22
        val steps = 24
        (0..steps).map { i ->
            val t = i.toDouble() / steps
            val inv = 1.0 - t
            LatLng(
                inv * inv * originLatLng.latitude + 2 * inv * t * ctrlLat + t * t * destLatLng.latitude,
                inv * inv * originLatLng.longitude + 2 * inv * t * ctrlLng + t * t * destLatLng.longitude
            )
        }
    }

    val splitIndex = (routePoints.lastIndex * progress.coerceIn(0f, 1f)).toInt().coerceIn(0, routePoints.lastIndex)
    val completedPoints = remember(routePoints, splitIndex) {
        routePoints.take((splitIndex + 1).coerceAtLeast(1))
    }

    val properties = remember(mapStyle) {
        val styleJson = if (mapStyle == AddisMapStyle.NIGHT) TERB_DARK_MAP_STYLE_JSON else TERB_LIGHT_MAP_STYLE_JSON
        MapProperties(
            mapType = if (mapStyle == AddisMapStyle.TERRAIN) MapType.HYBRID else MapType.NORMAL,
            isTrafficEnabled = true,
            isBuildingEnabled = true,
            mapStyleOptions = if (mapStyle == AddisMapStyle.TERRAIN) null else runCatching { MapStyleOptions(styleJson) }.getOrNull()
        )
    }
    val uiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            compassEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = properties,
        uiSettings = uiSettings
    ) {
        key("origin") {
            val icon = remember { runCatching { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN) }.getOrNull() }
            Marker(
                state = remember(originLatLng) { MarkerState(position = originLatLng) },
                title = storeName,
                snippet = "Pickup Location",
                icon = icon
            )
        }
        key("dest") {
            val icon = remember { runCatching { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED) }.getOrNull() }
            Marker(
                state = remember(destLatLng) { MarkerState(position = destLatLng) },
                title = customerAddress,
                snippet = "Delivery Dropoff",
                icon = icon
            )
        }
        key("courier") {
            val courierMarkerState = remember { MarkerState(position = courierLatLng) }
            LaunchedEffect(courierLatLng) { courierMarkerState.position = courierLatLng }
            val icon = remember { runCatching { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE) }.getOrNull() }
            Marker(
                state = courierMarkerState,
                title = "Terb Express Courier",
                snippet = "En route",
                icon = icon
            )
        }

        Polyline(points = routePoints, color = Color.White, width = 16f)
        Polyline(points = routePoints, color = GoogleBlue.copy(alpha = 0.45f), width = 10f)
        if (completedPoints.size >= 2) {
            Polyline(points = completedPoints, color = TerbEmerald, width = 11f)
        }
    }
}
