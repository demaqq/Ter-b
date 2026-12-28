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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.SavedAddressEntity
import com.example.model.PackageType
import com.example.ui.components.AddressSheet
import com.example.ui.components.AmountRow
import com.example.ui.components.BoldText
import com.example.ui.components.MutedText
import com.example.ui.components.ScreenHeader
import com.example.ui.components.SectionTitle
import com.example.ui.components.TerbButton
import com.example.ui.components.TerbCard
import com.example.ui.components.TerbChip
import com.example.ui.components.TerbField
import com.example.ui.components.etb
import com.example.ui.components.tr
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbYellowDark
import com.example.ui.viewmodel.TerbViewModel

@Composable
fun ExpressPackageScreen(viewModel: TerbViewModel) {
    val addresses by viewModel.addresses.collectAsStateWithLifecycle()
    val vehicle by viewModel.vehicle.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val user by viewModel.user.collectAsStateWithLifecycle()
    var fromId by rememberSaveable { mutableStateOf("") }
    var toId by rememberSaveable { mutableStateOf("") }
    var receiver by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(PackageType.DOCUMENT) }
    var picking by rememberSaveable { mutableStateOf("") }
    val from = addresses.firstOrNull { it.id == fromId }
    val to = addresses.firstOrNull { it.id == toId }
    val total = config.parcelFee(vehicle, type)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        ScreenHeader(tr("parcel_banner"), onBack = null)
        LazyColumn(contentPadding = PaddingValues(16.dp)) {
            item {
                AddressPick(tr("pkg_pickup"), from, TerbEmerald, "parcel_from") { picking = "from" }
                Spacer(Modifier.height(8.dp))
                AddressPick(tr("pkg_dropoff"), to, TerbYellowDark, "parcel_to") { picking = "to" }
                Spacer(Modifier.height(10.dp))
                TerbField(receiver, { receiver = it }, tr("receiver_phone"), Modifier.testTag("parcel_receiver"), keyboard = KeyboardType.Phone, placeholder = "09…")
                Spacer(Modifier.height(8.dp))
                TerbField(note, { note = it }, tr("instructions"), singleLine = false, placeholder = tr("parcel_note_hint"))
                SectionTitle(tr("pkg_type"))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PackageType.entries) { t -> TerbChip("${t.emoji} ${tr(t.key)}", t == type, { type = t }, Modifier.testTag("parcel_${t.key}")) }
                }
                VehicleAndPayment(viewModel)
                SectionTitle(tr("order_summary"))
                TerbCard {
                    AmountRow(tr(type.key), etb(config.parcelPrices[type.key] ?: 0))
                    AmountRow(tr("delivery_fee"), etb(config.fee(vehicle)))
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outline)
                    AmountRow(tr("total"), etb(total), strong = true)
                    MutedText(tr("parcel_pay_note"), Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(14.dp))
                TerbButton(
                    if (user == null) tr("sign_in_to_order") else tr("book_courier"), { viewModel.placeParcel(type, from, to, receiver, note) },
                    Modifier.fillMaxWidth().testTag("parcel_book"), enabled = !busy && config.acceptingOrders
                )
            }
        }
    }
    if (picking.isNotEmpty()) AddressSheet(viewModel, onPick = { if (picking == "from") fromId = it.id else toId = it.id; picking = "" }, onDismiss = { picking = "" })
}

@Composable
private fun AddressPick(label: String, value: SavedAddressEntity?, tint: Color, tag: String, onClick: () -> Unit) {
    TerbCard(Modifier.testTag(tag), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = tint)
            Spacer(Modifier.width(10.dp))
            Column { MutedText(label); BoldText(value?.title ?: tr("choose_address")); value?.let { MutedText(it.fullAddress) } }
        }
    }
}
