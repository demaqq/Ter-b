package com.example

import com.example.model.AppConfig
import com.example.model.Cart
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.Order
import com.example.model.OrderLine
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.PaymentMethod
import com.example.model.TerbStrings
import com.example.ui.components.displayName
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

    @Test fun serviceAreaIsTheBoxTheRulesAccept() {
        assertTrue(Geo.inServiceArea(GeoCoordinate(9.0125, 38.7695)))
        assertTrue(Geo.inServiceArea(GeoCoordinate(14.9, 47.9)))
        listOf(GeoCoordinate(51.5, -0.12), GeoCoordinate(3.0, 38.0), GeoCoordinate(9.0, 48.0), GeoCoordinate(0.0, 0.0)).forEach {
            assertTrue("$it", !Geo.inServiceArea(it))
        }
    }

    @Test fun emptyCart() = assertTrue(Cart().isEmpty && Cart().subtotal == 0)

    @Test fun parcelsSkipThePreparingStepOnTheTrackingScreen() {
        val p = GeoCoordinate(9.0, 38.75)
        val order = Order(
            id = "o1", orderNo = "PKG-1", isParcel = false, customerId = "c", customerName = "N", subtotal = 0, deliveryFee = 0, tip = 0, total = 0,
            vehicle = DeliveryVehicleType.MOTORBIKE, payment = PaymentMethod.CASH, origin = p, originAddress = "A", destination = p, destinationAddress = "B", createdAt = 0
        )
        assertEquals(listOf(0, 1, 2, 3, 4), order.trackingSteps.map { it.step })
        assertEquals(listOf(OrderStatus.PLACED, OrderStatus.PICKED_UP, OrderStatus.ON_THE_WAY, OrderStatus.ARRIVED), order.copy(isParcel = true).trackingSteps)
    }

    @Test fun orderLinesShowTheAmharicNameInFidelLanguages() {
        val line = OrderLine("Shiro", "ሽሮ", 120, 1, "", "m1")
        assertEquals("ሽሮ", line.displayName(Language.AMHARIC)); assertEquals("ሽሮ", line.displayName(Language.TIGRINYA))
        assertEquals("Shiro", line.displayName(Language.ENGLISH)); assertEquals("Shiro", line.displayName(Language.OROMO))
        assertEquals("Shiro", line.copy(amharicName = "").displayName(Language.AMHARIC))
    }
}
