package com.example.model

data class GeoCoordinate(val lat: Double, val lng: Double)

data class MapLandmark(
    val id: String,
    val name: String,
    val amharicName: String,
    val coordinate: GeoCoordinate,
    val emoji: String
)

/** Well-known points customers can pick as an area when they do not want to share their location. */
object AddisLandmarks {
    val all = listOf(
        MapLandmark("lm_meskel", "Meskel Square", "መስቀል አደባባይ", GeoCoordinate(9.0105, 38.7618), "🏛️"),
        MapLandmark("lm_bole", "Bole Medhanialem", "ቦሌ መድኃኔዓለም", GeoCoordinate(8.9952, 38.7884), "⛪"),
        MapLandmark("lm_kazanchis", "Kazanchis", "ካዛንቺስ", GeoCoordinate(9.0195, 38.7725), "🏢"),
        MapLandmark("lm_piassa", "Piassa", "ፒያሳ", GeoCoordinate(9.0350, 38.7520), "🕰️"),
        MapLandmark("lm_mexico", "Mexico Square", "ሜክሲኮ አደባባይ", GeoCoordinate(9.0080, 38.7450), "🚕"),
        MapLandmark("lm_sarbet", "Sarbet", "ሳርቤት", GeoCoordinate(8.9980, 38.7360), "🌐"),
        MapLandmark("lm_megenagna", "Megenagna", "መገናኛ", GeoCoordinate(9.0220, 38.8020), "🚏"),
        MapLandmark("lm_cmc", "CMC Michael", "ሲኤምሲ ሚካኤል", GeoCoordinate(9.0250, 38.8450), "🏘️"),
        MapLandmark("lm_22", "22 Mazoria", "22 ማዞሪያ", GeoCoordinate(9.0145, 38.7870), "🛍️")
    )
}
