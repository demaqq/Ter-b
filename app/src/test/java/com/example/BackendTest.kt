package com.example

import com.example.data.BackendException
import com.example.data.DemoBackend
import com.example.data.MAX_PIN_TRIES
import com.example.data.NewOrder
import com.example.data.OrderMapper
import com.example.data.Prefs
import com.example.data.SampleCatalog
import com.example.data.SavedCart
import com.example.data.SavedLine
import com.example.data.retryKey
import com.example.model.AppConfig
import com.example.model.Cart
import com.example.model.CartLine
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.OrderContact
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.PaymentMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class BackendTest {
    private val catalog = SampleCatalog.parse(File("src/main/assets/sample_catalog.json").readText())
    private val config = AppConfig()
    private val kitchen = catalog.first { it.id == "sample_kitchen" }
    private val contact = OrderContact("+251911000001", "", "Blue gate")
    private val storeOrder = NewOrder.FromStore(
        kitchen.copy(ownerIds = listOf("shop")), Cart(kitchen.id, listOf(CartLine(kitchen.menuItems[0], 2, "No onion"), CartLine(kitchen.menuItems[3], 1))),
        "Test Customer", DeliveryVehicleType.MOTORBIKE, PaymentMethod.CASH, 20, GeoCoordinate(9.0105, 38.7618), "House 4, Meskel", contact
    )
    private val parcel = NewOrder.Parcel(
        PackageType.DOCUMENT, GeoCoordinate(9.022, 38.802), "Megenagna", "Test Customer", DeliveryVehicleType.BICYCLE, PaymentMethod.TELEBIRR,
        GeoCoordinate(8.9952, 38.7884), "Bole", contact.copy(receiverPhone = "+251911000002")
    )

    @Test fun aRetryMatchesTheCustomersChoicesNotTheWholeLiveShop() {
        val shopChangedMeanwhile = storeOrder.copy(store = storeOrder.store.copy(prepMinutes = storeOrder.store.prepMinutes + 10, tags = listOf("new")))
        assertEquals("same order, so the same document", storeOrder.retryKey(), shopChangedMeanwhile.retryKey())
        assertNotEquals(storeOrder.retryKey(), storeOrder.copy(tip = 50).retryKey())
        assertNotEquals(storeOrder.retryKey(), storeOrder.copy(cart = storeOrder.cart.copy(lines = storeOrder.cart.lines.take(1))).retryKey())
        assertEquals(parcel.retryKey(), parcel.copy().retryKey()); assertNotEquals(parcel.retryKey(), parcel.copy(originAddress = "Piassa").retryKey())
    }

    @Test fun sampleShopsAreComplete() {
        assertEquals(6, catalog.size)
        catalog.forEach { s ->
            assertTrue(s.name.startsWith("Sample")); assertTrue(s.coordinate.lat in 8.8..9.2 && s.coordinate.lng in 38.6..39.0)
            assertTrue(s.menuItems.isNotEmpty()); s.menuItems.forEach { assertTrue(it.price > 0 && it.amharicName.isNotBlank()) }
        }
    }

    /** firebase/test replays this file against the security rules, so app and rules cannot drift apart. */
    @Test fun ordersMatchTheFixtureUsedByTheRuleTests() {
        val actual = JSONObject().put("store", JSONObject(OrderMapper.toMap("cust", "TRB-TEST01", storeOrder, config, "NOW")))
            .put("parcel", JSONObject(OrderMapper.toMap("cust", "PKG-TEST01", parcel, config, "NOW")))
            .put("contact", JSONObject(OrderMapper.contactToMap(storeOrder))).put("parcelContact", JSONObject(OrderMapper.contactToMap(parcel)))
        val file = File("../firebase/test/fixtures/app-orders.json")
        if (System.getenv("UPDATE_FIXTURES") != null) file.writeText(actual.toString(1) + "\n")
        assertTrue("Run the test once with UPDATE_FIXTURES=1, then the rule tests", canonical(JSONObject(file.readText())) == canonical(JSONObject(actual.toString())))
    }

    @Test fun orderUsesTheShopsOwnValuesAndNoticesPriceChanges() {
        val order = OrderMapper.toMap("cust", "TRB-1", storeOrder, config, 5L)
        fun live(price: Int, available: Boolean = true) = mapOf("name" to "New name", "lat" to 9L, "lng" to 38.78, "address" to "A", "ownerIds" to listOf("o"),
            "menu" to mapOf("m01" to mapOf("name" to "K", "price" to price.toLong(), "available" to available), "m04" to mapOf("name" to "F", "price" to 320L, "available" to true)))
        val out = OrderMapper.withLiveStore(order, live(480), storeOrder.cart)
        assertEquals(live(480)["menu"], out["menu"]); assertEquals("New name", out["storeName"]); assertEquals(9L, out["originLat"])
        listOf(live(500), live(480, available = false), emptyMap()).forEach {
            try { OrderMapper.withLiveStore(order, it, storeOrder.cart); fail("should stop") } catch (e: BackendException) { assertEquals("err_order_changed", e.key) }
        }
    }

    @Test fun orderSurvivesTheRoundTrip() {
        val o = OrderMapper.fromMap("id1", OrderMapper.toMap("cust", "TRB-1", storeOrder, config, 5L)) { it as? Long }
        assertEquals(480 * 2 + 320, o.subtotal); assertEquals(50, o.deliveryFee); assertEquals(1350, o.total); assertEquals(5L, o.createdAt)
        assertEquals(listOf(2, 1), o.lines.map { it.quantity }); assertEquals("No onion", o.lines[0].note); assertFalse(o.hasCourier)
        val p = OrderMapper.fromMap("id2", OrderMapper.toMap("cust", "PKG-1", parcel, config, 5L)) { it as? Long }
        assertTrue(p.isParcel && p.awaitingCourier); assertEquals(100, p.total)
    }

    @Test fun damagedDocumentsDoNotCrashTheApp() {
        OrderMapper.fromMap("x", mapOf("lines" to "oops", "menu" to 3, "total" to "abc", "status" to 7)) { null }
        assertEquals(null, OrderMapper.storeFromMap("x", mapOf("name" to "No coordinates")))
    }

    @Test fun demoFollowsTheSameStepsAsTheRules() = runTest {
        val b = DemoBackend(catalog)
        val driver = DriverProfile("Rider", "+251911000003", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole", approved = true, online = true)
        val id = b.placeOrder("demo", storeOrder, config)
        suspend fun order() = b.customerOrders("demo").first().first { it.id == id }
        suspend fun refused(key: String = "err_order_changed", block: suspend () -> Unit) =
            try { block(); fail("should be refused") } catch (e: BackendException) { assertEquals(key, e.key) }
        refused { b.claimOrder(id, "demo", driver) }
        b.acceptOrder(id); refused { b.acceptOrder(id) }
        b.claimOrder(id, "demo", driver); refused { b.claimOrder(id, "other", driver) }; refused { b.cancelOrder(id, "late") }
        refused { b.advanceOrder(id, OrderStatus.ON_THE_WAY) }
        b.advanceOrder(id, OrderStatus.PICKED_UP); refused { b.releaseOrder(id) }
        b.advanceOrder(id, OrderStatus.ON_THE_WAY)
        val pin = b.pin(id).first()!!
        refused("err_wrong_pin") { b.deliverOrder(id, if (pin == "0000") "1111" else "0000") }
        b.deliverOrder(id, pin); assertEquals(OrderStatus.ARRIVED, order().status)
        b.rateOrder(id, 5); refused { b.rateOrder(id, 1) }
    }

    @Test fun deliveryCodeLocksAfterFiveWrongGuesses() = runTest {
        val b = DemoBackend(catalog)
        val driver = DriverProfile("Rider", "+251911000003", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole", approved = true, online = true)
        val id = b.placeOrder("demo", storeOrder, config)
        b.acceptOrder(id); b.claimOrder(id, "demo", driver)
        b.advanceOrder(id, OrderStatus.PICKED_UP); b.advanceOrder(id, OrderStatus.ON_THE_WAY)
        val pin = b.pin(id).first()!!
        val wrong = if (pin == "0000") "1111" else "0000"
        suspend fun refusedWith(code: String): String = try { b.deliverOrder(id, code); "" } catch (e: BackendException) { e.key }
        repeat(MAX_PIN_TRIES) { assertEquals("err_wrong_pin", refusedWith(wrong)) }
        assertEquals("the right code no longer works after five wrong ones", "err_too_many_tries", refusedWith(pin))
    }

    @Test fun cartIsRemembered() {
        val store = FakePreferences()
        Prefs(store).cart = SavedCart("s", listOf(SavedLine("m1", 3, "note")))
        assertEquals(SavedCart("s", listOf(SavedLine("m1", 3, "note"))), Prefs(store).cart)
    }

    private fun canonical(v: Any?): Any? = when (v) {
        is JSONObject -> v.keys().asSequence().associateWith { canonical(v.get(it)) }
        is JSONArray -> (0 until v.length()).map { canonical(v.get(it)) }
        else -> v.toString()
    }
}
