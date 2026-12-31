package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackendException
import com.example.data.Backends
import com.example.data.NewOrder
import com.example.data.Prefs
import com.example.data.SavedCart
import com.example.data.SavedLine
import com.example.data.TerbBackend
import com.example.data.local.TerbDatabase
import com.example.data.local.dao.AddressDao
import com.example.data.local.entity.SavedAddressEntity
import com.example.location.CourierLocationService
import com.example.location.LocationHelper
import com.example.model.AppConfig
import com.example.model.Cart
import com.example.model.CartLine
import com.example.model.ChatChannel
import com.example.model.ChatMessage
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderContact
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.PaymentMethod
import com.example.model.Store
import com.example.model.StoreCategory
import com.example.model.TerbStrings
import com.example.model.UserProfile
import com.example.util.EthiopianPhone
import com.example.util.Geo
import com.example.util.Notifier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class AppScreen { HOME, MAP, EXPRESS_PKG, ORDERS, PROFILE, STORE_DETAIL, CART_CHECKOUT, LIVE_TRACKING, CHAT, DRIVER_PORTAL, MERCHANT, AUTH }

val TABS = setOf(AppScreen.HOME, AppScreen.MAP, AppScreen.EXPRESS_PKG, AppScreen.ORDERS, AppScreen.PROFILE)

data class ChatTarget(val orderId: String, val channel: ChatChannel)

/** The parts that touch the phone itself. Tests replace them. */
interface Device {
    fun notify(id: String, title: String, text: String)
    fun shareLocation(orderIds: List<String>)
    suspend fun location(): GeoCoordinate?
}

private class AndroidDevice(private val app: Application) : Device {
    override fun notify(id: String, title: String, text: String) = Notifier.show(app, id, title, text)
    override fun shareLocation(orderIds: List<String>) = CourierLocationService.sync(app, orderIds)
    override suspend fun location() = LocationHelper.current(app)
}

