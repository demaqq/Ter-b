package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.Store
import com.example.model.StoreCategory
import com.example.ui.theme.GoogleBlue
import com.example.ui.theme.TerbEmerald
import com.example.ui.theme.TerbYellow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class AddisMapStyle(val label: String) {
    DAYLIGHT("Map"),
    TERRAIN("Terrain"),
    NIGHT("Night")
}

data class AddisRoamingCourier(
    val id: String,
    val name: String,
    val vehicleType: DeliveryVehicleType,
    val baseLat: Double,
    val baseLng: Double,
    val angleOffset: Float
)

private data class MapPalette(
    val land: Color,
    val landSubtle: Color,
    val blockPrimary: Color,
    val blockSecondary: Color,
    val park: Color,
    val forest: Color,
    val contour: Color,
    val water: Color,
    val waterBank: Color,
    val roadMinor: Color,
    val roadMinorCasing: Color,
    val roadMajor: Color,
    val roadMajorCasing: Color,
    val highway: Color,
    val highwayCasing: Color,
    val plazaFill: Color,
    val plazaRing: Color,
    val labelBg: Color,
    val labelText: Color,
    val streetText: Color,
    val routeMain: Color,
    val routeDone: Color,
    val routeCasing: Color
)

private fun paletteFor(style: AddisMapStyle): MapPalette = when (style) {
    AddisMapStyle.DAYLIGHT -> MapPalette(
        land = Color(0xFFF3F5F8),
        landSubtle = Color(0xFFEBEFF4),
        blockPrimary = Color(0xFFE7EBF0),
        blockSecondary = Color(0xFFDDE3EA),
        park = Color(0xFFCDEFD9),
        forest = Color(0xFFB3E3C6),
        contour = Color(0xFF9AC9AE).copy(alpha = 0.45f),
        water = Color(0xFFAEDDF9),
        waterBank = Color(0xFF8CC9EE).copy(alpha = 0.45f),
        roadMinor = Color(0xFFFFFFFF),
        roadMinorCasing = Color(0xFFD7DEE7),
        roadMajor = Color(0xFFFFFFFF),
        roadMajorCasing = Color(0xFFBCC7D4),
        highway = Color(0xFFFEF3C7),
        highwayCasing = Color(0xFFE8B955),
        plazaFill = Color(0xFFFDE8A8).copy(alpha = 0.55f),
        plazaRing = Color(0xFFD9A640),
        labelBg = Color.White.copy(alpha = 0.88f),
        labelText = Color(0xFF0F172A),
        streetText = Color(0xFF64748B),
        routeMain = TerbYellow,
        routeDone = TerbEmerald,
        routeCasing = Color(0xFF0F172A)
    )
    AddisMapStyle.TERRAIN -> MapPalette(
        land = Color(0xFFEEF2E8),
        landSubtle = Color(0xFFE3EAD9),
        blockPrimary = Color(0xFFDDE3D5),
        blockSecondary = Color(0xFFD2DAC8),
        park = Color(0xFFC1E0BA),
        forest = Color(0xFFA2CFA0),
        contour = Color(0xFF7CA97B).copy(alpha = 0.42f),
        water = Color(0xFF9AD9E6),
        waterBank = Color(0xFF73BFCB).copy(alpha = 0.5f),
        roadMinor = Color(0xFFFAFBF8),
        roadMinorCasing = Color(0xFFC7CEC0),
        roadMajor = Color(0xFFFFFFFF),
        roadMajorCasing = Color(0xFFB1BAA8),
        highway = Color(0xFFF9E5B4),
        highwayCasing = Color(0xFFCFA248),
        plazaFill = Color(0xFFF2D99B).copy(alpha = 0.6f),
        plazaRing = Color(0xFFB58A32),
        labelBg = Color(0xFFFBFDF8).copy(alpha = 0.90f),
        labelText = Color(0xFF1E291C),
        streetText = Color(0xFF566552),
        routeMain = GoogleBlue,
        routeDone = TerbEmerald,
        routeCasing = Color.White
    )
    AddisMapStyle.NIGHT -> MapPalette(
        land = Color(0xFF0F1520),
        landSubtle = Color(0xFF131B29),
        blockPrimary = Color(0xFF192233),
        blockSecondary = Color(0xFF1E293D),
        park = Color(0xFF102A22),
        forest = Color(0xFF13362B),
        contour = Color(0xFF1E5040).copy(alpha = 0.5f),
        water = Color(0xFF153452),
        waterBank = Color(0xFF1D476E).copy(alpha = 0.55f),
        roadMinor = Color(0xFF202B3D),
        roadMinorCasing = Color(0xFF141C29),
        roadMajor = Color(0xFF2D3B52),
        roadMajorCasing = Color(0xFF172030),
        highway = Color(0xFF5C4214),
        highwayCasing = Color(0xFFB47812),
        plazaFill = Color(0xFF3A2F12),
        plazaRing = TerbYellow.copy(alpha = 0.7f),
        labelBg = Color(0xFF0F172A).copy(alpha = 0.85f),
        labelText = Color(0xFFF1F5F9),
        streetText = Color(0xFF8193AC),
        routeMain = TerbYellow,
        routeDone = TerbEmerald,
        routeCasing = Color(0xFF020617)
    )
}

private data class BuildingFootprint(
    val lat: Double,
    val lng: Double,
    val widthDeg: Float,
    val heightDeg: Float,
    val angleDeg: Float,
    val isAccent: Boolean
)

private data class DistrictLabel(
    val name: String,
    val lat: Double,
    val lng: Double,
    val minZoom: Float = 0.8f,
    val isPrimary: Boolean = true
)

