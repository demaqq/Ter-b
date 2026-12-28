package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DeliveryVehicleType
import com.example.model.PaymentMethod
import com.example.ui.components.AmountRow
import com.example.ui.components.BoldText
import com.example.ui.components.EmptyState
import com.example.ui.components.ItemImage
import com.example.ui.components.LocalLanguage
import com.example.ui.components.MutedText
import com.example.ui.components.QuantityStepper
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TerbChip
import com.example.ui.components.TerbField
import com.example.ui.components.displayName
import com.example.ui.components.etb
import com.example.ui.components.tr
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellowDark
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun CartAndCheckoutScreen(viewModel: TerbViewModel, onAddress: () -> Unit) {
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val store by viewModel.cartStore.collectAsStateWithLifecycle()
    val address by viewModel.address.collectAsStateWithLifecycle()
    val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val tip by viewModel.tip.collectAsStateWithLifecycle()
    val instructions by viewModel.instructions.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val fee = config.fee(vehicle)
    val total = cart.subtotal + fee + tip

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        ScreenHeader(tr("cart_title"), viewModel::navigateBack)
        if (cart.isEmpty) {
            EmptyState("🛒", tr("cart_empty"), tr("cart_empty_text")) { TerbButton(tr("order_now"), { viewModel.navigateTo(AppScreen.HOME) }) }
            return@Column
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
            item {
                TerbCard(Modifier.testTag("cart_address"), onClick = onAddress, border = if (address == null) TerbRed else MaterialTheme.colorScheme.outline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            MutedText(tr("delivery_to"))
                            BoldText(address?.title ?: tr("choose_address"))
                            address?.let { MutedText(it.fullAddress) }
                        }
                        Text(tr("change"), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.height(10.dp))
                TerbField(instructions, viewModel::setInstructions, tr("instructions"), Modifier.testTag("cart_instructions"), placeholder = tr("instructions_hint"), singleLine = false)
                SectionTitle(store?.displayName(language).orEmpty())
            }
            items(cart.lines, key = { it.item.id }) { line ->
                var noteOpen by rememberSaveable(line.item.id) { mutableStateOf(line.note.isNotEmpty()) }
                TerbCard(Modifier.padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ItemImage(line.item.emoji, line.item.imageUrl, 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            BoldText(line.item.displayName(language), maxLines = 2)
                            MutedText(etb(line.item.price * line.quantity))
                        }
                        QuantityStepper(line.quantity, { viewModel.changeQuantity(cart.storeId, line.item.id, it) }, line.item.id)
                    }
                    if (noteOpen) TerbField(line.note, { viewModel.setNote(line.item.id, it) }, tr("item_note"), Modifier.padding(top = 6.dp))
                    else TextButton(onClick = { noteOpen = true }) { Text("+ " + tr("item_note"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            item { VehicleAndPayment(viewModel) }
            item {
                SectionTitle(tr("courier_tip"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 20, 50, 100).forEach { TerbChip(if (it == 0) tr("no_tip") else "+$it", tip == it, { viewModel.setTip(it) }, Modifier.weight(1f).testTag("tip_$it")) }
                }
                SectionTitle(tr("order_summary"))
                TerbCard {
                    AmountRow(tr("subtotal"), etb(cart.subtotal))
                    AmountRow(tr("delivery_fee"), etb(fee))
                    if (tip > 0) AmountRow(tr("courier_tip"), etb(tip))
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
                    AmountRow(tr("total"), etb(total), strong = true)
                    MutedText(tr("pay_at_door_note"), Modifier.padding(top = 6.dp))
                }
            }
        }
        Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                if (store?.isOpen == false) Text(tr("err_store_closed"), color = TerbRed, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                TerbButton(
                    if (user == null) tr("sign_in_to_order") else tr("place_order_n", etb(total)), viewModel::placeOrder,
                    Modifier.fillMaxWidth().testTag("cart_place_order"), enabled = !busy && store?.isOpen == true && config.acceptingOrders
                )
            }
        }
    }
}

/** Shared by shop orders and parcels. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VehicleAndPayment(viewModel: TerbViewModel) {
    val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
    val payment by viewModel.payment.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    SectionTitle(tr("select_vehicle"))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DeliveryVehicleType.entries.forEach { v ->
            TerbChip("${v.emoji} ${v.displayName(language)} • ${etb(config.fee(v))}", v == vehicle, { viewModel.setVehicle(v) }, Modifier.testTag("vehicle_${v.key}"))
        }
    }
    MutedText(tr("vehicle_capacity", vehicle.capacityKg), Modifier.padding(top = 6.dp))
    SectionTitle(tr("payment_method"))
    PaymentMethod.entries.forEach { p ->
        TerbCard(
            Modifier.padding(bottom = 6.dp).testTag("pay_${p.key}"), onClick = { viewModel.setPayment(p) },
            border = if (p == payment) TerbYellowDark else MaterialTheme.colorScheme.outline
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.emoji)
                Spacer(Modifier.width(10.dp))
                BoldText(tr("pay_" + p.key), Modifier.weight(1f))
                RadioButton(selected = p == payment, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = TerbYellowDark))
            }
        }
    }
}
