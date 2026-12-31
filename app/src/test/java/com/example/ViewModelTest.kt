package com.example

import android.app.Application
import com.example.data.AppBackendProbe
import com.example.data.DemoBackend
import com.example.data.Prefs
import com.example.data.SampleCatalog
import com.example.data.SavedCart
import com.example.data.SavedLine
import com.example.model.ChatChannel
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.TerbViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/** Walks through the service as customer, shop and courier. */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {
    private val catalog = SampleCatalog.parse(File("src/main/assets/sample_catalog.json").readText())
    private val backend = AppBackendProbe(DemoBackend(catalog))
    private val prefs = Prefs(FakePreferences()).apply { language = Language.ENGLISH }
    private val device = FakeDevice()
    private val dispatcher = StandardTestDispatcher()
    private lateinit var vm: TerbViewModel

    @Before fun setUp() { Dispatchers.setMain(dispatcher); vm = TerbViewModel(Application(), backend, prefs, FakeAddresses(), device) }
    @After fun tearDown() = Dispatchers.resetMain()

    private fun go(block: suspend TestScope.() -> Unit) = runTest(dispatcher) { advanceUntilIdle(); block() }
    private fun TestScope.act(block: TerbViewModel.() -> Unit) { vm.block(); advanceUntilIdle() }
    private val screen get() = vm.stack.value.last()
    private val order: Order get() = vm.customerOrders.value.first()
    private fun store(id: String) = vm.stores.value!!.first { it.id == id }
    private fun item(s: String, i: String) = store(s).menuItems.first { it.id == i }

    private fun TestScope.signUp() = act { signUp("test@example.com", "password1", "Test User", "0911 234 567") }
    private fun TestScope.address(name: String = "Home", lat: Double = 9.0195) = act { addAddress(name, "House 402", "Kazanchis", GeoCoordinate(lat, 38.7725)) }
    private fun TestScope.placeKitchenOrder() {
        signUp(); address()
        act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m01")) }
        act { placeOrder() }
    }

    @Test fun guestIsSentToSignInAndKeepsTheCart() = go {
        act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m01")); navigateTo(AppScreen.CART_CHECKOUT) }
        act { placeOrder() }
        assertEquals(AppScreen.AUTH, screen); assertEquals(480, vm.cart.value.subtotal)
        signUp(); assertEquals("+251911234567", vm.profile.value?.phone)
        act { placeOrder() }; assertEquals("err_no_address", vm.message.value); assertTrue(vm.customerOrders.value.isEmpty())
    }

    @Test fun doubleTapCreatesOneOrderWithTheShownTotal() = go {
        signUp(); address()
        act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m01")); setTip(20); setVehicle(DeliveryVehicleType.BICYCLE) }
        act { placeOrder(); placeOrder() }
        assertEquals(1, vm.customerOrders.value.size); assertEquals(480 + 30 + 20, order.total)
        assertTrue(vm.cart.value.isEmpty); assertEquals(AppScreen.LIVE_TRACKING, screen); assertEquals(order.id, vm.trackedOrder.value?.id)
    }

    @Test fun failedOrderKeepsTheCartAndSaysWhy() = go {
        signUp(); address(); backend.offline = true
        act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m01")) }
        act { placeOrder() }
        assertEquals("err_network", vm.message.value); assertEquals(480, vm.cart.value.subtotal); assertFalse(vm.busy.value)
        backend.offline = false; act { placeOrder() }; assertEquals(1, vm.customerOrders.value.size)
    }

    @Test fun oneShopPerCart() = go {
        act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m01")); addToCart(store("sample_burger"), item("sample_burger", "m01")) }
        assertNotNull(vm.cartConflict.value); act { answerCartConflict(false) }; assertEquals("sample_kitchen", vm.cart.value.storeId)
        act { addToCart(store("sample_burger"), item("sample_burger", "m01")); answerCartConflict(true) }
        assertEquals("sample_burger", vm.cart.value.storeId); assertEquals(380, vm.cart.value.subtotal)
    }

    @Test fun cartFollowsTheLiveMenu() = go {
        act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m01")); addToCart(store("sample_kitchen"), item("sample_kitchen", "m04")) }
        act { saveMenuItem("sample_kitchen", item("sample_kitchen", "m01").copy(price = 500)) }; assertEquals(820, vm.cart.value.subtotal)
        act { saveMenuItem("sample_kitchen", item("sample_kitchen", "m01").copy(available = false)) }; assertEquals(320, vm.cart.value.subtotal)
        act { setStoreOpen("sample_kitchen", false) }; act { addToCart(store("sample_kitchen"), item("sample_kitchen", "m02")) }; assertEquals("err_store_closed", vm.message.value)
    }

    @Test fun cartSurvivesARestart() = go {
        prefs.cart = SavedCart("sample_bakery", listOf(SavedLine("m01", 2), SavedLine("deleted", 1)))
        val restarted = TerbViewModel(Application(), backend, prefs, FakeAddresses(), device); advanceUntilIdle()
        assertEquals(150, restarted.cart.value.subtotal)
    }

    @Test fun fullShopOrder() = go {
        placeKitchenOrder(); val id = order.id
        act { acceptOrder(id) }; assertEquals(OrderStatus.PREPARING, order.status); assertTrue(TerbNote.PREPARING in device.notifications)
        assertTrue("no jobs before the courier is online", vm.openJobs.value.isEmpty())
        act { saveDriver("Rider", "0922345678", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole") }; act { setDriverOnline(true) }
        assertEquals(listOf(id), vm.openJobs.value.map { it.id })
        act { claimOrder(id) }; assertEquals("Rider", order.courierName); assertEquals(listOf(id), device.sharing)
        act { openChat(id, ChatChannel.COURIER); sendMessage(" hello ") }; assertEquals(listOf("hello"), vm.chatMessages.value.map { it.text })
        act { advanceOrder(order) }; act { advanceOrder(order) }; assertEquals(OrderStatus.ON_THE_WAY, order.status)
        act { advanceOrder(order) }; assertEquals("cannot finish without the code", OrderStatus.ON_THE_WAY, order.status)
        val pin = vm.trackedPin.value!!
        act { deliverOrder(id, if (pin == "0000") "1111" else "0000") }; assertEquals("err_wrong_pin", vm.message.value)
        act { deliverOrder(id, pin) }; assertEquals(OrderStatus.ARRIVED, order.status); assertTrue("location sharing stops", device.sharing.isEmpty())
        assertEquals(50, order.courierEarning)
        act { rateOrder(id, 4) }; assertEquals(4, order.rating)
        act { reorder(order) }; assertEquals(480, vm.cart.value.subtotal)
    }

    @Test fun parcelChecksItsDetails() = go {
        signUp(); address("Home"); address("Office", 8.99)
        val (a, b) = vm.addresses.value
        act { placeParcel(PackageType.BOX, a, a, "0911000000", "") }; assertEquals("err_same_address", vm.message.value)
        act { placeParcel(PackageType.BOX, a, b, "12", "") }; assertEquals("err_phone", vm.message.value)
        act { placeParcel(PackageType.BOX, a, null, "0911000000", "") }; assertEquals("err_parcel_address", vm.message.value)
        act { placeParcel(PackageType.BOX, a, b, "0911000000", "Fragile") }; assertEquals(170, order.total); assertTrue(order.isParcel)
    }

    @Test fun customerCanCancelOnlyBeforeAcceptance() = go {
        placeKitchenOrder(); assertTrue(order.customerCanCancel)
        act { cancelOrder(order.id, "Changed my mind") }; assertEquals(OrderStatus.CANCELLED, order.status); assertFalse(order.customerCanCancel)
    }

    @Test fun accountWithOpenOrdersIsNotDeleted() = go {
        placeKitchenOrder(); act { deleteAccount("password1") }; assertEquals("err_open_orders", vm.message.value); assertNotNull(vm.user.value)
        act { cancelOrder(order.id, "x") }; act { deleteAccount("password1") }; assertNull(vm.user.value); assertTrue(vm.addresses.value.isEmpty())
    }

    @Test fun backStackReturnsThroughOpenedScreens() = go {
        act { openStore("sample_cafe"); navigateTo(AppScreen.CART_CHECKOUT); navigateTo(AppScreen.AUTH) }
        listOf(AppScreen.CART_CHECKOUT, AppScreen.STORE_DETAIL, AppScreen.HOME, AppScreen.HOME).forEach { act { navigateBack() }; assertEquals(it, screen) }
        act { navigateTo(AppScreen.MAP); navigateTo(AppScreen.ORDERS); navigateBack() }; assertEquals(AppScreen.HOME, screen)
    }

    @Test fun addressOutsideTheServiceAreaIsRefusedWithAClearReason() = go {
        signUp(); act { addAddress("Far", "House 1", "", GeoCoordinate(51.5, -0.12)) }
        assertEquals("err_outside_area", vm.message.value); assertTrue(vm.addresses.value.isEmpty())
        address(); assertEquals(1, vm.addresses.value.size)
    }

    @Test fun courierFormClosesOnlyAfterTheServerTookIt() = go {
        signUp(); var closed = false
        act { saveDriver("Rider", "12", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole") { closed = true } }
        assertEquals("err_phone", vm.message.value); assertFalse("edits stay on screen", closed)
        backend.offline = true
        act { saveDriver("Rider", "0922345678", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole") { closed = true } }
        assertEquals("err_network", vm.message.value); assertFalse(closed)
        backend.offline = false
        act { saveDriver("Rider", "0922345678", "AA 1", DeliveryVehicleType.MOTORBIKE, "Bole") { closed = true } }
        assertTrue(closed); assertEquals("Rider", vm.driver.value?.name)
    }

    @Test fun menuEditClosesOnlyAfterTheServerTookIt() = go {
        var closed = false
        val dish = item("sample_kitchen", "m01").copy(price = 510)
        backend.offline = true
        act { saveMenuItem("sample_kitchen", dish) { closed = true } }
        assertEquals("err_network", vm.message.value); assertFalse("edits stay on screen", closed); assertEquals(480, item("sample_kitchen", "m01").price)
        backend.offline = false
        act { saveMenuItem("sample_kitchen", dish) { closed = true } }
        assertTrue(closed); assertEquals(510, item("sample_kitchen", "m01").price)
    }

    @Test fun weakLoginsAreStoppedOnThePhone() = go {
        act { signUp("bad", "password1", "N", "0911234567") }; assertEquals("err_email", vm.message.value)
        act { signUp("a@b.co", "short", "N", "0911234567") }; assertEquals("err_weak_password", vm.message.value)
        act { signUp("a@b.co", "password1", "N", "123") }; assertEquals("err_phone", vm.message.value); assertNull(vm.user.value)
    }
}

private object TerbNote { val PREPARING = com.example.model.TerbStrings.get("status_preparing", Language.ENGLISH) }
