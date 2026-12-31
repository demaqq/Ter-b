package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.location.LocationHelper
import com.example.model.ChatChannel
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.AmountRow
import com.example.ui.components.BoldText
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TerbChip
import com.example.ui.components.TerbField
import com.example.ui.components.dial
import com.example.ui.components.displayName
import com.example.ui.components.etb
import com.example.ui.components.openDirections
import com.example.ui.components.summary
import com.example.ui.components.title
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbEmeraldDark
import com.example.ui.viewmodel.TerbViewModel
import com.example.util.Geo
import java.util.Calendar
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.example.ui.components.TrackingMap

private fun startOfToday(): Long = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

@Composable
fun DriverPortalScreen(viewModel: TerbViewModel) {
    val driver by viewModel.driver.collectAsStateWithLifecycle()
    val mine by viewModel.courierOrders.collectAsStateWithLifecycle()
    val jobs by viewModel.openJobs.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.syncLocationSharing() }
    var editing by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        ScreenHeader(tr("courier_portal"), viewModel::navigateBack)
        val d = driver
        if (d == null || editing) { DriverForm(d, viewModel) { editing = false }; return@Column }
        val active = mine.filter { !it.status.isFinished }
        val today = mine.filter { it.status == OrderStatus.ARRIVED && (it.deliveredAt ?: 0) >= startOfToday() }

        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                TerbCard(border = if (d.online) TerbEmerald else MaterialTheme.colorScheme.outline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            BoldText("${d.vehicle.emoji} ${d.name}")
                            MutedText("${d.plate} • ${d.zone}")
                            if (d.approved) Text(tr(if (d.online) "you_online" else "you_offline"), style = MaterialTheme.typography.labelLarge, color = if (d.online) TerbEmerald else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (d.approved) Switch(
                            checked = d.online, enabled = !busy, modifier = Modifier.testTag("driver_online"),
                            onCheckedChange = { on ->
                                if (on && !LocationHelper.hasPermission(context)) permission.launch(LocationHelper.PERMISSIONS)
                                viewModel.setDriverOnline(on)
                            }
                        )
                    }
                    if (active.isEmpty()) TextButton(onClick = { editing = true }) { Text(tr("change"), color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Bold) }
                }
            }
            if (!d.approved) { item { EmptyState("⏳", tr("driver_pending"), tr("driver_pending_text")) }; return@LazyColumn }
            item {
                TerbCard {
                    BoldText(tr("today"))
                    AmountRow(tr("deliveries"), "${today.size}")
                    AmountRow(tr("you_earned"), etb(today.sumOf { it.courierEarning }), strong = true)
                    AmountRow(tr("owed_to_shops"), etb(today.sumOf { it.subtotal }))
                    MutedText(tr("owed_note"), Modifier.padding(top = 4.dp))
                }
            }
            if (active.isNotEmpty()) { item { SectionTitle(tr("your_deliveries")) }; items(active, key = { it.id }) { ActiveJob(it, viewModel) } }
            if (d.online) {
                item { SectionTitle(tr("open_jobs")) }
                if (jobs.isEmpty()) item { MutedText(tr("no_jobs")) }
                items(jobs, key = { "job_" + it.id }) { JobCard(it, busy) { viewModel.claimOrder(it.id) } }
            }
        }
    }
}

@Composable
private fun Route(o: Order) {
    MutedText(tr("pkg_pickup")); BoldText(if (o.isParcel) o.originAddress else "${o.storeName}, ${o.originAddress}")
    Spacer(Modifier.height(6.dp))
    MutedText(tr("pkg_dropoff")); BoldText(o.destinationAddress)
}

@Composable
private fun JobCard(o: Order, busy: Boolean, onAccept: () -> Unit) {
    TerbCard(Modifier.testTag("job_${o.orderNo}")) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BoldText("${o.vehicle.emoji} ${o.title()}", Modifier.weight(1f)); Text("+${etb(o.courierEarning)}", fontWeight = FontWeight.Black, color = TerbEmerald)
        }
        MutedText(tr("km", "%.1f".format(java.util.Locale.US, Geo.distanceKm(o.origin, o.destination))))
        Spacer(Modifier.height(6.dp))
        Route(o)
        Spacer(Modifier.height(10.dp))
        TerbButton(tr("accept_order"), onAccept, Modifier.fillMaxWidth().testTag("job_accept_${o.orderNo}"), enabled = !busy)
    }
}