@OptIn(ExperimentalCoroutinesApi::class)
class TerbViewModel @JvmOverloads constructor(
    application: Application,
    private val backend: TerbBackend = Backends.get(application),
    private val prefs: Prefs = Prefs(application),
    private val addressDao: AddressDao = TerbDatabase.getDatabase(application).addressDao(),
    private val device: Device = AndroidDevice(application)
) : AndroidViewModel(application) {

    val isDemo = backend.isDemo

    // ---------- settings ----------
    private val _language = MutableStateFlow(prefs.language)
    val language: StateFlow<Language> = _language.asStateFlow()
    fun setLanguage(value: Language) { prefs.language = value; _language.value = value }

    private val _isDarkTheme = MutableStateFlow(prefs.darkTheme)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()
    fun toggleTheme() { _isDarkTheme.update { !it }; prefs.darkTheme = _isDarkTheme.value }

    private val _favorites = MutableStateFlow(prefs.favorites)
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()
    fun toggleFavorite(storeId: String) {
        _favorites.update { if (storeId in it) it - storeId else it + storeId }
        prefs.favorites = _favorites.value
    }

    // ---------- navigation: a real back stack ----------
    private val _stack = MutableStateFlow(listOf(AppScreen.HOME))
    val stack: StateFlow<List<AppScreen>> = _stack.asStateFlow()

    fun navigateTo(screen: AppScreen) = _stack.update { s ->
        when {
            screen == AppScreen.HOME -> listOf(AppScreen.HOME)
            screen in TABS -> listOf(AppScreen.HOME, screen)
            s.last() == screen -> s
            else -> s - screen + screen
        }
    }

    fun navigateBack() = _stack.update { if (it.size > 1) it.dropLast(1) else it }

    // ---------- one-line messages and busy state ----------
    private val _message = MutableStateFlow<String?>(null)
    /** Key into TerbStrings. */
    val message: StateFlow<String?> = _message.asStateFlow()
    fun clearMessage() { _message.value = null }

    private val _busy = MutableStateFlow(false)
    /** True while a server action runs. Buttons are disabled, so a double tap cannot order twice. */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private fun action(success: String? = null, then: () -> Unit = {}, block: suspend () -> Unit) {
        if (!_busy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                block()
                if (success != null) _message.value = success
                then()
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackendException) {
                _message.value = e.key
            } catch (e: Exception) {
                android.util.Log.e("Terb", "Action failed", e)
                _message.value = "err_generic"
            } finally {
                _busy.value = false
            }
        }
    }

    // ---------- live data ----------
    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.Eagerly, initial)
    private fun <T> perUser(empty: T, source: (String) -> Flow<T>): StateFlow<T> =
        backend.user.map { it?.uid }.distinctUntilChanged()
            .flatMapLatest { uid -> if (uid == null) flowOf(empty) else source(uid) }.state(empty)

    val config: StateFlow<AppConfig> = backend.config.state(AppConfig())
    /** Null until the first answer arrives, so the UI can tell "loading" from "none". */
    val stores: StateFlow<List<Store>?> = backend.stores.map<List<Store>, List<Store>?> { it }.state(null)
    val user = backend.user
    val profile: StateFlow<UserProfile?> = perUser(null) { backend.profile(it) }
    val driver: StateFlow<DriverProfile?> = perUser(null) { backend.driver(it) }
    val ownedStores: StateFlow<List<Store>> = perUser(emptyList()) { backend.ownedStores(it) }
    val customerOrders: StateFlow<List<Order>> = perUser(emptyList()) { backend.customerOrders(it) }

    val storeOrders: StateFlow<List<Order>> = combine(backend.user, ownedStores) { u, s -> u?.uid?.takeIf { s.isNotEmpty() } }
        .distinctUntilChanged()
        .flatMapLatest { if (it == null) flowOf(emptyList()) else backend.storeOrders(it) }.state(emptyList())

    private val approvedDriverUid = combine(backend.user, driver) { u, d -> u?.uid?.takeIf { d?.approved == true } }.distinctUntilChanged()
    val courierOrders: StateFlow<List<Order>> = approvedDriverUid
        .flatMapLatest { if (it == null) flowOf(emptyList()) else backend.courierOrders(it) }.state(emptyList())
    val openJobs: StateFlow<List<Order>> = combine(approvedDriverUid, driver) { uid, d -> uid != null && d?.online == true }
        .distinctUntilChanged()
        .flatMapLatest { if (it) backend.openJobs() else flowOf(emptyList()) }.state(emptyList())

    // ---------- browsing ----------
    private val _category = MutableStateFlow(StoreCategory.ALL)
    val category: StateFlow<StoreCategory> = _category.asStateFlow()
    fun setCategory(value: StoreCategory) { _category.value = value }

    private val _search = MutableStateFlow("")
    val search: StateFlow<String> = _search.asStateFlow()
    fun setSearch(value: String) { _search.value = value }

    private val _vehicle = MutableStateFlow(DeliveryVehicleType.MOTORBIKE)
    val vehicle: StateFlow<DeliveryVehicleType> = _vehicle.asStateFlow()
    fun setVehicle(value: DeliveryVehicleType) { _vehicle.value = value }

    private val _storeId = MutableStateFlow("")
    val selectedStore: StateFlow<Store?> = combine(_storeId, stores) { id, all -> all?.firstOrNull { it.id == id } }.state(null)
    fun openStore(id: String) { _storeId.value = id; navigateTo(AppScreen.STORE_DETAIL) }
    fun selectStoreOnMap(id: String?) { _storeId.value = id.orEmpty() }

    // ---------- addresses ----------
    val addresses: StateFlow<List<SavedAddressEntity>> = addressDao.getAllAddresses().state(emptyList())
    private val _addressId = MutableStateFlow(prefs.addressId)
    val address: StateFlow<SavedAddressEntity?> = combine(addresses, _addressId) { all, id -> all.firstOrNull { it.id == id } }.state(null)

    fun chooseAddress(id: String) { _addressId.value = id; prefs.addressId = id }

    fun addAddress(title: String, details: String, area: String, at: GeoCoordinate) {
        // The database refuses an order to a point outside this area with a vague error, so say it here.
        if (!Geo.inServiceArea(at)) { _message.value = "err_outside_area"; return }
        val entity = SavedAddressEntity(
            id = UUID.randomUUID().toString(),
            title = title.trim().take(40),
            fullAddress = listOf(details.trim(), area).filter { it.isNotEmpty() }.joinToString(", ").take(200),
            latitude = at.lat, longitude = at.lng
        )
        viewModelScope.launch { addressDao.insertAddress(entity); chooseAddress(entity.id) }
    }

    fun deleteAddress(id: String) { viewModelScope.launch { addressDao.deleteAddress(id) } }

    // ---------- cart: one shop at a time, always priced from the live menu ----------
    private val _savedCart = MutableStateFlow(prefs.cart)
    val cart: StateFlow<Cart> = combine(_savedCart, stores) { saved, all -> resolve(saved, all) }.state(Cart())
    val cartStore: StateFlow<Store?> = combine(_savedCart, stores) { saved, all -> all?.firstOrNull { it.id == saved.storeId } }.state(null)

    private fun resolve(saved: SavedCart, all: List<Store>?): Cart {
        val store = all?.firstOrNull { it.id == saved.storeId } ?: return Cart()
        return Cart(store.id, saved.lines.mapNotNull { l ->
            store.menuItems.firstOrNull { it.id == l.itemId && it.available }?.let { CartLine(it, l.quantity, l.note) }
        })
    }

    private fun saveCart(value: SavedCart) {
        val clean = if (value.lines.isEmpty()) SavedCart() else value
        _savedCart.value = clean
        prefs.cart = clean
    }

    private val _cartConflict = MutableStateFlow<Pair<Store, MenuItem>?>(null)
    /** Set when the customer adds from a second shop; the UI asks before the first cart is replaced. */
    val cartConflict: StateFlow<Pair<Store, MenuItem>?> = _cartConflict.asStateFlow()

    fun addToCart(store: Store, item: MenuItem) {
        val saved = _savedCart.value
        when {
            !store.isOpen -> _message.value = "err_store_closed"
            !item.available -> _message.value = "err_item_unavailable"
            // An old cart whose items are all gone should not block a new one.
            saved.storeId.isNotEmpty() && saved.storeId != store.id && !resolve(saved, stores.value).isEmpty ->
                _cartConflict.value = store to item
            else -> changeQuantity(store.id, item.id, +1)
        }
    }

    fun answerCartConflict(replace: Boolean) {
        val (store, item) = _cartConflict.value ?: return
        _cartConflict.value = null
        if (replace) saveCart(SavedCart(store.id, listOf(SavedLine(item.id, 1))))
    }

    fun changeQuantity(storeId: String, itemId: String, delta: Int) {
        val current = _savedCart.value.takeIf { it.storeId == storeId } ?: SavedCart(storeId)
        val line = current.lines.firstOrNull { it.itemId == itemId }
        if (line == null) {
            if (delta <= 0) return
            if (current.lines.size >= Cart.MAX_LINES) { _message.value = "err_cart_full"; return }
            saveCart(current.copy(lines = current.lines + SavedLine(itemId, 1)))
        } else {
            val qty = (line.quantity + delta).coerceAtMost(Cart.MAX_QTY)
            saveCart(current.copy(lines = current.lines.mapNotNull { if (it.itemId != itemId) it else if (qty <= 0) null else it.copy(quantity = qty) }))
        }
    }

    fun setNote(itemId: String, note: String) = saveCart(_savedCart.value.let { c ->
        c.copy(lines = c.lines.map { if (it.itemId == itemId) it.copy(note = note.take(140)) else it })
    })

    fun reorder(order: Order) {
        val store = stores.value?.firstOrNull { it.id == order.storeId }
        val lines = order.lines.filter { l -> store?.menuItems?.any { it.id == l.itemId && it.available } == true }
        if (store == null || lines.isEmpty()) { _message.value = "err_reorder"; return }
        saveCart(SavedCart(store.id, lines.map { SavedLine(it.itemId, it.quantity, it.note) }))
        if (lines.size < order.lines.size) _message.value = "reorder_partial"
        navigateTo(AppScreen.CART_CHECKOUT)
    }

    private val _tip = MutableStateFlow(0)
    val tip: StateFlow<Int> = _tip.asStateFlow()
    fun setTip(value: Int) { _tip.value = value.coerceIn(0, 1000) }

    private val _payment = MutableStateFlow(PaymentMethod.CASH)
    val payment: StateFlow<PaymentMethod> = _payment.asStateFlow()
    fun setPayment(value: PaymentMethod) { _payment.value = value }

    private val _instructions = MutableStateFlow(prefs.instructions)
    val instructions: StateFlow<String> = _instructions.asStateFlow()
    fun setInstructions(value: String) { _instructions.value = value.take(300); prefs.instructions = _instructions.value }

    /** Sends the user to sign in first when needed. Returns the uid and profile when ready to order. */
    private fun requireProfile(): Pair<String, UserProfile>? {
        val u = user.value
        val p = profile.value
        if (u == null || p == null) { navigateTo(AppScreen.AUTH); return null }
        return u.uid to p
    }

    fun placeOrder() {
        val (uid, p) = requireProfile() ?: return
        val store = cartStore.value
        val to = address.value
        val items = cart.value
        when {
            store == null || items.isEmpty -> _message.value = "err_cart_empty"
            to == null -> _message.value = "err_no_address"
            !Geo.inServiceArea(GeoCoordinate(to.latitude, to.longitude)) -> _message.value = "err_outside_area"
            !config.value.acceptingOrders -> _message.value = "err_paused"
            !store.isOpen -> _message.value = "err_store_closed"
            else -> submit(uid, NewOrder.FromStore(
                store, items, p.name, vehicle.value, payment.value, tip.value,
                GeoCoordinate(to.latitude, to.longitude), to.fullAddress,
                OrderContact(p.phone, "", instructions.value.trim())
            )) { saveCart(SavedCart()); _tip.value = 0 }
        }
    }

    fun placeParcel(type: PackageType, from: SavedAddressEntity?, to: SavedAddressEntity?, receiverPhone: String, note: String) {
        val (uid, p) = requireProfile() ?: return
        val receiver = EthiopianPhone.normalize(receiverPhone)
        when {
            from == null || to == null -> _message.value = "err_parcel_address"
            from.id == to.id -> _message.value = "err_same_address"
            !Geo.inServiceArea(GeoCoordinate(from.latitude, from.longitude)) || !Geo.inServiceArea(GeoCoordinate(to.latitude, to.longitude)) ->
                _message.value = "err_outside_area"
            receiver == null -> _message.value = "err_phone"
            !config.value.acceptingOrders -> _message.value = "err_paused"
            else -> submit(uid, NewOrder.Parcel(
                type, GeoCoordinate(from.latitude, from.longitude), from.fullAddress, p.name, vehicle.value, payment.value,
                GeoCoordinate(to.latitude, to.longitude), to.fullAddress, OrderContact(p.phone, receiver, note.trim().take(300))
            )) {}
        }
    }

    private fun submit(uid: String, order: NewOrder, done: () -> Unit) {
        var id = ""
        action(then = { done(); navigateTo(AppScreen.ORDERS); trackOrder(id) }) {
            id = backend.placeOrder(uid, order, config.value)
        }
    }

    // ---------- order tracking ----------
    private val _orderId = MutableStateFlow("")
    val trackedOrder: StateFlow<Order?> = combine(_orderId, customerOrders) { id, all -> all.firstOrNull { it.id == id } }.state(null)
    val trackedPin: StateFlow<String?> = _orderId.flatMapLatest { if (it.isEmpty()) flowOf(null) else backend.pin(it) }.state(null)
    fun trackOrder(id: String) { _orderId.value = id; navigateTo(AppScreen.LIVE_TRACKING) }

    fun contact(orderId: String): Flow<OrderContact?> = backend.contact(orderId)

    fun cancelOrder(id: String, reason: String) = action("order_cancelled") { backend.cancelOrder(id, reason) }
    fun rateOrder(id: String, stars: Int) = action("thanks_rating") { backend.rateOrder(id, stars) }

    // ---------- shop ----------
    fun acceptOrder(id: String) = action { backend.acceptOrder(id) }
    fun markReady(id: String) = action { backend.markReady(id) }
    fun setStoreOpen(id: String, open: Boolean) = action { backend.setStoreOpen(id, open) }
    /** [onSaved] runs only once the server took it, so the edit sheet keeps the owner's typing on a failure. */
    fun saveMenuItem(storeId: String, item: MenuItem, onSaved: () -> Unit = {}) = action("saved", then = onSaved) { backend.saveMenuItem(storeId, item) }

    // ---------- courier ----------
    /** [onSaved] runs only once the server took it, so the form stays open with the courier's edits otherwise. */
    fun saveDriver(name: String, phone: String, plate: String, vehicle: DeliveryVehicleType, zone: String, onSaved: () -> Unit = {}) {
        val uid = user.value?.uid ?: return navigateTo(AppScreen.AUTH)
        val normal = EthiopianPhone.normalize(phone)
        when {
            name.isBlank() || plate.isBlank() || zone.isBlank() -> _message.value = "err_fill_all"
            normal == null -> _message.value = "err_phone"
            else -> {
                val next = DriverProfile(name.trim().take(60), normal, plate.trim().take(20), vehicle, zone.trim().take(60))
                // Only the area changed: the courier stays approved, so this is not a new application.
                val old = driver.value
                val keepsApproval = old != null && old.approved && old.name == next.name && old.phone == next.phone &&
                    old.plate == next.plate && old.vehicle == next.vehicle
                action(if (keepsApproval) "saved" else "driver_sent", then = onSaved) { backend.saveDriver(uid, next) }
            }
        }
    }

    fun setDriverOnline(online: Boolean) {
        val uid = user.value?.uid ?: return
        action { backend.setDriverOnline(uid, online) }
    }

    fun claimOrder(id: String) {
        val uid = user.value?.uid ?: return
        val d = driver.value ?: return
        action { backend.claimOrder(id, uid, d) }
    }

    fun releaseOrder(id: String) = action { backend.releaseOrder(id) }
    fun advanceOrder(order: Order) {
        val next = order.courierNext ?: return
        if (next != OrderStatus.ARRIVED) action { backend.advanceOrder(order.id, next) }
    }
    fun deliverOrder(id: String, pin: String) = action("delivered_ok") { backend.deliverOrder(id, pin) }

    /** Called again after the location permission changes. */
    fun syncLocationSharing() {
        device.shareLocation(courierOrders.value.filter { !it.status.isFinished }.map { it.id })
    }

    // ---------- chat ----------
    private val _chat = MutableStateFlow<ChatTarget?>(null)
    val chat: StateFlow<ChatTarget?> = _chat.asStateFlow()
    val chatMessages: StateFlow<List<ChatMessage>> =
        _chat.flatMapLatest { if (it == null) flowOf(emptyList()) else backend.messages(it.orderId, it.channel) }.state(emptyList())

    fun openChat(orderId: String, channel: ChatChannel) { _chat.value = ChatTarget(orderId, channel); navigateTo(AppScreen.CHAT) }
    fun sendMessage(text: String) {
        val uid = user.value?.uid ?: return
        val target = _chat.value ?: return
        val clean = text.trim().take(500)
        if (clean.isNotEmpty()) viewModelScope.launch {
            try { backend.sendMessage(target.orderId, target.channel, uid, clean) }
            catch (e: BackendException) { _message.value = if (e.key == "err_order_changed") "err_generic" else e.key }
        }
    }

    // ---------- account ----------
    fun signIn(email: String, password: String) {
        if (validLogin(email, password)) action { backend.signIn(email.trim(), password) }
    }

    fun signUp(email: String, password: String, name: String, phone: String) {
        val normal = EthiopianPhone.normalize(phone)
        when {
            name.isBlank() -> _message.value = "err_fill_all"
            normal == null -> _message.value = "err_phone"
            validLogin(email, password) -> action {
                backend.signUp(email.trim(), password)
                backend.user.value?.let { backend.saveProfile(it.uid, UserProfile(name.trim().take(60), normal)) }
            }
        }
    }

    private fun validLogin(email: String, password: String): Boolean {
        val problem = when {
            !Regex("""\S+@\S+\.\S+""").matches(email.trim()) -> "err_email"
            password.length < 8 -> "err_weak_password"
            else -> null
        }
        _message.value = problem
        return problem == null
    }

    fun saveProfile(name: String, phone: String) {
        val uid = user.value?.uid ?: return
        val normal = EthiopianPhone.normalize(phone)
        when {
            name.isBlank() -> _message.value = "err_fill_all"
            normal == null -> _message.value = "err_phone"
            else -> action("saved") { backend.saveProfile(uid, UserProfile(name.trim().take(60), normal)) }
        }
    }

    fun resetPassword(email: String) {
        if (!Regex("""\S+@\S+\.\S+""").matches(email.trim())) _message.value = "err_email"
        else action("reset_sent") { backend.resetPassword(email.trim()) }
    }

    fun signOut() { backend.signOut(); _orderId.value = ""; _chat.value = null; navigateTo(AppScreen.HOME) }

    fun deleteAccount(password: String) = action("account_deleted", then = { signOut() }) {
        if ((customerOrders.value + courierOrders.value).any { !it.status.isFinished }) throw BackendException("err_open_orders")
        backend.deleteAccount(password)
        addressDao.deleteAll()
    }

    suspend fun currentLocation(): GeoCoordinate? = device.location()

    // ---------- notifications while the app is running ----------
    private fun text(key: String) = TerbStrings.get(key, language.value)

    /** Calls [onNew] for ids that appear after the first load, not for the ones already there. */
    private fun watchNew(source: Flow<List<Order>>, onNew: (Order) -> Unit) = viewModelScope.launch {
        var known: Set<String>? = null
        source.collect { list ->
            known?.let { k -> list.filter { it.id !in k }.forEach(onNew) }
            known = known.orEmpty() + list.map { it.id }
        }
    }

    init {
        viewModelScope.launch {
            var before: Map<String, OrderStatus> = emptyMap()
            customerOrders.collect { list ->
                list.forEach { o ->
                    val old = before[o.id]
                    if (old != null && old != o.status) device.notify(o.id, text("status_" + o.status.key), o.orderNo)
                }
                before = list.associate { it.id to it.status }
            }
        }
        val now = System.currentTimeMillis()
        watchNew(storeOrders) { if (it.status == OrderStatus.PLACED && it.createdAt >= now) device.notify("s" + it.id, text("new_order"), it.orderNo) }
        watchNew(openJobs) { if (it.createdAt >= now) device.notify("j" + it.id, text("new_job"), it.originAddress) }
        viewModelScope.launch {
            courierOrders.map { l -> l.filter { !it.status.isFinished }.map { it.id } }.distinctUntilChanged().collect { syncLocationSharing() }
        }
    }
}
