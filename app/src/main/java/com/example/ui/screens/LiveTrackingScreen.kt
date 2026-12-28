package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.TerbStrings
import com.example.ui.components.GoogleMapsRealView
import com.example.ui.components.InteractiveMapView
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbEmeraldContainer
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun LiveTrackingScreen(
    viewModel: TerbViewModel
) {
    val context = LocalContext.current
    val language by viewModel.selectedLanguage.collectAsState()
    val activeOrder by viewModel.activeOrder.collectAsState()
    val orderHistory by viewModel.orderHistory.collectAsState()
    val courierDriver by viewModel.activeCourier.collectAsState()
    val mapMode by viewModel.mapProviderMode.collectAsState()

    val currentOrder = activeOrder
    val isOrderActive = currentOrder != null
    val progress = (currentOrder?.currentProgress ?: 0.5f).coerceIn(0f, 1f)
    val isDelivered = currentOrder?.orderStatus == "status_arrived"
    val etaMinutes = if (isDelivered) 0 else ((1f - progress) * 20f).toInt().coerceAtLeast(1)

    val currentStep = when (currentOrder?.orderStatus) {
        "status_placed" -> 0
        "status_preparing" -> 1
        "status_picked" -> 2
        "status_on_the_way" -> 3
        else -> 4
    }

    val originCoord = if (currentOrder != null) {
        GeoCoordinate(currentOrder.originLat, currentOrder.originLng)
    } else {
        GeoCoordinate(9.0105, 38.7618)
    }
    val destCoord = if (currentOrder != null) {
        GeoCoordinate(currentOrder.destinationLat, currentOrder.destinationLng)
    } else {
        GeoCoordinate(8.9952, 38.7884)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Upper 60%: Muted, High-Contrast Map with Zomato-Style Hero ETA Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (isOrderActive) 1.42f else 1.55f)
        ) {
            if (mapMode == 0) {
                GoogleMapsRealView(
                    modifier = Modifier.fillMaxSize(),
                    originCoord = originCoord,
                    destCoord = destCoord,
                    courierProgress = progress,
                    vehicleType = courierDriver.vehicleType,
                    isDelivered = isDelivered,
                    storeName = currentOrder?.storeOrSenderName ?: "Kategna Restaurant",
                    customerAddress = currentOrder?.destinationAddress ?: "Bole Atlas, Addis Ababa",
                    topCardOffset = 68.dp,
                    onSwitchToVector = { viewModel.setMapProviderMode(1) }
                )
            } else {
                InteractiveMapView(
                    modifier = Modifier.fillMaxSize(),
                    originCoord = originCoord,
                    destCoord = destCoord,
                    courierProgress = progress,
                    isDelivered = isDelivered,
                    vehicleType = courierDriver.vehicleType,
                    showControls = true,
                    showNavigationHeader = isOrderActive && !isDelivered,
                    navHeaderTopOffset = 68.dp
                )
            }

            // Floating Hero ETA Badge (Top-Start) + Map/Nav Mode Toggle (Top-End)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentOrder != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, if (isDelivered) TerbEmerald else TerbYellow.copy(alpha = 0.6f)),
                        shadowElevation = 6.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isDelivered) TerbEmerald else TerbYellow)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isDelivered) "ARRIVED" else "ETA $etaMinutes min",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isDelivered) "Order completed" else "LIVE • Addis GPS",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDelivered) TerbEmerald else TerbYellow
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(4.dp))
                }

                // Compact Map Mode Switcher Pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 5.dp
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (mapMode == 0) TerbYellow else Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.setMapProviderMode(0) }
                                .testTag("tracking_mode_google")
                        ) {
                            Text(
                                text = "Map",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (mapMode == 0) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (mapMode == 1) TerbYellow else Color.Transparent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.setMapProviderMode(1) }
                                .testTag("tracking_mode_vector")
                        ) {
                            Text(
                                text = "Nav",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (mapMode == 1) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Lower Rounded Route Sheet
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp)
            ) {
                // Sheet Handle
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 38.dp, height = 4.dp)
                                .background(MaterialTheme.colorScheme.outline, RoundedCornerShape(2.dp))
                        )
                    }
                }

                if (currentOrder != null) {
                    // 1. Order Status Headline & Replay
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = TerbStrings.get(currentOrder.orderStatus, language),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDelivered) TerbEmerald else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${currentOrder.storeOrSenderName} • ${currentOrder.totalAmountEtb.toInt()} ${TerbStrings.get("etb", language)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                IconButton(
                                    onClick = { viewModel.restartActiveOrderSimulation() },
                                    modifier = Modifier.testTag("tracking_replay_button")
                                ) {
                                    Icon(
                                        Icons.Default.Refresh,
                                        contentDescription = "Replay Live Delivery",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // 2. Zomato-Style 5-Step Milestone Stepper
                    item {
                        val labels = listOf("Placed", "Prep", "Picked", "Route", "Done")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            labels.forEachIndexed { index, label ->
                                val isDone = index < currentStep || isDelivered
                                val isActive = index == currentStep && !isDelivered

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(42.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            isDone -> TerbEmerald
                                            isActive -> TerbYellow
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = if (isActive) BorderStroke(2.dp, Color(0xFF0F172A)) else null,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isDone) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            } else {
                                                Text(
                                                    text = "${index + 1}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isActive) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = label,
                                        fontSize = 9.sp,
                                        fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive || isDone) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (index < labels.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = 11.dp)
                                            .height(3.dp)
                                            .background(
                                                if (index < currentStep || isDelivered) TerbEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                                RoundedCornerShape(2.dp)
                                            )
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // 3. Courier Profile Card with Call & Chat Pills
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = TerbYellow,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(text = courierDriver.avatarEmoji, fontSize = 23.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currentOrder.courierName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = "Rating", tint = TerbYellow, modifier = Modifier.size(13.dp))
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = "${courierDriver.rating} • ${currentOrder.courierPlate}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = TerbEmerald,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable {
                                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                                    data = Uri.parse("tel:${currentOrder.courierPhone}")
                                                }
                                                context.startActivity(intent)
                                            }
                                            .testTag("tracking_call_courier_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Call, contentDescription = "Call Courier", tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = TerbYellow,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { viewModel.navigateTo(AppScreen.CHAT) }
                                            .testTag("tracking_chat_courier_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "Message Courier", tint = Color(0xFF0F172A), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // 4. Compact Route Summary Card (Pickup -> Dropoff + Items Peek)
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = TerbEmerald, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = currentOrder.originAddress,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 24.dp),
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = TerbYellow, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = currentOrder.destinationAddress,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = TerbEmeraldContainer.copy(alpha = 0.6f)
                                ) {
                                    Text(
                                        text = "${currentOrder.orderId} • ${currentOrder.itemsSummary}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF065F46),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Text(
                            text = TerbStrings.get("explore_map", language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (language == Language.AMHARIC) "በአዲስ አበባ ጎዳናዎች ላይ ንቁ አድራሾችን ይከታተሉ" else "Place an order or send a package to track live on the map.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.navigateTo(AppScreen.HOME) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = TerbYellow, contentColor = Color(0xFF0F172A)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tracking_order_food_button")
                            ) {
                                Icon(Icons.Default.ElectricBolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = if (language == Language.AMHARIC) "ምግብ እዘዝ" else "Order Food", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            OutlinedButton(
                                onClick = { viewModel.navigateTo(AppScreen.EXPRESS_PKG) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tracking_send_package_button")
                            ) {
                                Icon(Icons.Default.NearMe, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (language == Language.AMHARIC) "እሽግ ላክ" else "Send Parcel",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Recent Order History
                val otherOrders = orderHistory.filter { it.orderId != currentOrder?.orderId }
                if (otherOrders.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (language == Language.AMHARIC) "ያለፉ ትዕዛዞች" else "Recent Orders",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }

                    items(otherOrders, key = { it.orderId }) { pastOrder ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { viewModel.selectOrderForTracking(pastOrder) }
                                .testTag("tracking_history_${pastOrder.orderId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = pastOrder.storeOrSenderName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text(text = pastOrder.destinationAddress, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${pastOrder.totalAmountEtb.toInt()} ETB",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