@Composable
private fun ActiveJob(o: Order, viewModel: TerbViewModel) {
    val context = LocalContext.current
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val contact by remember(o.id) { viewModel.contact(o.id) }.collectAsStateWithLifecycle(null)
    var askPin by remember { mutableStateOf(false) }
    val beforePickup = o.status == OrderStatus.PLACED || o.status == OrderStatus.PREPARING

    TerbCard(Modifier.testTag("active_${o.orderNo}"), border = TerbEmerald) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { BoldText(o.orderNo); Text(tr("status_" + o.status.key), style = MaterialTheme.typography.labelLarge, color = TerbEmerald) }
        MutedText(o.summary())
        if (!o.isParcel && beforePickup) MutedText(tr(if (o.ready) "food_ready" else "food_cooking"))
        Spacer(Modifier.height(6.dp))
        TrackingMap(o.origin, o.destination, null, false, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(14.dp)).testTag("job_map_${o.orderNo}"))
        Spacer(Modifier.height(8.dp))
        Route(o)
        contact?.instructions?.takeIf { it.isNotBlank() }?.let { MutedText("📝 $it", Modifier.padding(top = 6.dp)) }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
        AmountRow(tr("collect"), etb(o.total), strong = true)
        MutedText(tr("pay_" + o.payment.key))
        if (!o.isParcel) AmountRow(tr("pay_shop"), etb(o.subtotal))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TerbButton(
                tr("directions"), { context.openDirections(if (beforePickup) o.origin else o.destination) }, Modifier.weight(1f), icon = Icons.Default.Directions,
                container = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface
            )
            val phone = contact?.receiverPhone?.takeIf { it.isNotBlank() && !beforePickup } ?: contact?.customerPhone
            TerbButton(tr("call_courier"), { phone?.let { context.dial(it) } }, Modifier.weight(1f), enabled = phone != null, icon = Icons.Default.Call, container = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface)
        }
        TextButton(onClick = { viewModel.openChat(o.id, ChatChannel.COURIER) }) { Text("💬 " + tr("chat_customer"), color = MaterialTheme.colorScheme.onSurface) }
        o.courierNext?.let { next ->
            TerbButton(
                tr("do_" + next.key), { if (next == OrderStatus.ARRIVED) askPin = true else viewModel.advanceOrder(o) },
                Modifier.fillMaxWidth().testTag("active_next_${o.orderNo}"), enabled = !busy, container = TerbEmeraldDark, contentColor = Color.White
            )
        }
        if (o.courierCanRelease) TextButton(onClick = { viewModel.releaseOrder(o.id) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(tr("release_job"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (askPin) {
        var pin by remember { mutableStateOf("") }
        // Deliver stays greyed out until all 4 digits are in, so a short code never looks like a dead button.
        ConfirmDialog(
            tr("delivery_code"), tr("ask_code"), tr("do_arrived"), onConfirm = { if (pin.length == 4) { askPin = false; viewModel.deliverOrder(o.id, pin) } },
            onDismiss = { askPin = false }, confirmEnabled = pin.length == 4
        ) {
            TerbField(pin, { v -> pin = v.filter { it in '0'..'9' }.take(4) }, tr("delivery_code"), Modifier.padding(top = 12.dp).testTag("pin_input"), keyboard = KeyboardType.NumberPassword)
        }
    }
}

@Composable
private fun DriverForm(current: DriverProfile?, viewModel: TerbViewModel, onDone: () -> Unit) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    var name by rememberSaveable { mutableStateOf(current?.name ?: profile?.name.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(current?.phone ?: profile?.phone.orEmpty()) }
    var plate by rememberSaveable { mutableStateOf(current?.plate.orEmpty()) }
    var zone by rememberSaveable { mutableStateOf(current?.zone.orEmpty()) }
    var vehicle by rememberSaveable { mutableStateOf(current?.vehicle ?: DeliveryVehicleType.MOTORBIKE) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { BoldText(tr("driver_signup")); MutedText(tr(if (current?.approved == true) "driver_recheck" else "driver_signup_text")) }
        item { TerbField(name, { name = it }, tr("full_name"), Modifier.testTag("driver_name")) }
        item { TerbField(phone, { phone = it }, tr("phone"), Modifier.testTag("driver_phone"), keyboard = KeyboardType.Phone) }
        item { TerbField(plate, { plate = it }, tr("plate"), Modifier.testTag("driver_plate")) }
        item { TerbField(zone, { zone = it }, tr("zone"), Modifier.testTag("driver_zone")) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DeliveryVehicleType.entries) { v -> TerbChip("${v.emoji} ${v.displayName(language)}", v == vehicle, { vehicle = v }) }
            }
        }
        item { TerbButton(tr("send_application"), { viewModel.saveDriver(name, phone, plate, vehicle, zone, onDone) }, Modifier.fillMaxWidth().testTag("driver_submit"), enabled = !busy) }
    }
}