private object AddisGeoData {
    const val CENTER_LAT = 9.0125
    const val CENTER_LNG = 38.7695
    // Approximate cos(9.0°): corrects horizontal distortion for Addis Ababa latitude
    const val COS_LAT = 0.9877f

    val entotoRidge = listOf(
        GeoCoordinate(9.0480, 38.7050),
        GeoCoordinate(9.0540, 38.7420),
        GeoCoordinate(9.0590, 38.7780),
        GeoCoordinate(9.0520, 38.8220),
        GeoCoordinate(9.0385, 38.8280),
        GeoCoordinate(9.0410, 38.7820),
        GeoCoordinate(9.0390, 38.7480),
        GeoCoordinate(9.0330, 38.7050)
    )

    val friendshipPark = listOf(
        GeoCoordinate(9.0265, 38.7565),
        GeoCoordinate(9.0298, 38.7640),
        GeoCoordinate(9.0235, 38.7668),
        GeoCoordinate(9.0195, 38.7610),
        GeoCoordinate(9.0220, 38.7545)
    )

    val peacockPark = listOf(
        GeoCoordinate(8.9990, 38.7705),
        GeoCoordinate(9.0025, 38.7765),
        GeoCoordinate(8.9968, 38.7795),
        GeoCoordinate(8.9935, 38.7735)
    )

    val auPark = listOf(
        GeoCoordinate(9.0020, 38.7320),
        GeoCoordinate(9.0045, 38.7395),
        GeoCoordinate(8.9960, 38.7405),
        GeoCoordinate(8.9935, 38.7330)
    )

    val gulleleGreen = listOf(
        GeoCoordinate(9.0430, 38.7160),
        GeoCoordinate(9.0460, 38.7320),
        GeoCoordinate(9.0365, 38.7345),
        GeoCoordinate(9.0345, 38.7190)
    )

    // Winding Kebena River & Little Akaki River
    val kebenaRiver = listOf(
        GeoCoordinate(9.0510, 38.7730),
        GeoCoordinate(9.0395, 38.7745),
        GeoCoordinate(9.0285, 38.7712),
        GeoCoordinate(9.0180, 38.7770),
        GeoCoordinate(9.0065, 38.7730),
        GeoCoordinate(8.9965, 38.7768),
        GeoCoordinate(8.9830, 38.7695),
        GeoCoordinate(8.9720, 38.7650)
    )

    val littleAkakiRiver = listOf(
        GeoCoordinate(9.0450, 38.7360),
        GeoCoordinate(9.0330, 38.7395),
        GeoCoordinate(9.0215, 38.7330),
        GeoCoordinate(9.0110, 38.7290),
        GeoCoordinate(8.9985, 38.7245),
        GeoCoordinate(8.9840, 38.7200)
    )

    // Ring Road & Expressways
    val highways: List<List<GeoCoordinate>> = listOf(
        // Ring Road East-North
        listOf(
            GeoCoordinate(8.9790, 38.7980),
            GeoCoordinate(8.9905, 38.8015),
            GeoCoordinate(9.0055, 38.8055),
            GeoCoordinate(9.0220, 38.8020),
            GeoCoordinate(9.0265, 38.8220),
            GeoCoordinate(9.0250, 38.8480)
        ),
        // Ring Road South-West
        listOf(
            GeoCoordinate(8.9790, 38.7980),
            GeoCoordinate(8.9800, 38.7720),
            GeoCoordinate(8.9845, 38.7530),
            GeoCoordinate(8.9915, 38.7320),
            GeoCoordinate(9.0035, 38.7160)
        ),
        // CMC Corridor / Megenagna - Arat Kilo
        listOf(
            GeoCoordinate(9.0220, 38.8020),
            GeoCoordinate(9.0270, 38.7860),
            GeoCoordinate(9.0320, 38.7650)
        )
    )

    // Major Addis Ababa Avenues
    val majorRoads: List<List<GeoCoordinate>> = listOf(
        // Africa Ave (Bole Rd): Meskel -> Bole Medhanialem -> Airport
        listOf(
            GeoCoordinate(9.0105, 38.7618),
            GeoCoordinate(9.0040, 38.7735),
            GeoCoordinate(8.9952, 38.7884),
            GeoCoordinate(8.9825, 38.7980)
        ),
        // Churchill Ave: Meskel -> Piassa -> Entoto
        listOf(
            GeoCoordinate(9.0105, 38.7618),
            GeoCoordinate(9.0185, 38.7575),
            GeoCoordinate(9.0270, 38.7540),
            GeoCoordinate(9.0350, 38.7520),
            GeoCoordinate(9.0480, 38.7525)
        ),
        // Haile Gebrselassie Ave: Meskel -> Kazanchis -> 22 Mazoria -> Megenagna
        listOf(
            GeoCoordinate(9.0105, 38.7618),
            GeoCoordinate(9.0165, 38.7695),
            GeoCoordinate(9.0195, 38.7725),
            GeoCoordinate(9.0145, 38.7870),
            GeoCoordinate(9.0220, 38.8020)
        ),
        // Ras Desta Damtew St: Meskel -> Mexico -> Tor Hailoch
        listOf(
            GeoCoordinate(9.0105, 38.7618),
            GeoCoordinate(9.0095, 38.7525),
            GeoCoordinate(9.0080, 38.7450),
            GeoCoordinate(9.0100, 38.7260)
        ),
        // Mexico -> Sarbet -> Debre Zeit Rd
        listOf(
            GeoCoordinate(9.0080, 38.7450),
            GeoCoordinate(9.0025, 38.7410),
            GeoCoordinate(8.9980, 38.7360),
            GeoCoordinate(8.9860, 38.7410)
        ),
        // Debre Zeit / Gotera -> Meskel
        listOf(
            GeoCoordinate(9.0105, 38.7618),
            GeoCoordinate(8.9990, 38.7580),
            GeoCoordinate(8.9890, 38.7550),
            GeoCoordinate(8.9760, 38.7565)
        ),
        // Ethio-China Friendship Rd: Gotera -> Bole Medhanialem
        listOf(
            GeoCoordinate(8.9890, 38.7550),
            GeoCoordinate(8.9912, 38.7715),
            GeoCoordinate(8.9952, 38.7884)
        ),
        // Bole Medhanialem -> 22 Mazoria -> Kazanchis -> Arat Kilo -> Piassa
        listOf(
            GeoCoordinate(8.9952, 38.7884),
            GeoCoordinate(9.0045, 38.7880),
            GeoCoordinate(9.0145, 38.7870)
        ),
        listOf(
            GeoCoordinate(9.0195, 38.7725),
            GeoCoordinate(9.0265, 38.7685),
            GeoCoordinate(9.0330, 38.7620),
            GeoCoordinate(9.0350, 38.7520)
        ),
        // Sarbet -> Gotera -> Bole
        listOf(
            GeoCoordinate(8.9980, 38.7360),
            GeoCoordinate(8.9920, 38.7465),
            GeoCoordinate(8.9890, 38.7550)
        ),
        // Piassa -> Mexico West Arterial
        listOf(
            GeoCoordinate(9.0350, 38.7520),
            GeoCoordinate(9.0260, 38.7415),
            GeoCoordinate(9.0165, 38.7405),
            GeoCoordinate(9.0080, 38.7450)
        )
    )

