package com.example.model

data class GeoCoordinate(
    val lat: Double,
    val lng: Double
)

data class MapLandmark(
    val id: String,
    val name: String,
    val amharicName: String,
    val coordinate: GeoCoordinate,
    val landmarkType: String,
    val iconEmoji: String
)

data class LiveDeliveryRoute(
    val orderId: String,
    val originName: String,
    val originCoord: GeoCoordinate,
    val destinationName: String,
    val destinationCoord: GeoCoordinate,
    val waypoints: List<GeoCoordinate>,
    var currentProgress: Float = 0.0f, // 0.0 to 1.0
    val etaMinutes: Int = 15
)
