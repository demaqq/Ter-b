package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BakeryDining
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalPharmacy
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.CatalogRepository
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.Store
import com.example.model.StoreCategory
import com.example.model.TerbStrings
import com.example.ui.components.AddisCartographicMap
import com.example.ui.components.AddisMapStyle
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbEmeraldContainer
import com.example.ui.theme.TerbYellow
import com.example.ui.theme.TerbYellowContainer
import com.example.ui.theme.TerbYellowDark
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

internal const val TERB_LIGHT_MAP_STYLE_JSON = """[
  {"elementType":"geometry","stylers":[{"color":"#f4f6f8"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#475569"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#ffffff"}]},
  {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#cdeed9"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#bae6fd"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#ffffff"}]},
  {"featureType":"road.arterial","elementType":"geometry.stroke","stylers":[{"color":"#cbd5e1"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#fef3c7"}]},
  {"featureType":"road.highway","elementType":"geometry.stroke","stylers":[{"color":"#f59e0b"}]},
  {"featureType":"poi.business","stylers":[{"visibility":"off"}]}
]"""

internal const val TERB_DARK_MAP_STYLE_JSON = """[
  {"elementType":"geometry","stylers":[{"color":"#0f1520"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#94a3b8"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#0f1520"}]},
  {"featureType":"poi.park","elementType":"geometry","stylers":[{"color":"#0e2920"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#153452"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#243044"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#5c4214"}]},
  {"featureType":"road.highway","elementType":"geometry.stroke","stylers":[{"color":"#b47812"}]},
  {"featureType":"poi.business","stylers":[{"visibility":"off"}]}
]"""