    // Secondary Neighborhood Connectors
    val minorRoads: List<List<GeoCoordinate>> = listOf(
        listOf(GeoCoordinate(9.0005, 38.7795), GeoCoordinate(9.0120, 38.7785), GeoCoordinate(9.0225, 38.7795)),
        listOf(GeoCoordinate(9.0030, 38.7835), GeoCoordinate(9.0095, 38.7950), GeoCoordinate(9.0145, 38.7870)),
        listOf(GeoCoordinate(9.0235, 38.7470), GeoCoordinate(9.0255, 38.7590), GeoCoordinate(9.0245, 38.7705)),
        listOf(GeoCoordinate(9.0145, 38.7510), GeoCoordinate(9.0170, 38.7625), GeoCoordinate(9.0195, 38.7725)),
        listOf(GeoCoordinate(9.0030, 38.7540), GeoCoordinate(9.0055, 38.7640), GeoCoordinate(9.0085, 38.7735)),
        listOf(GeoCoordinate(8.9960, 38.7630), GeoCoordinate(8.9985, 38.7730), GeoCoordinate(8.9960, 38.7820)),
        listOf(GeoCoordinate(9.0315, 38.7440), GeoCoordinate(9.0285, 38.7565), GeoCoordinate(9.0305, 38.7720)),
        listOf(GeoCoordinate(8.9990, 38.7920), GeoCoordinate(9.0080, 38.7995), GeoCoordinate(9.0180, 38.8040)),
        listOf(GeoCoordinate(9.0110, 38.7380), GeoCoordinate(9.0190, 38.7440), GeoCoordinate(9.0265, 38.7495)),
        listOf(GeoCoordinate(8.9930, 38.7805), GeoCoordinate(8.9850, 38.7885)),
        listOf(GeoCoordinate(9.0155, 38.7775), GeoCoordinate(9.0210, 38.7935)),
        listOf(GeoCoordinate(8.9945, 38.7365), GeoCoordinate(8.9875, 38.7290))
    )

    // Traffic Corridor Segments: (start, end, severity: 0=free, 1=moderate, 2=heavy)
    val trafficSegments: List<Triple<GeoCoordinate, GeoCoordinate, Int>> = listOf(
        Triple(GeoCoordinate(9.0220, 38.8020), GeoCoordinate(9.0250, 38.8380), 0),
        Triple(GeoCoordinate(8.9890, 38.7550), GeoCoordinate(8.9952, 38.7884), 0),
        Triple(GeoCoordinate(8.9952, 38.7884), GeoCoordinate(8.9830, 38.7980), 0),
        Triple(GeoCoordinate(9.0105, 38.7618), GeoCoordinate(9.0195, 38.7725), 1),
        Triple(GeoCoordinate(9.0195, 38.7725), GeoCoordinate(9.0145, 38.7870), 1),
        Triple(GeoCoordinate(9.0105, 38.7618), GeoCoordinate(8.9952, 38.7884), 1),
        Triple(GeoCoordinate(9.0105, 38.7618), GeoCoordinate(9.0080, 38.7450), 2),
        Triple(GeoCoordinate(9.0105, 38.7618), GeoCoordinate(9.0270, 38.7540), 2)
    )

    // Iconic roundabouts & plazas
    val roundabouts: List<Triple<GeoCoordinate, Float, Boolean>> = listOf(
        Triple(GeoCoordinate(9.0105, 38.7618), 0.0022f, true),  // Meskel Square (grand oval)
        Triple(GeoCoordinate(9.0080, 38.7450), 0.0014f, false), // Mexico Square
        Triple(GeoCoordinate(9.0220, 38.8020), 0.0016f, false), // Megenagna
        Triple(GeoCoordinate(9.0145, 38.7870), 0.0012f, false), // 22 Mazoria
        Triple(GeoCoordinate(8.9980, 38.7360), 0.0011f, false), // Sarbet
        Triple(GeoCoordinate(8.9952, 38.7884), 0.0013f, false)  // Bole Medhanialem
    )

