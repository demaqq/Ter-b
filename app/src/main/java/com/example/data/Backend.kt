package com.example.data

import android.content.Context
import com.example.model.AppConfig
import com.example.model.AuthUser
import com.example.model.Cart
import com.example.model.ChatChannel
import com.example.model.ChatMessage
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderContact
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.PaymentMethod
import com.example.model.Store
import com.example.model.UserProfile
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** What the customer decided. Prices are added from the live shop menu and config, then re-checked by the server rules. */
sealed interface NewOrder {
    val customerName: String
    val vehicle: DeliveryVehicleType
    val payment: PaymentMethod
    val tip: Int
    val destination: GeoCoordinate
    val destinationAddress: String
    val contact: OrderContact

    data class FromStore(
        val store: Store,
        val cart: Cart,
        override val customerName: String,
        override val vehicle: DeliveryVehicleType,
        override val payment: PaymentMethod,
        override val tip: Int,
        override val destination: GeoCoordinate,
        override val destinationAddress: String,
        override val contact: OrderContact
    ) : NewOrder

    data class Parcel(
        val type: PackageType,
        val origin: GeoCoordinate,
        val originAddress: String,
        override val customerName: String,
        override val vehicle: DeliveryVehicleType,
        override val payment: PaymentMethod,
        override val destination: GeoCoordinate,
        override val destinationAddress: String,
        override val contact: OrderContact
    ) : NewOrder {
        override val tip get() = 0
    }
}

/**
 * What a retry must match to reuse the first attempt's order document: what the customer chose, not the
 * whole live shop record. The shop can change in between (another dish edited), and that must not turn a
 * retry of an order that did reach the server into a second order.
 */
internal fun NewOrder.retryKey(): Any = when (this) {
    is NewOrder.FromStore -> listOf(
        store.id, cart.lines.map { listOf(it.item.id, it.item.price, it.quantity, it.note) },
        customerName, vehicle, payment, tip, destination, destinationAddress, contact
    )
    is NewOrder.Parcel -> this
}

/** Errors the UI has a translated message for. */
class BackendException(val key: String, cause: Throwable? = null) : Exception(key, cause)

/** Wrong delivery codes a courier may try per order before Terb support has to close it. Matches firestore.rules. */
const val MAX_PIN_TRIES = 5

interface TerbBackend {
    /** True when no Firebase project is configured. Orders then stay on this phone and the UI says so. */
    val isDemo: Boolean

    val user: StateFlow<AuthUser?>
    val config: Flow<AppConfig>
    val stores: Flow<List<Store>>

    suspend fun signUp(email: String, password: String)
    suspend fun signIn(email: String, password: String)
    suspend fun resetPassword(email: String)
    fun signOut()
    suspend fun deleteAccount(password: String)

    fun profile(uid: String): Flow<UserProfile?>
    suspend fun saveProfile(uid: String, profile: UserProfile)

    fun driver(uid: String): Flow<DriverProfile?>
    suspend fun saveDriver(uid: String, driver: DriverProfile)
    suspend fun setDriverOnline(uid: String, online: Boolean)

    fun ownedStores(uid: String): Flow<List<Store>>
    suspend fun setStoreOpen(storeId: String, open: Boolean)
    suspend fun saveMenuItem(storeId: String, item: MenuItem)

    fun customerOrders(uid: String): Flow<List<Order>>
    fun storeOrders(uid: String): Flow<List<Order>>
    fun courierOrders(uid: String): Flow<List<Order>>
    fun openJobs(): Flow<List<Order>>
    fun contact(orderId: String): Flow<OrderContact?>
    fun pin(orderId: String): Flow<String?>

    suspend fun placeOrder(uid: String, order: NewOrder, config: AppConfig): String
    suspend fun cancelOrder(orderId: String, reason: String)
    suspend fun rateOrder(orderId: String, stars: Int)
    suspend fun acceptOrder(orderId: String)
    suspend fun markReady(orderId: String)
    suspend fun claimOrder(orderId: String, uid: String, driver: DriverProfile)
    suspend fun releaseOrder(orderId: String)
    suspend fun advanceOrder(orderId: String, status: OrderStatus)
    suspend fun deliverOrder(orderId: String, pin: String)
    suspend fun updateCourierLocation(orderId: String, at: GeoCoordinate)

    fun messages(orderId: String, channel: ChatChannel): Flow<List<ChatMessage>>
    suspend fun sendMessage(orderId: String, channel: ChatChannel, uid: String, text: String)
}

object Backends {
    @Volatile private var instance: TerbBackend? = null

    fun get(context: Context): TerbBackend = instance ?: synchronized(this) {
        instance ?: create(context.applicationContext).also { instance = it }
    }

    private fun create(context: Context): TerbBackend =
        if (FirebaseApp.getApps(context).isEmpty()) DemoBackend(SampleCatalog.load(context))
        else FirebaseBackend()
}
