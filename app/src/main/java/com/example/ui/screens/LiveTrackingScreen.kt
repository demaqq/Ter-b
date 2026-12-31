package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ChatChannel
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.AmountRow
import com.example.ui.components.BoldText
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TrackingMap
import com.example.ui.components.dial
import com.example.ui.components.displayName
import com.example.ui.components.etb
import com.example.ui.components.title
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbInk
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.TerbViewModel
import com.example.util.Geo
import kotlinx.coroutines.delay

private const val SLOW_SHOP_MS = 10 * 60_000L

@Composable
fun LiveTrackingScreen(viewModel: TerbViewModel) {
    val tracked by viewModel.trackedOrder.collectAsStateWithLifecycle()
    val pin by viewModel.trackedPin.collectAsStateWithLifecycle()
    val dark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val language = LocalLanguage.current
    var cancelling by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = System.currentTimeMillis() } }

    val order = tracked
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(order?.orderNo ?: tr("track_order"), viewModel::navigateBack)
        if (order == null) { EmptyState("🧾", tr("no_orders"), tr("cart_empty_text")); return@Column }

        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            if (!order.status.isFinished) item {
                Box(Modifier.fillMaxWidth().height(260.dp)) {
                    TrackingMap(order.origin, order.destination, order.courierLocation, dark, Modifier.fillMaxSize())
                }
            }
            item {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text(
                            tr("status_" + order.status.key), style = MaterialTheme.typography.headlineSmall,
                            color = if (order.status == OrderStatus.CANCELLED) TerbRed else MaterialTheme.colorScheme.onBackground, modifier = Modifier.testTag("tracking_status")
                        )
                        MutedText(statusDetail(order, now))
                    }
                    if (order.status != OrderStatus.CANCELLED) Steps(order)

                    if (order.hasCourier && !order.status.isFinished && pin != null) TerbCard(border = TerbYellow, color = MaterialTheme.colorScheme.primaryContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { BoldText(tr("delivery_code")); MutedText(tr(if (order.isParcel) "delivery_code_parcel" else "delivery_code_text")) }
                            Text(pin.orEmpty(), fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.testTag("tracking_pin"))
                        }
                    }
                    if (order.hasCourier) ContactCard(
                        "🛵", order.courierName, order.courierPlate,
                        onCall = { context.dial(order.courierPhone) }, onChat = { viewModel.openChat(order.id, ChatChannel.COURIER) }, active = !order.status.isFinished
                    )
                    if (!order.isParcel) ContactCard(
                        "🍳", order.storeName, order.originAddress, onCall = null,
                        onChat = { viewModel.openChat(order.id, ChatChannel.STORE) }, active = !order.status.isFinished
                    )
                    if (order.status == OrderStatus.ARRIVED) TerbCard {
                        BoldText(tr(if (order.rating == null) "rate_title" else "rate_done"))
                        Row {
                            (1..5).forEach { n ->
                                IconButton(onClick = { viewModel.rateOrder(order.id, n) }, enabled = order.rating == null && !busy, modifier = Modifier.testTag("rate_$n")) {
                                    Icon(
                                        if (n <= (order.rating ?: 0)) Icons.Default.Star else Icons.Default.StarBorder, contentDescription = "$n",
                                        tint = if (n <= (order.rating ?: 0)) TerbYellow else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                    TerbCard {
                        BoldText(order.title())
                        MutedText("${order.originAddress} → ${order.destinationAddress}")
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
                        order.lines.forEach { AmountRow("${it.quantity}× ${it.displayName(language)}" + if (it.note.isNotBlank()) " (${it.note})" else "", etb(it.price * it.quantity)) }
                        AmountRow(tr("delivery_fee"), etb(order.deliveryFee))
                        if (order.tip > 0) AmountRow(tr("courier_tip"), etb(order.tip))
                        AmountRow(tr("total"), etb(order.total), strong = true)
                        MutedText(tr("pay_" + order.payment.key))
                    }
                    if (order.status.isFinished && !order.isParcel) TerbButton(tr("reorder"), { viewModel.reorder(order) }, Modifier.fillMaxWidth())
                    if (order.customerCanCancel) TextButton(onClick = { cancelling = true }, enabled = !busy, modifier = Modifier.fillMaxWidth().testTag("tracking_cancel")) {
                        Text(tr("cancel_order"), color = TerbRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    if (cancelling && order != null) ConfirmDialog(
        tr("cancel_order"), tr("cancel_text"), tr("cancel_order"),
        onConfirm = { cancelling = false; viewModel.cancelOrder(order.id, "reason_customer") }, onDismiss = { cancelling = false }
    )
}

@Composable
private fun statusDetail(o: Order, now: Long): String = when {
    // A text key from this app, shown in the reader's language; older orders saved plain text, shown as it is.
    o.status == OrderStatus.CANCELLED -> tr(o.cancelReason)
    o.status == OrderStatus.ARRIVED -> shortDate(o.deliveredAt ?: o.createdAt)
    o.status == OrderStatus.PLACED && o.isParcel -> tr(if (o.hasCourier) "courier_coming" else "finding_courier")
    o.status == OrderStatus.PLACED -> tr(if (now - o.createdAt > SLOW_SHOP_MS) "shop_slow" else "waiting_shop")
    o.status == OrderStatus.PREPARING -> tr(if (o.hasCourier) "courier_coming" else "finding_courier")
    o.courierLocation != null -> {
        val age = ((now - (o.courierLocationAt ?: now)) / 60_000).toInt().coerceAtLeast(0)
        tr("arrives_about", Geo.rideMinutes(o.courierLocation, o.destination, o.vehicle)) + if (age > 2) " • " + tr("location_age", age) else ""
    }
    else -> tr("no_live_location")
}

@Composable
private fun Steps(o: Order) {
    Row(verticalAlignment = Alignment.Top) {
        o.trackingSteps.forEachIndexed { n, s ->
            val i = s.step
            val done = i < o.status.step || o.status == OrderStatus.ARRIVED
            val current = i == o.status.step && !done
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape, modifier = Modifier.size(28.dp),
                    color = if (done) TerbEmerald else if (current) TerbYellow else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (done) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        else Text("${n + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (current) TerbInk else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("step_$i"), fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center, fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                    color = if (done || current) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun ContactCard(emoji: String, name: String, detail: String, onCall: (() -> Unit)?, onChat: (() -> Unit)?, active: Boolean) {
    TerbCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 24.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { BoldText(name, maxLines = 1); MutedText(detail, maxLines = 1) }
            if (active && onChat != null) IconButton(onClick = onChat, colors = IconButtonDefaults.iconButtonColors(containerColor = TerbYellow, contentColor = TerbInk)) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = tr("chat_courier"), modifier = Modifier.size(20.dp))
            }
            if (active && onCall != null) IconButton(onClick = onCall, colors = IconButtonDefaults.iconButtonColors(containerColor = TerbEmerald, contentColor = Color.White)) {
                Icon(Icons.Default.Call, contentDescription = tr("call_courier"), modifier = Modifier.size(20.dp))
            }
        }
    }
}