    val districtLabels: List<DistrictLabel> = listOf(
        DistrictLabel("Meskel Square", 9.0105, 38.7618, minZoom = 0.7f, isPrimary = true),
        DistrictLabel("Bole", 8.9952, 38.7884, minZoom = 0.7f, isPrimary = true),
        DistrictLabel("Piassa", 9.0350, 38.7520, minZoom = 0.7f, isPrimary = true),
        DistrictLabel("Kazanchis", 9.0195, 38.7725, minZoom = 0.8f, isPrimary = true),
        DistrictLabel("Sarbet", 8.9980, 38.7360, minZoom = 0.8f, isPrimary = true),
        DistrictLabel("Megenagna", 9.0220, 38.8020, minZoom = 0.85f, isPrimary = true),
        DistrictLabel("Mexico", 9.0080, 38.7450, minZoom = 0.9f, isPrimary = false),
        DistrictLabel("22 Mazoria", 9.0145, 38.7870, minZoom = 0.95f, isPrimary = false),
        DistrictLabel("Arat Kilo", 9.0330, 38.7620, minZoom = 1.05f, isPrimary = false),
        DistrictLabel("Gotera", 8.9890, 38.7550, minZoom = 1.05f, isPrimary = false),
        DistrictLabel("Bole Atlas", 9.0020, 38.7810, minZoom = 1.25f, isPrimary = false),
        DistrictLabel("CMC", 9.0250, 38.8380, minZoom = 0.9f, isPrimary = false),
        DistrictLabel("Entoto Hills", 9.0465, 38.7640, minZoom = 0.85f, isPrimary = false)
    )

    // Deterministic organic building clusters (never uniform grid rectangles!)
    val buildingFootprints: List<BuildingFootprint> = run {
        val rng = Random(4207)
        data class ClusterSeed(
            val lat: Double,
            val lng: Double,
            val spreadLat: Double,
            val spreadLng: Double,
            val count: Int,
            val angleDeg: Float
        )
        val clusters = listOf(
            ClusterSeed(9.0320, 38.7510, 0.008, 0.011, 28, -12f), // Piassa dense core
            ClusterSeed(9.0195, 38.7720, 0.007, 0.009, 24, 18f),  // Kazanchis towers
            ClusterSeed(8.9985, 38.7875, 0.008, 0.011, 28, -8f),  // Bole commercial
            ClusterSeed(9.0145, 38.7875, 0.006, 0.009, 20, 12f),  // 22 Mazoria
            ClusterSeed(9.0085, 38.7455, 0.007, 0.009, 22, 4f),   // Mexico corridor
            ClusterSeed(8.9980, 38.7375, 0.006, 0.008, 16, -18f), // Sarbet compounds
            ClusterSeed(9.0215, 38.8015, 0.006, 0.009, 18, 8f),   // Megenagna
            ClusterSeed(9.0090, 38.7615, 0.005, 0.006, 14, -5f),  // Meskel fringe
            ClusterSeed(8.9915, 38.7565, 0.006, 0.008, 14, 10f)   // Gotera
        )
        buildList {
            for (c in clusters) {
                repeat(c.count) {
                    val lat = c.lat + (rng.nextDouble() - 0.5) * 2.0 * c.spreadLat
                    val lng = c.lng + (rng.nextDouble() - 0.5) * 2.0 * c.spreadLng
                    add(
                        BuildingFootprint(
                            lat = lat,
                            lng = lng,
                            widthDeg = (0.0010 + rng.nextDouble() * 0.0019).toFloat(),
                            heightDeg = (0.0007 + rng.nextDouble() * 0.0014).toFloat(),
                            angleDeg = c.angleDeg + ((rng.nextFloat() - 0.5f) * 18f),
                            isAccent = rng.nextFloat() > 0.62f
                        )
                    )
                }
            }
        }
    }

    val defaultRoamingCouriers = listOf(
        AddisRoamingCourier("rc1", "Dawit", DeliveryVehicleType.MOTORBIKE, 9.0062, 38.7740, 0f),
        AddisRoamingCourier("rc2", "Yared", DeliveryVehicleType.E_BIKE_SCOOTER, 9.0190, 38.7640, 1.3f),
        AddisRoamingCourier("rc3", "Henok", DeliveryVehicleType.BICYCLE, 8.9990, 38.7810, 2.5f),
        AddisRoamingCourier("rc4", "Binyam", DeliveryVehicleType.MOTORBIKE, 9.0275, 38.7575, 3.8f),
        AddisRoamingCourier("rc5", "Solomon", DeliveryVehicleType.CAR_VAN, 9.0155, 38.7955, 4.7f)
    )
}

class AddisProjection(
    private val centerLat: Double,
    private val centerLng: Double,
    private val zoom: Float,
    private val widthPx: Float,
    private val heightPx: Float
) {
    // Aspect-preserving scale: pixels per degree of latitude
    private val pxPerLatDeg: Float = (minOf(widthPx, heightPx) / 0.072f) * zoom

    fun toScreen(lat: Double, lng: Double): Offset {
        val dx = ((lng - centerLng).toFloat() * AddisGeoData.COS_LAT) * pxPerLatDeg
        val dy = ((centerLat - lat).toFloat()) * pxPerLatDeg
        return Offset(widthPx / 2f + dx, heightPx / 2f + dy)
    }

    fun metersPerPx(): Float {
        // 1 degree latitude ≈ 111,132 meters
        return 111132f / pxPerLatDeg
    }

    fun degToPx(deg: Float): Float = deg * pxPerLatDeg
}

