package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GeoCoordinate
import com.example.model.StoreCategory
import com.example.ui.components.MapFocus
import com.example.ui.components.MapPin
import com.example.ui.components.PinKind
import com.example.ui.components.StreetMap
import com.example.ui.components.ADDIS_ABABA
import com.example.ui.components.LocalLanguage
import com.example.ui.components.TERB_DARK_MAP_STYLE_JSON
import com.example.ui.components.TERB_LIGHT_MAP_STYLE_JSON
import com.example.ui.components.TerbChip
import com.example.ui.components.displayName
import com.example.ui.components.hasMapsKey
import com.example.ui.components.latLng
import com.example.ui.components.tr
import com.example.ui.viewmodel.TerbViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

private val ADDIS = LatLng(ADDIS_ABABA.lat, ADDIS_ABABA.lng)
private const val HOME_PIN = "home"

@Composable
fun MapScreen(viewModel: TerbViewModel) {
    val all by viewModel.stores.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    val selected by viewModel.selectedStore.collectAsStateWithLifecycle()
    val address by viewModel.address.collectAsStateWithLifecycle()
    val dark by viewModel.isDarkTheme.collectAsStateWithLifecycle()
    val language = LocalLanguage.current
    val stores = remember(all, category) { all.orEmpty().filter { category == StoreCategory.ALL || it.category == category } }
    val home = address?.let { GeoCoordinate(it.latitude, it.longitude) }
    var recenter by remember { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        if (hasMapsKey) {
            val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(home?.latLng() ?: ADDIS, 13f) }
            LaunchedEffect(selected?.id) { selected?.let { camera.animate(CameraUpdateFactory.newLatLngZoom(it.coordinate.latLng(), 14.5f)) } }
            LaunchedEffect(recenter) { if (recenter > 0) camera.animate(CameraUpdateFactory.newLatLngZoom(home?.latLng() ?: ADDIS, 13f)) }
            GoogleMap(
                Modifier.fillMaxSize(), cameraPositionState = camera, onMapClick = { viewModel.selectStoreOnMap(null) },
                properties = remember(dark) { MapProperties(mapStyleOptions = MapStyleOptions(if (dark) TERB_DARK_MAP_STYLE_JSON else TERB_LIGHT_MAP_STYLE_JSON)) },
                uiSettings = remember { MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false) }
            ) {
                stores.forEach { s ->
                    androidx.compose.runtime.key(s.id) {
                        Marker(
                            state = remember { MarkerState(s.coordinate.latLng()) }, title = s.displayName(language),
                            icon = BitmapDescriptorFactory.defaultMarker(if (s.id == selected?.id) BitmapDescriptorFactory.HUE_ORANGE else BitmapDescriptorFactory.HUE_YELLOW),
                            onClick = { viewModel.selectStoreOnMap(s.id); true }
                        )
                    }
                }
                home?.let { h -> Marker(state = remember(h) { MarkerState(h.latLng()) }, icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)) }
            }
        } else {
            val pins = remember(stores, selected?.id, home) {
                stores.map { MapPin(it.id, it.coordinate, if (it.id == selected?.id) PinKind.SELECTED else PinKind.STORE) } +
                    listOfNotNull(home?.let { MapPin(HOME_PIN, it, PinKind.HOME) })
            }
            StreetMap(
                pins, Modifier.fillMaxSize().testTag("addis_map"),
                focus = selected?.let { MapFocus.Center(it.coordinate, 15.0) } ?: MapFocus.Center(home ?: ADDIS_ABABA, 13.0),
                focusKey = selected?.id to recenter,
                onPinClick = { id -> if (id != HOME_PIN) viewModel.selectStoreOnMap(id) },
                onMapTap = { viewModel.selectStoreOnMap(null) }
            )
        }

        LazyRow(Modifier.align(Alignment.TopStart), contentPadding = PaddingValues(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StoreCategory.entries.filter { it != StoreCategory.PACKAGE }) { c -> TerbChip(tr(c.key), c == category, { viewModel.setCategory(c) }, icon = categoryIcon(c)) }
        }
        SmallFloatingActionButton(
            onClick = { viewModel.selectStoreOnMap(null); recenter++ }, containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)
        ) { Icon(Icons.Default.MyLocation, contentDescription = tr("recenter")) }

        selected?.let { StoreCard(it, viewModel, Modifier.align(Alignment.BottomCenter).padding(14.dp)) }
    }
}
