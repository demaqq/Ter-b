package com.example.util

import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import java.security.SecureRandom
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object EthiopianPhone {
    /** Accepts 09…, 07…, 9…, 2519… and +2519… with spaces or dashes. Returns +251XXXXXXXXX or null. */
    fun normalize(raw: String): String? {
        val digits = raw.trim().removePrefix("+").filterNot { it == ' ' || it == '-' }
        if (digits.isEmpty() || !digits.all { it in '0'..'9' }) return null
        val local = when {
            digits.startsWith("251") -> digits.drop(3)
            digits.startsWith("0") -> digits.drop(1)
            else -> digits
        }
        return if (local.length == 9 && (local[0] == '9' || local[0] == '7')) "+251$local" else null
    }
}

object Geo {
    fun distanceKm(a: GeoCoordinate, b: GeoCoordinate): Double {
        val r = PI / 180
        val h = sin((b.lat - a.lat) * r / 2).pow(2) +
            cos(a.lat * r) * cos(b.lat * r) * sin((b.lng - a.lng) * r / 2).pow(2)
        return 2 * 6371.0 * asin(sqrt(h))
    }

    /** Straight-line distance stretched by 40% for real roads, rounded up to 5 minutes. An estimate, not a promise. */
    fun rideMinutes(from: GeoCoordinate, to: GeoCoordinate, vehicle: DeliveryVehicleType): Int {
        val minutes = distanceKm(from, to) * 1.4 / vehicle.speedKmh * 60 + 5
        return (ceil(minutes / 5) * 5).toInt()
    }

    /** The same box the database rules accept for a drop-off, a parcel pickup and a courier position. */
    fun inServiceArea(p: GeoCoordinate) = p.lat > 3 && p.lat < 15 && p.lng > 32 && p.lng < 48
}

object Codes {
    private val random = SecureRandom()
    // No 0/O or 1/I, so a number can be read out over the phone.
    private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"

    fun orderNo(prefix: String) = prefix + "-" + (1..6).map { ALPHABET[random.nextInt(ALPHABET.length)] }.joinToString("")
    fun pin() = random.nextInt(10_000).toString().padStart(4, '0')
}