@Composable
fun AddisCartographicMap(
    modifier: Modifier = Modifier,
    style: AddisMapStyle = AddisMapStyle.DAYLIGHT,
    showTraffic: Boolean = true,
    showRoamingCouriers: Boolean = true,
    stores: List<Store> = emptyList(),
    selectedStoreId: String? = null,
    onStoreClick: ((Store) -> Unit)? = null,
    onMapTap: (() -> Unit)? = null,
    routeOrigin: GeoCoordinate? = null,
    routeDest: GeoCoordinate? = null,
    courierProgress: Float = 0.5f,
    isDelivered: Boolean = false,
    vehicleType: DeliveryVehicleType = DeliveryVehicleType.MOTORBIKE,
    focusCoord: GeoCoordinate? = null,
    focusZoom: Float? = null,
    zoomDeltaTrigger: Pair<Int, Float> = 0 to 0f,
    recenterTrigger: Int = 0,
    scaleBarBottomPadding: Dp = 12.dp
) {
    val palette = remember(style) { paletteFor(style) }
    val textMeasurer = rememberTextMeasurer()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val defaultCenterLat = remember(routeOrigin, routeDest) {
        if (routeOrigin != null && routeDest != null) {
            (routeOrigin.lat + routeDest.lat) / 2.0
        } else {
            AddisGeoData.CENTER_LAT
        }
    }
    val defaultCenterLng = remember(routeOrigin, routeDest) {
        if (routeOrigin != null && routeDest != null) {
            (routeOrigin.lng + routeDest.lng) / 2.0
        } else {
            AddisGeoData.CENTER_LNG
        }
    }
    val defaultZoom = remember(routeOrigin, routeDest, stores.isNotEmpty()) {
        when {
            routeOrigin != null && routeDest != null -> 1.15f
            stores.isNotEmpty() -> 0.96f
            else -> 1.05f
        }
    }

    val centerLat = remember { Animatable(defaultCenterLat.toFloat()) }
    val centerLng = remember { Animatable(defaultCenterLng.toFloat()) }
    val zoom = remember { Animatable(defaultZoom) }

    // Smooth camera focus when store/target changes
    LaunchedEffect(focusCoord?.lat, focusCoord?.lng, focusZoom) {
        if (focusCoord != null) {
            launch { centerLat.animateTo(focusCoord.lat.toFloat(), spring(stiffness = Spring.StiffnessLow)) }
            launch { centerLng.animateTo(focusCoord.lng.toFloat(), spring(stiffness = Spring.StiffnessLow)) }
            if (focusZoom != null) {
                launch { zoom.animateTo(focusZoom.coerceIn(0.65f, 3.6f), spring(stiffness = Spring.StiffnessLow)) }
            }
        }
    }

    // Zoom button delta
    LaunchedEffect(zoomDeltaTrigger.first) {
        if (zoomDeltaTrigger.first > 0) {
            val target = (zoom.value * zoomDeltaTrigger.second).coerceIn(0.65f, 3.6f)
            zoom.animateTo(target, tween(260, easing = FastOutSlowInEasing))
        }
    }

    // Recenter trigger
    LaunchedEffect(recenterTrigger) {
        if (recenterTrigger > 0) {
            launch { centerLat.animateTo(defaultCenterLat.toFloat(), spring(stiffness = Spring.StiffnessMediumLow)) }
            launch { centerLng.animateTo(defaultCenterLng.toFloat(), spring(stiffness = Spring.StiffnessMediumLow)) }
            launch { zoom.animateTo(defaultZoom, spring(stiffness = Spring.StiffnessMediumLow)) }
        }
    }

    // Subtle radar pulse & courier roaming
    val infiniteTransition = rememberInfiniteTransition(label = "addis_map_anim")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    val roamPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "roam"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.land)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onMapTap?.invoke() },
                    onDoubleTap = {
                        coroutineScope.launch {
                            val next = if (zoom.value < 2.2f) (zoom.value * 1.45f).coerceAtMost(3.6f) else defaultZoom
                            zoom.animateTo(next, tween(280, easing = FastOutSlowInEasing))
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val currentZoom = zoom.value
                    val nextZoom = (currentZoom * gestureZoom).coerceIn(0.65f, 3.6f)
                    val pxPerLatDeg = (minOf(w, h) / 0.072f) * nextZoom
                    val dLat = (pan.y / pxPerLatDeg)
                    val dLng = -(pan.x / (pxPerLatDeg * AddisGeoData.COS_LAT))
                    coroutineScope.launch {
                        zoom.snapTo(nextZoom)
                        centerLat.snapTo((centerLat.value + dLat).coerceIn(8.972f, 9.055f))
                        centerLng.snapTo((centerLng.value + dLng).coerceIn(38.715f, 38.842f))
                    }
                }
            }
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val projection = AddisProjection(
            centerLat = centerLat.value.toDouble(),
            centerLng = centerLng.value.toDouble(),
            zoom = zoom.value,
            widthPx = widthPx,
            heightPx = heightPx
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val z = zoom.value

            // 1. Subtle radial land vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.land, palette.landSubtle),
                    center = Offset(size.width * 0.5f, size.height * 0.45f),
                    radius = size.maxDimension * 0.85f
                )
            )

            // 2. Greenbelts & parks
            drawSmoothPolygon(AddisGeoData.entotoRidge, projection, palette.forest)
            drawEntotoContours(projection, palette.contour)
            drawSmoothPolygon(AddisGeoData.gulleleGreen, projection, palette.park)
            drawSmoothPolygon(AddisGeoData.friendshipPark, projection, palette.park)
            drawSmoothPolygon(AddisGeoData.peacockPark, projection, palette.park)
            drawSmoothPolygon(AddisGeoData.auPark, projection, palette.park)

            // 3. Winding Rivers (Kebena & Little Akaki)
            val riverWidth = (7f * z).coerceIn(4f, 18f)
            drawCurvedPolyline(AddisGeoData.kebenaRiver, projection, palette.waterBank, riverWidth + 4f)
            drawCurvedPolyline(AddisGeoData.kebenaRiver, projection, palette.water, riverWidth)
            drawCurvedPolyline(AddisGeoData.littleAkakiRiver, projection, palette.waterBank, riverWidth * 0.85f + 3f)
            drawCurvedPolyline(AddisGeoData.littleAkakiRiver, projection, palette.water, riverWidth * 0.85f)

            // 4. Organic District Building Footprints
            AddisGeoData.buildingFootprints.forEach { b ->
                val center = projection.toScreen(b.lat, b.lng)
                if (center.x > -80f && center.x < size.width + 80f && center.y > -80f && center.y < size.height + 80f) {
                    val bw = projection.degToPx(b.widthDeg)
                    val bh = projection.degToPx(b.heightDeg)
                    if (bw > 2.5f && bh > 2.5f) {
                        rotate(degrees = b.angleDeg, pivot = center) {
                            drawRoundRect(
                                color = if (b.isAccent) palette.blockSecondary else palette.blockPrimary,
                                topLeft = Offset(center.x - bw / 2f, center.y - bh / 2f),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius((bw * 0.18f).coerceAtMost(6f))
                            )
                        }
                    }
                }
            }

            // 5. Road Hierarchy (Minor -> Major -> Highway)
            val minorW = (4.2f * z).coerceIn(2.5f, 11f)
            val majorW = (9.5f * z).coerceIn(6f, 22f)
            val hwyW = (11.5f * z).coerceIn(7f, 26f)

            AddisGeoData.minorRoads.forEach { road ->
                drawCurvedPolyline(road, projection, palette.roadMinorCasing, minorW + 2f)
            }
            AddisGeoData.minorRoads.forEach { road ->
                drawCurvedPolyline(road, projection, palette.roadMinor, minorW)
            }

            AddisGeoData.majorRoads.forEach { road ->
                drawCurvedPolyline(road, projection, palette.roadMajorCasing, majorW + 3.2f)
            }
            AddisGeoData.majorRoads.forEach { road ->
                drawCurvedPolyline(road, projection, palette.roadMajor, majorW)
            }

            AddisGeoData.highways.forEach { road ->
                drawCurvedPolyline(road, projection, palette.highwayCasing, hwyW + 3.6f)
            }
            AddisGeoData.highways.forEach { road ->
                drawCurvedPolyline(road, projection, palette.highway, hwyW)
            }

            // 6. Iconic Roundabouts & Meskel Square Grand Plaza
            AddisGeoData.roundabouts.forEach { (coord, radiusDeg, isOval) ->
                val center = projection.toScreen(coord.lat, coord.lng)
                val r = projection.degToPx(radiusDeg).coerceIn(6f, 36f)
                if (isOval) {
                    drawOval(
                        color = palette.plazaFill,
                        topLeft = Offset(center.x - r * 1.45f, center.y - r * 0.85f),
                        size = Size(r * 2.9f, r * 1.7f)
                    )
                    drawOval(
                        color = palette.plazaRing,
                        topLeft = Offset(center.x - r * 1.45f, center.y - r * 0.85f),
                        size = Size(r * 2.9f, r * 1.7f),
                        style = Stroke(width = 2.2f)
                    )
                } else {
                    drawCircle(color = palette.roadMajorCasing, radius = r + 2f, center = center)
                    drawCircle(color = palette.roadMajor, radius = r, center = center)
                    drawCircle(color = palette.park, radius = r * 0.45f, center = center)
                }
            }

            // 7. Live Traffic Overlay Ribbons
            if (showTraffic) {
                val trafficW = (3.4f * z).coerceIn(2.2f, 6.5f)
                AddisGeoData.trafficSegments.forEach { (start, end, severity) ->
                    val s = projection.toScreen(start.lat, start.lng)
                    val e = projection.toScreen(end.lat, end.lng)
                    val color = when (severity) {
                        0 -> Color(0xFF10B981).copy(alpha = 0.78f)
                        1 -> Color(0xFFF59E0B).copy(alpha = 0.82f)
                        else -> Color(0xFFEF4444).copy(alpha = 0.80f)
                    }
                    drawLine(color = color, start = s, end = e, strokeWidth = trafficW, cap = StrokeCap.Round)
                }
            }

            // 8. Soft Halo District Labels
            AddisGeoData.districtLabels.forEach { label ->
                if (z >= label.minZoom) {
                    val p = projection.toScreen(label.lat, label.lng)
                    if (p.x > 20f && p.x < size.width - 20f && p.y > 20f && p.y < size.height - 20f) {
                        val styleText = TextStyle(
                            color = if (label.isPrimary) palette.labelText else palette.streetText,
                            fontSize = if (label.isPrimary) (10.5f * z.coerceIn(0.9f, 1.25f)).sp else 9.5.sp,
                            fontWeight = if (label.isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                            letterSpacing = if (label.isPrimary) 0.1.sp else 0.sp
                        )
                        val measured = textMeasurer.measure(label.name, styleText)
                        val padH = if (label.isPrimary) 7f else 5f
                        val padV = 3f
                        val topLeft = Offset(p.x - measured.size.width / 2f, p.y + 10f)
                        drawRoundRect(
                            color = palette.labelBg,
                            topLeft = Offset(topLeft.x - padH, topLeft.y - padV),
                            size = Size(measured.size.width + padH * 2f, measured.size.height + padV * 2f),
                            cornerRadius = CornerRadius(10f, 10f)
                        )
                        drawText(measured, topLeft = topLeft)
                    }
                }
            }

            // 9. Roaming Live Fleet Couriers
            if (showRoamingCouriers) {
                AddisGeoData.defaultRoamingCouriers.forEach { courier ->
                    val ang = roamPhase + courier.angleOffset
                    val lat = courier.baseLat + sin(ang.toDouble()) * 0.0028
                    val lng = courier.baseLng + cos(ang.toDouble()) * 0.0036
                    val pos = projection.toScreen(lat, lng)
                    val heading = Math.toDegrees(atan2(-cos(ang.toDouble()), sin(ang.toDouble()))).toFloat()

                    // Soft amber glow
                    drawCircle(TerbYellow.copy(alpha = 0.22f), radius = 14f, center = pos)
                    drawCircle(Color(0xFF0F172A), radius = 9.5f, center = pos)
                    drawCircle(TerbYellow, radius = 8f, center = pos, style = Stroke(width = 2f))
                    rotate(degrees = heading, pivot = pos) {
                        val arrow = Path().apply {
                            moveTo(pos.x + 5.5f, pos.y)
                            lineTo(pos.x - 3.5f, pos.y - 3.5f)
                            lineTo(pos.x - 1.5f, pos.y)
                            lineTo(pos.x - 3.5f, pos.y + 3.5f)
                            close()
                        }
                        drawPath(arrow, color = Color.White)
                    }
                }
            }

            // 10. Center Customer Location Beacon (when not showing a delivery route)
            if (routeOrigin == null && routeDest == null) {
                val myPos = projection.toScreen(AddisGeoData.CENTER_LAT, AddisGeoData.CENTER_LNG)
                drawCircle(
                    color = TerbEmerald.copy(alpha = (1f - pulse) * 0.35f),
                    radius = 12f + pulse * 30f,
                    center = myPos
                )
                drawCircle(Color.White, radius = 9f, center = myPos)
                drawCircle(TerbEmerald, radius = 6f, center = myPos)
            }

            // 11. Active Delivery Route (Pickup -> Courier -> Dropoff)
            if (routeOrigin != null && routeDest != null) {
                val startPx = projection.toScreen(routeOrigin.lat, routeOrigin.lng)
                val destPx = projection.toScreen(routeDest.lat, routeDest.lng)
                val dx = destPx.x - startPx.x
                val dy = destPx.y - startPx.y
                val curveOffset = 0.22f
                val ctrl = Offset(
                    (startPx.x + destPx.x) / 2f - dy * curveOffset,
                    (startPx.y + destPx.y) / 2f + dx * curveOffset
                )

                val fullPath = Path().apply {
                    moveTo(startPx.x, startPx.y)
                    quadraticTo(ctrl.x, ctrl.y, destPx.x, destPx.y)
                }

                // Ambient casing + remaining dashed route
                drawPath(
                    path = fullPath,
                    color = palette.routeCasing.copy(alpha = 0.16f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = fullPath,
                    color = palette.routeMain.copy(alpha = 0.55f),
                    style = Stroke(
                        width = 6f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                )

                // Completed segment (solid emerald glow)
                val t = courierProgress.coerceIn(0f, 1f)
                val steps = 32
                val doneSteps = (steps * t).toInt().coerceAtLeast(1)
                val donePath = Path()
                for (i in 0..doneSteps) {
                    val u = (i.toFloat() / steps).coerceAtMost(t)
                    val inv = 1f - u
                    val px = inv * inv * startPx.x + 2 * inv * u * ctrl.x + u * u * destPx.x
                    val py = inv * inv * startPx.y + 2 * inv * u * ctrl.y + u * u * destPx.y
                    if (i == 0) donePath.moveTo(px, py) else donePath.lineTo(px, py)
                }
                drawPath(
                    path = donePath,
                    color = palette.routeDone,
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Pickup Origin Beacon
                drawCircle(Color.White, radius = 11f, center = startPx)
                drawCircle(TerbEmerald, radius = 8f, center = startPx)
                drawCircle(Color.White, radius = 3.2f, center = startPx)

                // Destination Dropoff Beacon + pulse
                drawCircle(
                    color = (if (isDelivered) TerbEmerald else TerbYellow).copy(alpha = (1f - pulse) * 0.48f),
                    radius = 12f + pulse * 28f,
                    center = destPx
                )
                drawCircle(Color.White, radius = 12f, center = destPx)
                drawCircle(Color(0xFF0F172A), radius = 9f, center = destPx)
                drawCircle(if (isDelivered) TerbEmerald else TerbYellow, radius = 4f, center = destPx)

                // Active Courier Heading Marker
                val invT = 1f - t
                val cx = invT * invT * startPx.x + 2 * invT * t * ctrl.x + t * t * destPx.x
                val cy = invT * invT * startPx.y + 2 * invT * t * ctrl.y + t * t * destPx.y
                val cPos = Offset(cx, cy)
                val tx = 2 * invT * (ctrl.x - startPx.x) + 2 * t * (destPx.x - ctrl.x)
                val ty = 2 * invT * (ctrl.y - startPx.y) + 2 * t * (destPx.y - ctrl.y)
                val headingDeg = Math.toDegrees(atan2(ty.toDouble(), tx.toDouble())).toFloat()

                drawCircle(TerbYellow.copy(alpha = 0.28f), radius = 24f, center = cPos)
                drawCircle(Color.White, radius = 16f, center = cPos)
                drawCircle(Color(0xFF0F172A), radius = 13f, center = cPos)
                drawCircle(TerbYellow, radius = 12f, center = cPos, style = Stroke(width = 2.5f))
                rotate(degrees = headingDeg, pivot = cPos) {
                    val arrow = Path().apply {
                        moveTo(cPos.x + 7.5f, cPos.y)
                        lineTo(cPos.x - 4.5f, cPos.y - 4.8f)
                        lineTo(cPos.x - 2f, cPos.y)
                        lineTo(cPos.x - 4.5f, cPos.y + 4.8f)
                        close()
                    }
                    drawPath(arrow, color = TerbYellow)
                }
            }
        }

        // 12. Crisp Compose Overlay Store Pins (48dp touch targets + animated selection!)
        stores.forEach { store ->
            val pos = projection.toScreen(store.coordinate.lat, store.coordinate.lng)
            if (pos.x >= -60f && pos.x <= widthPx + 60f && pos.y >= -60f && pos.y <= heightPx + 60f) {
                val isSelected = store.id == selectedStoreId
                val pinScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.16f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "pin_scale_${store.id}"
                )
                val halfSizePx = with(density) { 24.dp.toPx() }
                val pinOffsetY = with(density) { if (isSelected) 40.dp.toPx() else 28.dp.toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (pos.x - halfSizePx).roundToInt(),
                                y = (pos.y - pinOffsetY).roundToInt()
                            )
                        }
                        .scale(pinScale)
                        .clickable { onStoreClick?.invoke(store) }
                        .testTag("cartographic_pin_${store.id}"),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    BrandedStorePin(
                        store = store,
                        isSelected = isSelected,
                        pulseProgress = pulse
                    )
                }
            }
        }

        // 13. Subtle Cartographic Scale Bar (bottom-left)
        val scaleMetersRaw = projection.metersPerPx() * with(density) { 72.dp.toPx() }
        val niceMeters = when {
            scaleMetersRaw >= 2500 -> 2000
            scaleMetersRaw >= 1200 -> 1000
            scaleMetersRaw >= 600 -> 500
            else -> 250
        }
        val scaleLabel = if (niceMeters >= 1000) "${niceMeters / 1000} km" else "$niceMeters m"
        val scaleWidthDp = with(density) { (niceMeters / projection.metersPerPx()).toDp().coerceIn(36.dp, 92.dp) }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.labelBg,
            border = BorderStroke(0.5.dp, palette.roadMinorCasing),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = scaleBarBottomPadding)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(scaleWidthDp)
                        .height(3.dp)
                        .background(palette.labelText.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                )
                Text(
                    text = scaleLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.labelText
                )
            }
        }
    }
}

