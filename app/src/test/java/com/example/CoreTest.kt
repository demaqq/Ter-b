package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.example.model.AppConfig
import com.example.model.Cart
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.TerbStrings
import com.example.ui.components.placeLabel
import com.example.util.Codes
import com.example.util.EthiopianPhone
import com.example.util.Geo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    @Test fun phoneNumbersAreNormalised() {
        listOf("0911234567", "911 234 567", "+251911234567", "251-911-234-567", " 0911 23 45 67 ").forEach {
            assertEquals(it, "+251911234567", EthiopianPhone.normalize(it))
        }
        assertEquals("+251712345678", EthiopianPhone.normalize("0712345678"))
        listOf("", "0111234567", "091123456", "09112345678", "+14155550123", "09112345ab").forEach { assertNull(it, EthiopianPhone.normalize(it)) }
    }

    @Test fun feesComeFromConfig() {
        val c = AppConfig(vehicleFees = mapOf("motorbike" to 60), parcelPrices = mapOf("pkg_doc" to 80))
        assertEquals(60, c.fee(DeliveryVehicleType.MOTORBIKE))
        assertEquals(140, c.parcelFee(DeliveryVehicleType.MOTORBIKE, PackageType.DOCUMENT))
    }

    @Test fun rideTimeGrowsWithDistanceAndSlowerVehicles() {
        val bole = GeoCoordinate(8.9952, 38.7884); val piassa = GeoCoordinate(9.0350, 38.7520)
        assertEquals(5.96, Geo.distanceKm(bole, piassa), 0.05)
        assertTrue(Geo.rideMinutes(bole, piassa, DeliveryVehicleType.BICYCLE) > Geo.rideMinutes(bole, piassa, DeliveryVehicleType.MOTORBIKE))
        assertEquals(5, Geo.rideMinutes(bole, bole, DeliveryVehicleType.MOTORBIKE))
    }

    @Test fun codesHaveTheFormatTheRulesExpect() {
        repeat(200) { assertTrue(Codes.pin().matches(Regex("[0-9]{4}"))) }
        assertEquals(500, (1..500).map { Codes.orderNo("TRB") }.toSet().size)
    }

    @Test fun everyTextExistsInEnglishAndAmharicWithTheSamePlaceholders() {
        val slot = Regex("""\{\d}""")
        TerbStrings.keys.forEach { k ->
            val en = TerbStrings.raw(k, Language.ENGLISH)
            assertTrue("English missing: $k", en.isNotBlank())
            assertTrue("Amharic missing: $k", TerbStrings.raw(k, Language.AMHARIC).isNotBlank())
            Language.entries.map { TerbStrings.raw(k, it) }.filter { it.isNotEmpty() }.forEach {
                assertEquals(k, slot.findAll(en).map { m -> m.value }.toSet(), slot.findAll(it).map { m -> m.value }.toSet())
            }
        }
        OrderStatus.entries.forEach { assertTrue("status_${it.key}" in TerbStrings.keys) }
        assertEquals("About 20 min", TerbStrings.get("about_min", Language.ENGLISH, 20))
    }

    @Test fun mapNamesStayClearOfPinsAndOnScreen() {
        val canvas = Size(720f, 1200f); val name = Size(120f, 30f); val at = Offset(300f, 300f)
        val pin = Rect(262f, 222f, 338f, 308f)
        val below = placeLabel(at, name, canvas, listOf(pin), 10f, 78f)!!
        assertTrue(below.top >= pin.bottom)
        val above = placeLabel(at, name, canvas, listOf(pin, below), 10f, 78f)!!
        assertTrue(above.bottom <= pin.top)
        assertTrue(placeLabel(Offset(710f, 300f), name, canvas, emptyList(), 10f, 78f)!!.right <= canvas.width)
        assertNull(placeLabel(at, name, canvas, listOf(Rect(0f, 0f, 720f, 1200f)), 10f, 78f))
    }

    @Test fun emptyCart() = assertTrue(Cart().isEmpty && Cart().subtotal == 0)
}