@Composable
fun MapScreen(
    viewModel: TerbViewModel
) {
    BackHandler {
        viewModel.navigateTo(AppScreen.HOME)
    }

    val language by viewModel.selectedLanguage.collectAsState()
    val selectedCategory by viewModel.mapCategoryFilter.collectAsState()
    val selectedStore by viewModel.selectedMapStore.collectAsState()
    val favoriteStoreIds by viewModel.favoriteStoreIds.collectAsState()
    val customerVehicle by viewModel.customerVehicleType.collectAsState()
    val currentAddress by viewModel.currentAddress.collectAsState()
    val isDarkTheme by viewModel.isDarkTheme.collectAsState()

    val hasValidMapsKey = remember {
        val key = try { BuildConfig.MAPS_API_KEY } catch (_: Exception) { "" }
        key.isNotBlank() && key != "YOUR_GOOGLE_MAPS_API_KEY"
    }

    // Use native Google Maps SDK when a real API key is configured; otherwise showcase
    // the full-fidelity Addis Ababa vector cartographic engine with zero blank tiles.
    var useGoogleSdk by remember(hasValidMapsKey) { mutableStateOf(hasValidMapsKey) }
    var mapStyle by remember(isDarkTheme) {
        mutableStateOf(if (isDarkTheme) AddisMapStyle.NIGHT else AddisMapStyle.DAYLIGHT)
    }
    var showTraffic by remember { mutableStateOf(true) }
    var zoomDeltaTrigger by remember { mutableStateOf(0 to 1f) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var pinSavedMessage by remember { mutableStateOf<String?>(null) }

    val addisAbabaCenter = remember { LatLng(9.005401, 38.763611) }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(addisAbabaCenter, 13.1f)
    }
    val carouselState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val filteredStores = remember(selectedCategory) {
        CatalogRepository.stores.filter { store ->
            selectedCategory == StoreCategory.ALL || store.category == selectedCategory
        }
    }

    val mapCategories = remember {
        listOf(
            StoreCategory.ALL,
            StoreCategory.RESTAURANTS,
            StoreCategory.BAKERY,
            StoreCategory.GROCERIES,
            StoreCategory.PHARMACY
        )
    }

    val focusCoord: GeoCoordinate? = selectedStore?.coordinate
    val focusZoom: Float? = if (selectedStore != null) 1.38f else null

    // Sync Google SDK camera & bottom carousel when selectedStore changes
    LaunchedEffect(selectedStore?.id) {
        val store = selectedStore ?: return@LaunchedEffect
        if (useGoogleSdk) {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(
                    LatLng(store.coordinate.lat, store.coordinate.lng),
                    14.3f
                ),
                durationMs = 500
            )
        }
        val index = filteredStores.indexOfFirst { it.id == store.id }
        if (index >= 0) {
            carouselState.animateScrollToItem(index)
        }
    }

    // Auto-clear delivery pin confirmation toast
    LaunchedEffect(pinSavedMessage) {
        if (pinSavedMessage != null) {
            kotlinx.coroutines.delay(2200)
            pinSavedMessage = null
        }
    }

    val mapProperties = remember(mapStyle, showTraffic) {
        val styleJson = if (mapStyle == AddisMapStyle.NIGHT) TERB_DARK_MAP_STYLE_JSON else TERB_LIGHT_MAP_STYLE_JSON
        MapProperties(
            mapType = if (mapStyle == AddisMapStyle.TERRAIN) MapType.HYBRID else MapType.NORMAL,
            isBuildingEnabled = true,
            isTrafficEnabled = showTraffic,
            mapStyleOptions = if (mapStyle == AddisMapStyle.TERRAIN) null else runCatching { MapStyleOptions(styleJson) }.getOrNull()
        )
    }
    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            compassEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Full-Bleed Map Canvas (Native Google Maps SDK when key exists, else Cartographic Addis Map)
        if (hasValidMapsKey && useGoogleSdk) {
            GoogleMap(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("addis_google_map"),
                cameraPositionState = cameraPositionState,
                properties = mapProperties,
                uiSettings = mapUiSettings,
                onMapClick = { viewModel.selectMapStore(null) }
            ) {
                filteredStores.forEach { store ->
                    key(store.id) {
                        val isSelected = selectedStore?.id == store.id
                        val pinHue = when {
                            isSelected -> BitmapDescriptorFactory.HUE_ORANGE
                            store.category == StoreCategory.GROCERIES -> BitmapDescriptorFactory.HUE_GREEN
                            store.category == StoreCategory.PHARMACY -> BitmapDescriptorFactory.HUE_AZURE
                            else -> BitmapDescriptorFactory.HUE_YELLOW
                        }
                        val markerState = remember {
                            MarkerState(position = LatLng(store.coordinate.lat, store.coordinate.lng))
                        }
                        val markerIcon = remember(pinHue) {
                            runCatching { BitmapDescriptorFactory.defaultMarker(pinHue) }.getOrNull()
                        }

                        Marker(
                            state = markerState,
                            title = store.name,
                            snippet = "${store.neighborhood} • ${store.deliveryTimeMin} min",
                            icon = markerIcon,
                            onClick = {
                                viewModel.selectMapStore(store)
                                true
                            }
                        )
                    }
                }
            }
        } else {
            AddisCartographicMap(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("addis_cartographic_map"),
                style = mapStyle,
                showTraffic = showTraffic,
                showRoamingCouriers = true,
                stores = filteredStores,
                selectedStoreId = selectedStore?.id,
                onStoreClick = { store -> viewModel.selectMapStore(store) },
                onMapTap = { viewModel.selectMapStore(null) },
                focusCoord = focusCoord,
                focusZoom = focusZoom,
                zoomDeltaTrigger = zoomDeltaTrigger,
                recenterTrigger = recenterTrigger,
                scaleBarBottomPadding = 176.dp
            )
        }

        // 2. Minimal Frosted Top Header + Compact Category Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo(AppScreen.HOME) },
                        modifier = Modifier.testTag("map_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Home",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(TerbEmerald)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TerbStrings.get("explore_addis_map", language),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${filteredStores.size} ${TerbStrings.get("nearby_stores", language)} • $currentAddress",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasValidMapsKey) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (useGoogleSdk) Color(0xFF0F172A) else TerbYellowContainer,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .minimumInteractiveComponentSize()
                                .clickable { useGoogleSdk = !useGoogleSdk }
                                .testTag("map_sdk_toggle")
                        ) {
                            Text(
                                text = if (useGoogleSdk) "SDK" else "MAP",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (useGoogleSdk) TerbYellow else Color(0xFF78350F),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = TerbEmeraldContainer,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = TerbEmerald,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "Addis",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF065F46)
                                )
                            }
                        }
                    }
                }
            }

            // Sleek Category Filter Row
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(mapCategories) { category ->
                    val isSelected = category == selectedCategory
                    val label = when (category) {
                        StoreCategory.ALL -> if (language == Language.AMHARIC) "ሁሉም" else "All"
                        StoreCategory.RESTAURANTS -> TerbStrings.get("food_restaurants", language)
                        StoreCategory.BAKERY -> TerbStrings.get("cafe_bakery", language)
                        StoreCategory.GROCERIES -> TerbStrings.get("groceries", language)
                        StoreCategory.PHARMACY -> TerbStrings.get("pharmacy", language)
                        StoreCategory.PACKAGE -> TerbStrings.get("package_courier", language)
                    }
                    val icon: ImageVector = when (category) {
                        StoreCategory.ALL -> Icons.Default.GridView
                        StoreCategory.RESTAURANTS -> Icons.Default.Restaurant
                        StoreCategory.BAKERY -> Icons.Default.BakeryDining
                        StoreCategory.GROCERIES -> Icons.Default.ShoppingBag
                        StoreCategory.PHARMACY -> Icons.Default.LocalPharmacy
                        StoreCategory.PACKAGE -> Icons.Default.LocationOn
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) Color(0xFF0F172A) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        border = if (isSelected) BorderStroke(1.5.dp, TerbYellow) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shadowElevation = if (isSelected) 4.dp else 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { viewModel.setMapCategoryFilter(category) }
                            .testTag("map_filter_${category.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) TerbYellow else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Pin-saved confirmation chip (beU-style delivery pin feedback)
            AnimatedVisibility(
                visible = pinSavedMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A),
                    border = BorderStroke(1.dp, TerbEmerald),
                    shadowElevation = 6.dp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = TerbEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = pinSavedMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 3. Unified Floating Right Tool Capsule (Layer, Traffic, Zoom, Recenter)
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 52.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        val values = AddisMapStyle.values()
                        mapStyle = values[(mapStyle.ordinal + 1) % values.size]
                    },
                    modifier = Modifier.testTag("map_layer_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = "Cycle Map Style",
                        tint = if (mapStyle != AddisMapStyle.DAYLIGHT) TerbYellowDark else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                IconButton(
                    onClick = { showTraffic = !showTraffic },
                    modifier = Modifier.testTag("map_traffic_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Traffic,
                        contentDescription = "Toggle Traffic Flow",
                        tint = if (showTraffic) TerbEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                HorizontalDivider(modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                IconButton(
                    onClick = {
                        if (hasValidMapsKey && useGoogleSdk) {
                            coroutineScope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomIn()) }
                        } else {
                            zoomDeltaTrigger = (zoomDeltaTrigger.first + 1) to 1.32f
                        }
                    },
                    modifier = Modifier.testTag("map_zoom_in")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                }
                HorizontalDivider(modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                IconButton(
                    onClick = {
                        if (hasValidMapsKey && useGoogleSdk) {
                            coroutineScope.launch { cameraPositionState.animate(CameraUpdateFactory.zoomOut()) }
                        } else {
                            zoomDeltaTrigger = (zoomDeltaTrigger.first + 1) to 0.76f
                        }
                    },
                    modifier = Modifier.testTag("map_zoom_out")
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                }
                HorizontalDivider(modifier = Modifier.width(28.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                IconButton(
                    onClick = {
                        viewModel.selectMapStore(null)
                        if (hasValidMapsKey && useGoogleSdk) {
                            coroutineScope.launch {
                                cameraPositionState.animate(
                                    update = CameraUpdateFactory.newLatLngZoom(addisAbabaCenter, 13.1f),
                                    durationMs = 500
                                )
                            }
                        } else {
                            recenterTrigger++
                        }
                    },
                    modifier = Modifier.testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Recenter on Addis Ababa",
                        tint = TerbYellowDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 4. Bottom Swipeable Store Discovery Carousel (2-way synced with pins + Deliver Here pin action!)
        LazyRow(
            state = carouselState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 4.dp)
        ) {
            itemsIndexed(filteredStores, key = { _, store -> store.id }) { _, store ->
                val isSelected = selectedStore?.id == store.id
                val isFavorite = favoriteStoreIds.contains(store.id)
                val adjustedETA = (store.deliveryTimeMin * customerVehicle.speedFactor).toInt().coerceAtLeast(10)
                val adjustedFee = (store.deliveryFeeEtb * (customerVehicle.baseFeeEtb / 50.0)).coerceAtLeast(30.0)

                MapCarouselStoreCard(
                    store = store,
                    language = language,
                    isSelected = isSelected,
                    deliveryEta = adjustedETA,
                    deliveryFee = adjustedFee,
                    isFavorite = isFavorite,
                    onSelect = { viewModel.selectMapStore(store) },
                    onToggleFavorite = { viewModel.toggleFavoriteStore(store.id) },
                    onPinAddress = {
                        viewModel.setDeliveryAddress("${store.neighborhood}, Addis Ababa")
                        pinSavedMessage = if (language == Language.AMHARIC) {
                            "አድራሻ ወደ ${store.neighborhood} ተቀይሯል"
                        } else {
                            "Delivery zone pinned to ${store.neighborhood}"
                        }
                    },
                    onOpenStore = { viewModel.selectStore(store) }
                )
            }
        }
    }
}

@Composable
private fun MapCarouselStoreCard(
    store: Store,
    language: Language,
    isSelected: Boolean,
    deliveryEta: Int,
    deliveryFee: Double,
    isFavorite: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPinAddress: () -> Unit,
    onOpenStore: () -> Unit
) {
    val displayName = if (language == Language.AMHARIC || language == Language.TIGRINYA) {
        store.amharicName
    } else {
        store.name
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) TerbYellow else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 10.dp else 4.dp),
        modifier = Modifier
            .width(308.dp)
            .clickable { onSelect() }
            .testTag("map_store_card_${store.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TerbYellowContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = store.bannerEmoji, fontSize = 25.sp)
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = TerbEmeraldContainer
                        ) {
                            Text(
                                text = store.neighborhood,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF065F46),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = TerbYellow,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "${store.rating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$deliveryEta–${deliveryEta + 6} ${TerbStrings.get("min", language)} • ${deliveryFee.toInt()} ${TerbStrings.get("etb", language)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("map_favorite_${store.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite Store",
                        tint = if (isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onPinAddress() }
                        .testTag("map_pin_zone_${store.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = "Pin delivery zone",
                            tint = TerbEmerald,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (language == Language.AMHARIC) "ቦታ ምረጥ" else "Pin Zone",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = onOpenStore,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TerbYellow,
                        contentColor = Color(0xFF0F172A)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("map_view_menu_${store.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = TerbStrings.get("view_menu", language),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