@Composable
private fun BrandedStorePin(
    store: Store,
    isSelected: Boolean,
    pulseProgress: Float
) {
    val accent = when (store.category) {
        StoreCategory.GROCERIES -> TerbEmerald
        StoreCategory.PHARMACY -> GoogleBlue
        StoreCategory.BAKERY -> Color(0xFF92400E)
        else -> TerbYellow
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (isSelected) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF0F172A),
                border = BorderStroke(1.dp, TerbYellow),
                shadowElevation = 6.dp,
                modifier = Modifier.padding(bottom = 3.dp)
            ) {
                Text(
                    text = "${store.neighborhood} • ${store.deliveryTimeMin}m",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size((28 + (pulseProgress * 20)).dp)
                        .background(
                            accent.copy(alpha = (1f - pulseProgress) * 0.42f),
                            CircleShape
                        )
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) Color(0xFF0F172A) else Color.White,
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 2.dp,
                        color = accent
                    ),
                    shadowElevation = if (isSelected) 8.dp else 4.dp,
                    modifier = Modifier.size(if (isSelected) 40.dp else 34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = store.bannerEmoji,
                            fontSize = if (isSelected) 19.sp else 16.sp
                        )
                    }
                }
                // Crisp anchor dot
                Box(
                    modifier = Modifier
                        .size(if (isSelected) 7.dp else 5.dp)
                        .background(accent, CircleShape)
                        .shadow(2.dp, CircleShape)
                )
            }
        }
    }
}

