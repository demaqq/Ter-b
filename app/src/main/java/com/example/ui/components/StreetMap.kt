package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.GeoCoordinate
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/** Free OpenStreetMap streets from OpenFreeMap: no key, no account, OSM attribution shown on the map. */
const val STREET_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
val ADDIS_ABABA = GeoCoordinate(9.0125, 38.7695)

enum class PinKind(val color: String, val radius: Float) {
    STORE("#F5B700", 7f), SELECTED("#F97316", 11f), HOME("#2563EB", 8f),
    PICKUP("#16A34A", 9f), DROPOFF("#DC2626", 9f), COURIER("#111827", 10f)
}

data class MapPin(val id: String, val at: GeoCoordinate, val kind: PinKind)

sealed interface MapFocus {
    data class Fit(val points: List<GeoCoordinate>) : MapFocus
    data class Center(val at: GeoCoordinate, val zoom: Double) : MapFocus
}

private const val ROUTE = "terb-route"
private fun sourceId(kind: PinKind) = "terb-pins-${kind.name}"
private fun layerId(kind: PinKind) = "terb-pins-layer-${kind.name}"
private fun GeoCoordinate.ll() = LatLng(lat, lng)
private fun GeoCoordinate.point() = Point.fromLngLat(lng, lat)

/**
 * A real street map (MapLibre) used when no Google Maps key is set. Pins are drawn as coloured dots, the
 * route as a line along the roads. Tapping a pin reports its id; tapping elsewhere reports a map tap.
 * [focusKey] decides when the camera moves, so a new courier position doesn't yank the view around.
 */
@Composable
fun StreetMap(
    pins: List<MapPin>,
    modifier: Modifier = Modifier,
    route: List<GeoCoordinate> = emptyList(),
    focus: MapFocus? = null,
    focusKey: Any? = focus,
    onPinClick: (String) -> Unit = {},
    onMapTap: () -> Unit = {},
    /** Called with the map's centre each time it comes to rest; [byHand] is true once the user has dragged it. */
    onCenter: ((at: GeoCoordinate, byHand: Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).also { view ->
            view.onCreate(null)
            // Inside a scrolling list or sheet, let the map keep the finger it was touched with.
            @Suppress("ClickableViewAccessibility")
            view.setOnTouchListener { v, _ -> v.parent?.requestDisallowInterceptTouchEvent(true); false }
        }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val pinClick by rememberUpdatedState(onPinClick)
    val mapTap by rememberUpdatedState(onMapTap)
    val center by rememberUpdatedState(onCenter)
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop()
            mapView.onDestroy()
        }
    }

    DisposableEffect(mapView) {
        mapView.getMapAsync { m ->
            m.uiSettings.isRotateGesturesEnabled = false
            m.uiSettings.isTiltGesturesEnabled = false
            m.cameraPosition = CameraPosition.Builder().target(ADDIS_ABABA.ll()).zoom(12.5).build()
            m.addOnMapClickListener { at ->
                val layers = PinKind.entries.map { layerId(it) }.toTypedArray()
                val id = m.queryRenderedFeatures(m.projection.toScreenLocation(at), *layers).firstOrNull()?.getStringProperty("id")
                if (id != null) pinClick(id) else mapTap()
                true
            }
            var byHand = false
            m.addOnCameraMoveStartedListener { reason ->
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) byHand = true
            }
            m.addOnCameraIdleListener {
                m.cameraPosition.target?.let { t -> center?.invoke(GeoCoordinate(t.latitude, t.longitude), byHand) }
            }
            m.setStyle(Style.Builder().fromUri(STREET_STYLE_URL)) { s ->
                s.addSource(GeoJsonSource(ROUTE))
                s.addLayer(
                    LineLayer(ROUTE, ROUTE).withProperties(
                        lineColor("#1F2937"), lineWidth(5f), lineOpacity(0.8f),
                        lineCap(Property.LINE_CAP_ROUND), lineJoin(Property.LINE_JOIN_ROUND)
                    )
                )
                PinKind.entries.forEach { kind ->
                    s.addSource(GeoJsonSource(sourceId(kind)))
                    s.addLayer(
                        CircleLayer(layerId(kind), sourceId(kind)).withProperties(
                            circleColor(kind.color), circleRadius(kind.radius), circleStrokeColor("#FFFFFF"), circleStrokeWidth(2.5f)
                        )
                    )
                }
                style = s
            }
            map = m
        }
        onDispose { }
    }

    LaunchedEffect(style, pins) {
        val s = style ?: return@LaunchedEffect
        PinKind.entries.forEach { kind ->
            val features = pins.filter { it.kind == kind }.map { pin ->
                Feature.fromGeometry(pin.at.point()).also { it.addStringProperty("id", pin.id) }
            }
            s.getSourceAs<GeoJsonSource>(sourceId(kind))?.setGeoJson(FeatureCollection.fromFeatures(features))
        }
    }

    LaunchedEffect(style, route) {
        val s = style ?: return@LaunchedEffect
        val features = if (route.size >= 2) listOf(Feature.fromGeometry(LineString.fromLngLats(route.map { it.point() }))) else emptyList()
        s.getSourceAs<GeoJsonSource>(ROUTE)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    LaunchedEffect(map, focusKey) {
        val m = map ?: return@LaunchedEffect
        when (val f = focus) {
            is MapFocus.Fit -> {
                val points = f.points.distinct()
                if (points.size >= 2) {
                    val bounds = LatLngBounds.Builder().apply { points.forEach { include(it.ll()) } }.build()
                    m.easeCamera(CameraUpdateFactory.newLatLngBounds(bounds, 120))
                } else points.firstOrNull()?.let { m.easeCamera(CameraUpdateFactory.newLatLngZoom(it.ll(), 14.5)) }
            }
            is MapFocus.Center -> m.easeCamera(CameraUpdateFactory.newLatLngZoom(f.at.ll(), f.zoom))
            null -> Unit
        }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}
