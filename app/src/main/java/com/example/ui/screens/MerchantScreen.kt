package com.example.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ChatChannel
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.Store
import com.example.ui.components.AmountRow
import com.example.ui.components.BoldText
import com.example.ui.components.ConfirmDialog
import com.example.ui.components.EmptyState
import com.example.ui.components.ItemImage
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TerbChip
import com.example.ui.components.TerbField
import com.example.ui.components.dial
import com.example.ui.components.displayName
import com.example.ui.components.etb
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.TerbViewModel
import java.util.UUID

/** For shop owners: incoming orders and the menu. The screen stays on so new orders are noticed. */
@Composable
fun MerchantScreen(viewModel: TerbViewModel) {
    val stores by viewModel.ownedStores.collectAsStateWithLifecycle()
    val orders by viewModel.storeOrders.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    var storeId by rememberSaveable { mutableStateOf("") }
    var menuTab by rememberSaveable { mutableStateOf(false) }
    val store = stores.firstOrNull { it.id == storeId } ?: stores.firstOrNull()

    val view = LocalView.current
    DisposableEffect(view) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        ScreenHeader(tr("my_shop"), viewModel::navigateBack)
        if (store == null) { EmptyState("🏪", tr("no_shops"), tr("my_shop_text")); return@Column }
        val mine = orders.filter { it.storeId == store.id }
        val open = mine.filter { it.status == OrderStatus.PLACED || it.status == OrderStatus.PREPARING }.sortedBy { it.createdAt }

        if (stores.size > 1) LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(stores, key = { it.id }) { s ->
                val waiting = orders.count { it.storeId == s.id && it.status == OrderStatus.PLACED }
                TerbChip("${s.emoji} ${s.displayName(language)}" + if (waiting > 0) " ($waiting)" else "", s.id == store.id, { storeId = s.id }, Modifier.testTag("shop_${s.id}"))
            }
        }
        TerbCard(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), border = if (store.isOpen) TerbEmerald else TerbRed) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { BoldText(store.displayName(language)); MutedText(tr(if (store.isOpen) "shop_open_text" else "shop_closed_text")) }
                Switch(checked = store.isOpen, onCheckedChange = { viewModel.setStoreOpen(store.id, it) }, enabled = !busy, modifier = Modifier.testTag("shop_open"))
            }
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TerbChip("${tr("orders_tab")} (${open.size})", !menuTab, { menuTab = false }, Modifier.weight(1f))
            TerbChip(tr("menu"), menuTab, { menuTab = true }, Modifier.weight(1f).testTag("shop_menu_tab"))
        }
        if (menuTab) MenuEditor(store, viewModel, busy)
        else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (open.isEmpty()) item { EmptyState("🧾", tr("no_new_orders"), tr("no_new_orders_text")) }
            items(open, key = { it.id }) { IncomingOrder(it, viewModel, busy) }
            val done = mine.filter { it !in open }
            if (done.isNotEmpty()) item { BoldText(tr("past_orders"), Modifier.padding(top = 8.dp)) }
            items(done, key = { it.id }) { o ->
                TerbCard { AmountRow("${o.orderNo} • ${shortDate(o.createdAt)}", etb(o.subtotal)); MutedText(tr("status_" + o.status.key)) }
            }
        }
    }
}

