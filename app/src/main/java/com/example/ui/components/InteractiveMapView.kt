package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbYellow
import com.example.ui.theme.TerbYellowDark

@Composable
fun InteractiveMapView(
    modifier: Modifier = Modifier,
    originCoord: GeoCoordinate = GeoCoordinate(9.0105, 38.7618),
    destCoord: GeoCoordinate = GeoCoordinate(8.9952, 38.7884),
    courierProgress: Float = 0.5f,
    isDelivered: Boolean = false,
    vehicleType: DeliveryVehicleType = DeliveryVehicleType.MOTORBIKE,
    showControls: Boolean = true,
    showNavigationHeader: Boolean = false,
    navHeaderTopOffset: Dp = 56.dp
) {
    var showTraffic by remember { mutableStateOf(true) }
    var mapStyle by remember { mutableStateOf(AddisMapStyle.DAYLIGHT) }
    var zoomDeltaTrigger by remember { mutableStateOf(0 to 1f) }
    var recenterTrigger by remember { mutableIntStateOf(0) }

    Box(modifier = modifier.fillMaxSize()) {
        AddisCartographicMap(
            modifier = Modifier.fillMaxSize(),
            style = mapStyle,
            showTraffic = showTraffic,
            showRoamingCouriers = true,
            routeOrigin = originCoord,
            routeDest = destCoord,
            courierProgress = courierProgress,
            isDelivered = isDelivered,
            vehicleType = vehicleType,
            zoomDeltaTrigger = zoomDeltaTrigger,
            recenterTrigger = recenterTrigger,
            scaleBarBottomPadding = 12.dp
        )

        if (showNavigationHeader) {
            val statusLabel = if (isDelivered) "በመድረሻው ደርሰዋል" else "በ 150 ሜትር ወደ ቦሌ መንገድ ይታጠፉ"
            val subLabel = if (isDelivered) "Arrived at destination" else "In 150m, turn right onto Africa Ave (Bole Rd)"
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDelivered) TerbEmerald else Color(0xFF0F172A).copy(alpha = 0.94f),
                border = BorderStroke(1.dp, if (isDelivered) Color.White.copy(alpha = 0.35f) else TerbYellow.copy(alpha = 0.5f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = navHeaderTopOffset)
                    .align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDelivered) Color.White else TerbYellow,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.TurnRight,
                                contentDescription = "Turn Direction",
                                tint = if (isDelivered) TerbEmerald else Color(0xFF0F172A),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = statusLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White,
                            maxLines = 1
                        )
                        Text(
                            text = subLabel,
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.padding(start = 6.dp)
                    ) {
                        Text(
                            text = "${(38 * vehicleType.speedFactor).toInt().coerceAtLeast(15)} km/h",
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (showControls) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp, top = if (showNavigationHeader) 28.dp else 0.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { zoomDeltaTrigger = (zoomDeltaTrigger.first + 1) to 1.3f },
                        modifier = Modifier.testTag("vector_zoom_in")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    IconButton(
                        onClick = { zoomDeltaTrigger = (zoomDeltaTrigger.first + 1) to 0.77f },
                        modifier = Modifier.testTag("vector_zoom_out")
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(19.dp))
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    IconButton(
                        onClick = { showTraffic = !showTraffic },
                        modifier = Modifier.testTag("vector_traffic_toggle")
                    ) {
                        Icon(
                            Icons.Default.Traffic,
                            contentDescription = "Toggle Traffic Flow",
                            tint = if (showTraffic) TerbEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    IconButton(
                        onClick = {
                            val values = AddisMapStyle.values()
                            mapStyle = values[(mapStyle.ordinal + 1) % values.size]
                        },
                        modifier = Modifier.testTag("vector_style_toggle")
                    ) {
                        Icon(
                            Icons.Default.Layers,
                            contentDescription = "Switch Map Style",
                            tint = if (mapStyle != AddisMapStyle.DAYLIGHT) TerbYellowDark else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    HorizontalDivider(modifier = Modifier.width(24.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    IconButton(
                        onClick = { recenterTrigger++ },
                        modifier = Modifier.testTag("vector_recenter_button")
                    ) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = "Recenter Map",
                            tint = TerbYellowDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}
