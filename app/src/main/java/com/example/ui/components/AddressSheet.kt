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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import com.example.data.local.entity.SavedAddressEntity
import com.example.location.LocationHelper
import com.example.model.AddisLandmarks
import com.example.model.GeoCoordinate
import com.example.model.MapLandmark
import com.example.ui.theme.TerbRed
import com.example.ui.theme.TerbYellow
import com.example.ui.viewmodel.TerbViewModel
import kotlinx.coroutines.launch

/** Pick a saved address or add one. An address always has a real point: GPS or an area, then the pin moved to the exact door. */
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
    var title by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf<MapLandmark?>(null) }
    var gps by remember { mutableStateOf<GeoCoordinate?>(null) }
    // The exact door: the centre of the map once the customer has moved the pin there.
    var pinned by remember { mutableStateOf<GeoCoordinate?>(null) }
    var gpsState by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun locate() {
        gpsState = "gps_searching"
        scope.launch {
            gps = viewModel.currentLocation()
            gpsState = if (gps != null) "gps_found" else "gps_failed"
            if (gps != null) { landmark = null; pinned = null }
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
            tr("use_my_location"), icon = Icons.Default.MyLocation, modifier = Modifier.fillMaxWidth(),
            container = if (gps != null) TerbYellow else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (gps != null) com.example.ui.theme.TerbInk else MaterialTheme.colorScheme.onSurface,
            onClick = { if (LocationHelper.hasPermission(context)) locate() else permission.launch(LocationHelper.PERMISSIONS) }
        )
        if (gpsState.isNotEmpty()) MutedText(tr(gpsState), Modifier.padding(top = 4.dp))
        MutedText(tr("or_pick_area"), Modifier.padding(top = 12.dp, bottom = 6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AddisLandmarks.all.forEach { l ->
                TerbChip("${l.emoji} ${l.displayName(language)}", landmark == l, { landmark = l; gps = null; gpsState = ""; pinned = null }, Modifier.testTag("area_${l.id}"))
            }
        }
        val start = gps ?: landmark?.coordinate
        MutedText(tr("move_pin"), Modifier.padding(top = 12.dp, bottom = 6.dp))
        Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp))) {
            StreetMap(
                pins = emptyList(), modifier = Modifier.matchParentSize().testTag("address_map"),
                focus = MapFocus.Center(start ?: ADDIS_ABABA, if (start != null) 16.5 else 12.5), focusKey = start,
                onCenter = { at, byHand -> if (byHand || start != null) pinned = at }
            )
            Icon(
                Icons.Default.LocationOn, contentDescription = null, tint = TerbRed,
                modifier = Modifier.align(Alignment.Center).offset(y = (-18).dp).size(40.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        TerbField(title, { title = it }, tr("address_label"), Modifier.testTag("address_title"))
        Spacer(Modifier.height(8.dp))
        TerbField(details, { details = it }, tr("address_details"), Modifier.testTag("address_details"), singleLine = false)
        Spacer(Modifier.height(12.dp))
        val point = pinned ?: gps ?: landmark?.coordinate
        TerbButton(
            tr("save"), enabled = point != null && title.isNotBlank() && details.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("address_save"),
            onClick = {
                viewModel.addAddress(title, details, landmark?.displayName(language).orEmpty(), point!!)
                title = ""; details = ""; landmark = null; gps = null; gpsState = ""; pinned = null
            }
        )
        Spacer(Modifier.height(20.dp))
    }
}