private fun DrawScope.drawSmoothPolygon(
    points: List<GeoCoordinate>,
    projection: AddisProjection,
    color: Color
) {
    if (points.size < 3) return
    val pts = points.map { projection.toScreen(it.lat, it.lng) }
    val path = Path().apply {
        val firstMid = Offset((pts.last().x + pts.first().x) / 2f, (pts.last().y + pts.first().y) / 2f)
        moveTo(firstMid.x, firstMid.y)
        for (i in pts.indices) {
            val cur = pts[i]
            val next = pts[(i + 1) % pts.size]
            val mid = Offset((cur.x + next.x) / 2f, (cur.y + next.y) / 2f)
            quadraticTo(cur.x, cur.y, mid.x, mid.y)
        }
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawCurvedPolyline(
    points: List<GeoCoordinate>,
    projection: AddisProjection,
    color: Color,
    strokeWidth: Float
) {
    if (points.size < 2) return
    val pts = points.map { projection.toScreen(it.lat, it.lng) }
    val path = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        if (pts.size == 2) {
            lineTo(pts.last().x, pts.last().y)
        } else {
            for (i in 1 until pts.size - 1) {
                val cur = pts[i]
                val next = pts[i + 1]
                val mid = Offset((cur.x + next.x) / 2f, (cur.y + next.y) / 2f)
                quadraticTo(cur.x, cur.y, mid.x, mid.y)
            }
            lineTo(pts.last().x, pts.last().y)
        }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawEntotoContours(
    projection: AddisProjection,
    color: Color
) {
    val lines = listOf(
        listOf(GeoCoordinate(9.0425, 38.7120), GeoCoordinate(9.0470, 38.7520), GeoCoordinate(9.0445, 38.7950), GeoCoordinate(9.0405, 38.8220)),
        listOf(GeoCoordinate(9.0470, 38.7180), GeoCoordinate(9.0515, 38.7560), GeoCoordinate(9.0505, 38.7920), GeoCoordinate(9.0455, 38.8180))
    )
    withTransform({}) {
        lines.forEach { contour ->
            drawCurvedPolyline(contour, projection, color, strokeWidth = 1.6f)
        }
    }
}
