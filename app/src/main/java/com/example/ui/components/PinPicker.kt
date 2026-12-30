package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.model.AddisLandmarks
import com.example.model.GeoCoordinate
import com.example.ui.theme.TerbRed
import com.example.util.Geo
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

/** Keeps a chosen point when the phone is turned. */
val GeoSaver = listSaver<GeoCoordinate?, Double>({ p -> if (p == null) emptyList() else listOf(p.lat, p.lng) }, { if (it.isEmpty()) null else GeoCoordinate(it[0], it[1]) })

/**
 * Full screen, so moving the map never fights with a scrolling sheet. The pin stays in the middle; the map moves under it.
 * [chosen] is false when [start] is only somewhere to begin: then the map has to be moved before it can be confirmed.
 */
@Composable
fun PinPicker(start: GeoCoordinate, chosen: Boolean, dark: Boolean, onPick: (GeoCoordinate) -> Unit, onDismiss: () -> Unit) {
    // From Android 15 a dialog is measured with the height of the whole screen but still placed below the status bar,
    // which pushes the confirm button off the bottom. There it takes the whole screen and the padding below keeps it clear.
    val wholeScreen = Build.VERSION.SDK_INT >= 35
    Dialog(onDismiss, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !wholeScreen)) {
        val view = LocalView.current
        if (wholeScreen) SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let {
                it.attributes = it.attributes.apply { fitInsetsTypes = 0 }
                WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark
            }
        }
        var moved by rememberSaveable(stateSaver = GeoSaver) { mutableStateOf<GeoCoordinate?>(null) }
        // Fixed when the map opens: a GPS answer arriving later must not change what is saved under the visible pin.
        val begin = remember { moved ?: start }
        val canStart = remember { chosen }
        fun move(to: GeoCoordinate) { if (canStart || moved != null || Geo.distanceKm(begin, to) > 0.02) moved = to }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).systemBarsPadding()) {
            ScreenHeader(tr("pin_title"), onBack = onDismiss)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (hasMapsKey) {
                    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(begin.latLng(), 17f) }
                    GoogleMap(
                        Modifier.fillMaxSize().testTag("pin_map"), cameraPositionState = camera,
                        properties = remember(dark) { MapProperties(mapStyleOptions = MapStyleOptions(if (dark) TERB_DARK_MAP_STYLE_JSON else TERB_LIGHT_MAP_STYLE_JSON)) },
                        uiSettings = remember { MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false) }
                    )
                    val target = camera.position.target
                    LaunchedEffect(target) { move(GeoCoordinate(target.latitude, target.longitude)) }
                } else AddisCartographicMap(
                    Modifier.fillMaxSize().testTag("pin_map"), style = if (dark) AddisMapStyle.NIGHT else AddisMapStyle.DAYLIGHT,
                    startAt = begin, startZoom = 3f, onCenterChange = ::move
                )
                // The icon's tip is 2/24 above its bottom edge; this puts the tip on the exact middle of the map.
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = TerbRed, modifier = Modifier.align(Alignment.Center).offset(y = (-20).dp).size(48.dp))
                Box(Modifier.align(Alignment.Center).size(5.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape))
            }
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                BoldText(tr("pin_hint"))
                if (!hasMapsKey) {
                    // Past the drawn roads the map is empty, so say in words where the pin is.
                    val at = moved ?: begin
                    val near = AddisLandmarks.all.minBy { Geo.distanceKm(it.coordinate, at) }
                    BoldText(tr("pin_near", "%.1f".format(java.util.Locale.US, Geo.distanceKm(near.coordinate, at)), near.displayName(LocalLanguage.current)), Modifier.padding(top = 4.dp).testTag("pin_near"))
                }
                if (!hasMapsKey) MutedText(tr("pin_simple_map"), Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(12.dp))
                TerbButton(tr("pin_confirm"), { onPick(moved ?: begin) }, Modifier.fillMaxWidth().testTag("pin_confirm"), enabled = canStart || moved != null)
            }
        }
    }
}
