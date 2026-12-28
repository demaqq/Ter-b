package com.example

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.BackendException
import com.example.data.FirebaseBackend
import com.example.data.NewOrder
import com.example.model.Cart
import com.example.model.CartLine
import com.example.model.ChatChannel
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.Order
import com.example.model.OrderContact
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.PaymentMethod
import com.example.model.Store
import com.example.model.UserProfile
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * The live backend with three signed-in people, against the Firebase emulators and the real rules.
 *   firebase emulators:start --only auth,firestore --project demo-terb
 *   ./gradlew :app:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class FirebaseBackendTest {
    private val run = UUID.randomUUID().toString().take(8)
    private val storeId = "shop_$run"

    private inner class Person(role: String) {
        val email = "$role-$run@example.com"
        private val app = FirebaseApp.initializeApp(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FirebaseOptions.Builder().setApplicationId("1:1:android:1").setApiKey("fake").setProjectId("demo-terb").build(), "$role-$run"
        )
        private val auth = FirebaseAuth.getInstance(app).apply { useEmulator(HOST, 9099) }
        private val db = FirebaseFirestore.getInstance(app).apply { useEmulator(HOST, 8080) }
        val backend = FirebaseBackend(auth, db)
        val uid get() = backend.user.value!!.uid
        suspend fun join(name: String, phone: String) = apply { backend.signUp(email, "password1"); backend.saveProfile(uid, UserProfile(name, phone)) }
    }

    /** Writes as the project owner, like the Firebase console does. */
    private fun console(path: String, fields: String, mask: String = "") {
        val c = URL("http://$HOST:8080/v1/projects/demo-terb/databases/(default)/documents/$path$mask").openConnection() as HttpURLConnection
        c.requestMethod = "PATCH"; c.doOutput = true
        c.setRequestProperty("Authorization", "Bearer owner"); c.setRequestProperty("Content-Type", "application/json")
        c.outputStream.use { it.write("""{"fields":{$fields}}""".toByteArray()) }
        check(c.responseCode == 200) { "${c.responseCode} ${c.errorStream?.bufferedReader()?.readText()}" }
    }

    private suspend fun <T> Flow<T>.until(what: String, ok: (T) -> Boolean): T =
        try { withTimeout(30_000) { first { ok(it) } } } catch (e: Exception) { throw AssertionError("Timed out: $what", e) }

    private suspend fun refused(key: String, block: suspend () -> Unit) {
        try { block() } catch (e: BackendException) { assertEquals(key, e.key); return }
        fail("Should be refused with $key")
    }

    @Test fun wholeServiceWithThreePeople() = runBlocking {
        val customer = Person("customer").join("Customer", "+251911000001")
        val shop = Person("shop").join("Shop", "+251911000002")
        val rider = Person("rider").join("Rider", "+251911000003")
        console("config/app", """"acceptingOrders":{"booleanValue":true},
            "vehicleFees":{"mapValue":{"fields":{"motorbike":{"integerValue":"50"}}}},"parcelPrices":{"mapValue":{"fields":{"pkg_doc":{"integerValue":"70"}}}}""")
        // Typed by hand in the console: whole-number latitude, and dishes with only the needed fields.
        fun shopDoc(owners: String) = """"name":{"stringValue":"Hand-made shop"},"category":{"stringValue":"food_restaurants"},"address":{"stringValue":"Bole"},
            "neighborhood":{"stringValue":"Bole"},"lat":{"integerValue":"9"},"lng":{"doubleValue":38.78},"isOpen":{"booleanValue":true},"published":{"booleanValue":true},
            "ownerIds":{"arrayValue":{"values":[$owners]}},"menu":{"mapValue":{"fields":{"a":{"mapValue":{"fields":{
            "name":{"stringValue":"Shiro"},"price":{"integerValue":"200"},"available":{"booleanValue":true}}}}}}}"""
        console("stores/$storeId", shopDoc(""))

        suspend fun store(ok: (Store) -> Boolean = { true }): Store =
            customer.backend.stores.until("store") { l -> l.any { it.id == storeId && ok(it) } }.first { it.id == storeId }
        assertFalse("a shop without an owner is shown as closed", store().isOpen)
        console("stores/$storeId", shopDoc("""{"stringValue":"${shop.uid}"}"""))
        val open = store { it.isOpen }
        val config = customer.backend.config.first { it.acceptingOrders }

        fun orderFrom(s: Store) = NewOrder.FromStore(
            s, Cart(s.id, listOf(CartLine(s.menuItems.first(), 2, "Hot"))), "Customer", DeliveryVehicleType.MOTORBIKE, PaymentMethod.CASH, 20,
            GeoCoordinate(9.01, 38.76), "House 4", OrderContact("+251911000001", "", "Blue gate")
        )
        val id = customer.backend.placeOrder(customer.uid, orderFrom(open), config)
        suspend fun seen(p: Person, source: Flow<List<Order>>, what: String, ok: (Order) -> Boolean) = source.until(what) { l -> l.any { it.id == id && ok(it) } }.first { it.id == id }
        val placed = seen(customer, customer.backend.customerOrders(customer.uid), "placed") { it.status == OrderStatus.PLACED }
        assertEquals(470, placed.total); assertEquals("Shiro", placed.lines.single().name)

        // Shop: sees it, changes a price, and the old price is no longer accepted.
        seen(shop, shop.backend.storeOrders(shop.uid), "shop sees order") { true }
        assertEquals("Blue gate", shop.backend.contact(id).until("contact") { it != null }!!.instructions)
        shop.backend.saveMenuItem(storeId, open.menuItems.first().copy(price = 250))
        refused("err_order_changed") { customer.backend.placeOrder(customer.uid, orderFrom(open), config) }
        val second = customer.backend.placeOrder(customer.uid, orderFrom(store { it.menuItems.first().price == 250 }.copy()), config)
        customer.backend.cancelOrder(second, "Changed my mind")
        refused("err_order_changed") { customer.backend.cancelOrder(second, "again") }
        shop.backend.acceptOrder(id)

        // Courier: cannot approve themselves, then works after the console approves.
        rider.backend.saveDriver(rider.uid, DriverProfile("Rider", "+251911000003", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole", approved = true))
        assertFalse(rider.backend.driver(rider.uid).until("driver") { it != null }!!.approved)
        console("drivers/${rider.uid}", """"approved":{"booleanValue":true}""", "?updateMask.fieldPaths=approved")
        val driver = rider.backend.driver(rider.uid).until("approved") { it?.approved == true }!!
        rider.backend.setDriverOnline(rider.uid, true)
        seen(rider, rider.backend.openJobs(), "open job") { it.awaitingCourier }
        rider.backend.claimOrder(id, rider.uid, driver)
        seen(customer, customer.backend.customerOrders(customer.uid), "courier shown") { it.courierName == "Rider" }
        rider.backend.releaseOrder(id); rider.backend.claimOrder(id, rider.uid, driver)
        shop.backend.markReady(id)

        customer.backend.sendMessage(id, ChatChannel.COURIER, customer.uid, "Hello")
        assertEquals("Hello", rider.backend.messages(id, ChatChannel.COURIER).until("chat") { it.isNotEmpty() }.single().text)

        rider.backend.advanceOrder(id, OrderStatus.PICKED_UP); rider.backend.advanceOrder(id, OrderStatus.ON_THE_WAY)
        rider.backend.updateCourierLocation(id, GeoCoordinate(9.005, 38.77))
        seen(customer, customer.backend.customerOrders(customer.uid), "live location") { it.courierLocation == GeoCoordinate(9.005, 38.77) }
        assertNull("the courier cannot read the code", rider.backend.pin(id).first())
        val pin = customer.backend.pin(id).until("pin") { it != null }!!
        refused("err_wrong_pin") { rider.backend.deliverOrder(id, if (pin == "0000") "1111" else "0000") }
        rider.backend.deliverOrder(id, pin)
        val done = seen(customer, customer.backend.customerOrders(customer.uid), "delivered") { it.status == OrderStatus.ARRIVED }
        assertTrue(done.deliveredAt != null)
        refused("err_order_changed") { rider.backend.updateCourierLocation(id, GeoCoordinate(9.0, 38.7)) }
        customer.backend.rateOrder(id, 5)

        val parcel = customer.backend.placeOrder(customer.uid, NewOrder.Parcel(
            PackageType.DOCUMENT, GeoCoordinate(9.02, 38.8), "Megenagna", "Customer", DeliveryVehicleType.MOTORBIKE, PaymentMethod.TELEBIRR,
            GeoCoordinate(9.0, 38.78), "Bole", OrderContact("+251911000001", "+251911000009", "")
        ), config)
        assertEquals(120, rider.backend.openJobs().until("parcel job") { l -> l.any { it.id == parcel } }.first { it.id == parcel }.total)

        refused("err_bad_login") { customer.backend.deleteAccount("wrong-password") }
        customer.backend.deleteAccount("password1"); assertNull(customer.backend.user.value)
        refused("err_bad_login") { customer.backend.signIn(customer.email, "password1") }
        refused("err_email_used") { shop.backend.signUp(rider.email, "password1") }
    }

    private companion object { const val HOST = "10.0.2.2" }
}