@Composable
private fun IncomingOrder(o: Order, viewModel: TerbViewModel, busy: Boolean) {
    val language = LocalLanguage.current
    val context = LocalContext.current
    val contact by remember(o.id) { viewModel.contact(o.id) }.collectAsStateWithLifecycle(null)
    var rejecting by remember { mutableStateOf(false) }
    val isNew = o.status == OrderStatus.PLACED
    TerbCard(Modifier.testTag("incoming_${o.orderNo}"), border = if (isNew) TerbYellow else MaterialTheme.colorScheme.outline) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { BoldText("${o.orderNo} • ${o.customerName}", Modifier.weight(1f)); MutedText(shortDate(o.createdAt)) }
        Spacer(Modifier.height(6.dp))
        o.lines.forEach { l ->
            BoldText("${l.quantity}× ${if (language.code in setOf("am", "ti") && l.amharicName.isNotBlank()) l.amharicName else l.name}")
            if (l.note.isNotBlank()) MutedText("📝 ${l.note}")
        }
        AmountRow(tr("subtotal"), etb(o.subtotal), strong = true)
        MutedText(if (o.hasCourier) "🛵 ${o.courierName} • ${o.courierPlate}" else if (isNew) "" else tr("finding_courier"))
        Row {
            contact?.customerPhone?.let { p -> TextButton(onClick = { context.dial(p) }) { Text("📞 " + tr("call_courier"), color = MaterialTheme.colorScheme.onSurface) } }
            TextButton(onClick = { viewModel.openChat(o.id, ChatChannel.STORE) }) { Text("💬 " + tr("chat_courier"), color = MaterialTheme.colorScheme.onSurface) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (o.storeCanCancel) TerbButton(tr("reject"), { rejecting = true }, Modifier.weight(1f), enabled = !busy, container = MaterialTheme.colorScheme.surfaceVariant, contentColor = TerbRed)
            if (isNew) TerbButton(tr("accept_order"), { viewModel.acceptOrder(o.id) }, Modifier.weight(1.5f).testTag("incoming_accept_${o.orderNo}"), enabled = !busy)
            else if (!o.ready) TerbButton(tr("mark_ready"), { viewModel.markReady(o.id) }, Modifier.weight(1.5f), enabled = !busy)
        }
        if (o.ready) Text("✓ " + tr("food_ready"), color = TerbEmerald, fontWeight = FontWeight.Bold)
    }
    if (rejecting) {
        val reasons = listOf("reason_stock", "reason_busy", "reason_closing")
        var reason by remember { mutableStateOf(reasons.first()) }
        // The key is saved, so the customer reads the reason in their own language.
        ConfirmDialog(tr("reject"), tr("reject_text"), tr("reject"), onConfirm = { rejecting = false; viewModel.cancelOrder(o.id, reason) }, onDismiss = { rejecting = false }) {
            reasons.forEach { r -> TerbChip(tr(r), r == reason, { reason = r }, Modifier.fillMaxWidth().padding(top = 8.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuEditor(store: Store, viewModel: TerbViewModel, busy: Boolean) {
    val language = LocalLanguage.current
    var editing by remember { mutableStateOf<MenuItem?>(null) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { TerbButton(tr("add_item"), { editing = MenuItem(UUID.randomUUID().toString().take(12), "", price = 0) }, Modifier.fillMaxWidth(), icon = Icons.Default.Add) }
        items(store.menuItems, key = { it.id }) { item ->
            TerbCard(onClick = { editing = item }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ItemImage(item.emoji, item.imageUrl, 44.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { BoldText(item.displayName(language), maxLines = 1); MutedText(etb(item.price) + if (item.available) "" else " • " + tr("sold_out")) }
                    Switch(checked = item.available, onCheckedChange = { viewModel.saveMenuItem(store.id, item.copy(available = it)) }, enabled = !busy, modifier = Modifier.testTag("avail_${item.id}"))
                }
            }
        }
    }
    editing?.let { start ->
        var item by remember(start.id) { mutableStateOf(start) }
        var price by remember(start.id) { mutableStateOf(if (start.price > 0) "${start.price}" else "") }
        ModalBottomSheet(onDismissRequest = { editing = null }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TerbField(item.name, { item = item.copy(name = it.take(60)) }, tr("item_name_en"))
                TerbField(item.amharicName, { item = item.copy(amharicName = it.take(60)) }, tr("item_name_am"))
                TerbField(item.description, { item = item.copy(description = it.take(300)) }, tr("item_description"), singleLine = false)
                TerbField(price, { v -> price = v.filter { it in '0'..'9' }.take(6) }, tr("item_price"), keyboard = KeyboardType.Number)
                TerbField(item.emoji, { item = item.copy(emoji = it.take(8)) }, tr("item_emoji"))
                TerbField(item.imageUrl, { item = item.copy(imageUrl = it.trim().take(500)) }, tr("item_photo"), keyboard = KeyboardType.Uri, placeholder = "https://…")
                val value = price.toIntOrNull() ?: 0
                TerbButton(tr("save"), { viewModel.saveMenuItem(store.id, item.copy(name = item.name.trim(), price = value)); editing = null }, Modifier.fillMaxWidth().padding(bottom = 20.dp), enabled = !busy && item.name.isNotBlank() && value > 0)
            }
        }
    }
}
