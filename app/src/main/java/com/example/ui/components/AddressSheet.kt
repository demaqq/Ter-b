package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SavedAddressEntity
import com.example.location.LocationHelper
import com.example.model.AddisLandmarks
import com.example.model.GeoCoordinate
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.TerbViewModel
import com.example.util.Geo
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Pick a saved address or add one. An address always has a real point: a pin, GPS or an area the customer chose. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressSheet(viewModel: TerbViewModel, onPick: (SavedAddressEntity) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) { AddressSheetContent(viewModel, onPick) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddressSheetContent(viewModel: TerbViewModel, onPick: (SavedAddressEntity) -> Unit) {
    val addresses by viewModel.addresses.collectAsState()
    val language = LocalLanguage.current
    var title by rememberSaveable { mutableStateOf("") }
    var details by rememberSaveable { mutableStateOf("") }
    var landmarkId by rememberSaveable { mutableStateOf("") }
    val landmark = AddisLandmarks.all.firstOrNull { it.id == landmarkId }
    var gps by rememberSaveable(stateSaver = GeoSaver) { mutableStateOf<GeoCoordinate?>(null) }
    var pin by rememberSaveable(stateSaver = GeoSaver) { mutableStateOf<GeoCoordinate?>(null) }
    var placingPin by rememberSaveable { mutableStateOf(false) }
    val dark by viewModel.isDarkTheme.collectAsState()
    var gpsState by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var search by remember { mutableStateOf<Job?>(null) }

    /** A slow GPS answer must not replace something the customer chose after asking for it. */
    fun stopLocating() { search?.cancel(); search = null; gpsState = if (gps != null) "gps_found" else "" }
    fun locate() {
        search?.cancel()
        gpsState = "gps_searching"
        search = scope.launch {
            val found = viewModel.currentLocation()
            ensureActive()
            gps = found
            gpsState = if (found != null) "gps_found" else "gps_failed"
            if (found != null) { landmarkId = ""; pin = null }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) locate() else gpsState = "gps_denied"
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 20.dp)
    ) {
        Text(tr("saved_addresses"), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        addresses.forEach { a ->
            TerbCard(Modifier.padding(vertical = 4.dp).testTag("address_${a.title}"), onClick = { onPick(a) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { BoldText(a.title); MutedText(a.fullAddress) }
                    IconButton(onClick = { viewModel.deleteAddress(a.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = tr("remove"), tint = TerbRed)
                    }
                }
            }
        }
        if (addresses.isNotEmpty()) HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outline)

        BoldText(tr("add_address"))
        Spacer(Modifier.height(8.dp))
        TerbButton(
            // The progress shows in the button itself, so the area buttons below do not jump under the finger.
            tr(if (gpsState == "gps_searching" || gpsState == "gps_found") gpsState else "use_my_location"), icon = Icons.Default.MyLocation, modifier = Modifier.fillMaxWidth(),
            container = if (gps != null) TerbYellow else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (gps != null) com.example.ui.theme.TerbInk else MaterialTheme.colorScheme.onSurface,
            onClick = { if (LocationHelper.hasPermission(context)) locate() else permission.launch(LocationHelper.PERMISSIONS) }
        )
        if (gpsState == "gps_failed" || gpsState == "gps_denied") MutedText(tr(gpsState), Modifier.padding(top = 4.dp))
        MutedText(tr("or_pick_area"), Modifier.padding(top = 12.dp, bottom = 6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AddisLandmarks.all.forEach { l ->
                TerbChip("${l.emoji} ${l.displayName(language)}", landmark == l, { gps = null; stopLocating(); landmarkId = l.id; pin = null }, Modifier.testTag("area_${l.id}"))
            }
        }
        val start = pin ?: gps ?: landmark?.coordinate
        Spacer(Modifier.height(10.dp))
        TerbButton(
            tr("pin_title"), icon = Icons.Default.LocationOn, modifier = Modifier.fillMaxWidth().testTag("place_pin"),
            container = if (pin != null) TerbYellow else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (pin != null) com.example.ui.theme.TerbInk else MaterialTheme.colorScheme.onSurface,
            onClick = { placingPin = true }
        )
        val outside = start != null && !Geo.inServiceArea(start)
        MutedText(tr(if (outside) "err_outside_area" else if (pin != null) "pin_placed" else "pin_why"), Modifier.padding(top = 4.dp).testTag("pin_note"))
        if (placingPin) PinPicker(
            start ?: AddisLandmarks.all.first().coordinate, chosen = start != null, dark = dark,
            onPick = {
                stopLocating(); pin = it; placingPin = false
                // The courier reads the area name too, so it may not contradict the pin.
                if (landmark != null && Geo.distanceKm(landmark.coordinate, it) > 1.5) landmarkId = ""
            },
            onDismiss = { placingPin = false }
        )
        Spacer(Modifier.height(10.dp))
        TerbField(title, { title = it }, tr("address_label"), Modifier.testTag("address_title"))
        Spacer(Modifier.height(8.dp))
        TerbField(details, { details = it }, tr("address_details"), Modifier.testTag("address_details"), singleLine = false)
        Spacer(Modifier.height(12.dp))
        TerbButton(
            tr("save"), enabled = start != null && !outside && title.isNotBlank() && details.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("address_save"),
            onClick = {
                viewModel.addAddress(title, details, landmark?.displayName(language).orEmpty(), start!!)
                title = ""; details = ""; landmarkId = ""; gps = null; pin = null; stopLocating()
            }
        )
        Spacer(Modifier.height(20.dp))
    }
}
