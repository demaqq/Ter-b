package com.example.data

import com.example.model.AppConfig
import com.example.model.AuthUser
import com.example.model.ChatChannel
import com.example.model.ChatMessage
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderContact
import com.example.model.OrderStatus
import com.example.model.Store
import com.example.model.UserProfile
import com.example.util.Codes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * In-memory stand-in used when the app is built without a Firebase project.
 * One person plays customer, shop and courier on one phone; nothing is sent
 * anywhere and it resets when the app closes. It follows the same order steps
 * as firestore.rules, so the screens behave the same way.
 */
class DemoBackend(sample: List<Store>) : TerbBackend {
    override val isDemo = true
    override val user = MutableStateFlow<AuthUser?>(null)
    override val config: Flow<AppConfig> = flowOf(AppConfig())

    private val _stores = MutableStateFlow(sample)
    override val stores: Flow<List<Store>> = _stores

    private val profile = MutableStateFlow<UserProfile?>(null)
    private val driver = MutableStateFlow<DriverProfile?>(null)
    private val orders = MutableStateFlow<List<Order>>(emptyList())
    private val contacts = mutableMapOf<String, OrderContact>()
    private val pins = mutableMapOf<String, String>()
    private val pinTries = mutableMapOf<String, Int>()
    private val chats = MutableStateFlow<Map<Pair<String, ChatChannel>, List<ChatMessage>>>(emptyMap())

    override suspend fun signUp(email: String, password: String) = signIn(email, password)
    override suspend fun signIn(email: String, password: String) { user.value = AuthUser("demo", email) }
    override suspend fun resetPassword(email: String) = Unit
    override fun signOut() { user.value = null }
    override suspend fun deleteAccount(password: String) {
        profile.value = null; driver.value = null; user.value = null
    }

    override fun profile(uid: String): Flow<UserProfile?> = profile
    override suspend fun saveProfile(uid: String, profile: UserProfile) { this.profile.value = profile }

    override fun driver(uid: String): Flow<DriverProfile?> = driver
    override suspend fun saveDriver(uid: String, driver: DriverProfile) { this.driver.value = driver.copy(approved = true) }
    override suspend fun setDriverOnline(uid: String, online: Boolean) { driver.update { it?.copy(online = online) } }

    override fun ownedStores(uid: String): Flow<List<Store>> = _stores
    override suspend fun setStoreOpen(storeId: String, open: Boolean) = editStore(storeId) { it.copy(isOpen = open) }
    override suspend fun saveMenuItem(storeId: String, item: MenuItem) = editStore(storeId) { s ->
        s.copy(menuItems = s.menuItems.filterNot { it.id == item.id } + item)
    }

    override fun customerOrders(uid: String): Flow<List<Order>> = orders
    override fun storeOrders(uid: String) = orders.map { list -> list.filter { !it.isParcel } }
    override fun courierOrders(uid: String) = orders.map { list -> list.filter { it.courierId == uid } }
    override fun openJobs() = orders.map { list -> list.filter { it.awaitingCourier } }
    override fun contact(orderId: String): Flow<OrderContact?> = flowOf(contacts[orderId])
    override fun pin(orderId: String): Flow<String?> = flowOf(pins[orderId])

    override suspend fun placeOrder(uid: String, order: NewOrder, config: AppConfig): String {
        val no = Codes.orderNo(if (order is NewOrder.Parcel) "PKG" else "TRB")
        val map = OrderMapper.toMap(uid, no, order, config, System.currentTimeMillis())
        contacts[no] = order.contact
        pins[no] = Codes.pin()
        orders.update { listOf(OrderMapper.fromMap(no, map) { it as? Long }) + it }
        return no
    }

    override suspend fun cancelOrder(orderId: String, reason: String) =
        edit(orderId, { it.storeCanCancel }) { it.copy(status = OrderStatus.CANCELLED, cancelReason = reason, awaitingCourier = false) }

    override suspend fun rateOrder(orderId: String, stars: Int) =
        edit(orderId, { it.status == OrderStatus.ARRIVED && it.rating == null }) { it.copy(rating = stars) }

    override suspend fun acceptOrder(orderId: String) =
        edit(orderId, { it.status == OrderStatus.PLACED && !it.isParcel }) { it.copy(status = OrderStatus.PREPARING, awaitingCourier = true) }

    override suspend fun markReady(orderId: String) =
        edit(orderId, { it.status == OrderStatus.PREPARING }) { it.copy(ready = true) }

    override suspend fun claimOrder(orderId: String, uid: String, driver: DriverProfile) =
        edit(orderId, { it.awaitingCourier }) {
            it.copy(courierId = uid, courierName = driver.name, courierPhone = driver.phone, courierPlate = driver.plate, awaitingCourier = false)
        }

    override suspend fun releaseOrder(orderId: String) =
        edit(orderId, { it.courierCanRelease }) {
            it.copy(courierId = "", courierName = "", courierPhone = "", courierPlate = "", courierLocation = null, courierLocationAt = null, awaitingCourier = true)
        }

    override suspend fun advanceOrder(orderId: String, status: OrderStatus) =
        edit(orderId, { it.courierNext == status && status != OrderStatus.ARRIVED }) { it.copy(status = status) }

    override suspend fun deliverOrder(orderId: String, pin: String) {
        // Same limit as the Firestore rules: five guesses per order.
        val tries = pinTries[orderId] ?: 0
        if (tries >= MAX_PIN_TRIES) throw BackendException("err_too_many_tries")
        pinTries[orderId] = tries + 1
        if (pins[orderId] != pin) throw BackendException("err_wrong_pin")
        edit(orderId, { it.courierNext == OrderStatus.ARRIVED }) { it.copy(status = OrderStatus.ARRIVED, deliveredAt = System.currentTimeMillis()) }
    }

    override suspend fun updateCourierLocation(orderId: String, at: GeoCoordinate) =
        edit(orderId, { !it.status.isFinished }) { it.copy(courierLocation = at, courierLocationAt = System.currentTimeMillis()) }

    override fun messages(orderId: String, channel: ChatChannel): Flow<List<ChatMessage>> =
        chats.map { it[orderId to channel].orEmpty() }

    override suspend fun sendMessage(orderId: String, channel: ChatChannel, uid: String, text: String) = chats.update { all ->
        val list = all[orderId to channel].orEmpty()
        all + ((orderId to channel) to list + ChatMessage("m${list.size}", uid, text, System.currentTimeMillis()))
    }

    private fun editStore(id: String, change: (Store) -> Store) = _stores.update { l -> l.map { if (it.id == id) change(it) else it } }

    private fun edit(id: String, allowed: (Order) -> Boolean, change: (Order) -> Order) {
        val order = orders.value.firstOrNull { it.id == id }
        if (order == null || !allowed(order)) throw BackendException("err_order_changed")
        orders.update { l -> l.map { if (it.id == id) change(it) else it } }
    }
}
