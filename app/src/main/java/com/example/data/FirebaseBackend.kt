package com.example.data

import com.example.model.AppConfig
import com.example.model.AuthUser
import com.example.model.ChatChannel
import com.example.model.ChatMessage
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderContact
import com.example.model.OrderStatus
import com.example.model.Store
import com.example.model.UserProfile
import com.example.util.Codes
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/** Live backend. Everything here is also enforced by firebase/firestore.rules. */
class FirebaseBackend(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : TerbBackend {
    override val isDemo = false

    override val user = MutableStateFlow<AuthUser?>(null)

    init {
        refreshUser()
        auth.addAuthStateListener { refreshUser() }
    }

    /** Also called right after every login change, because the listener can be late. */
    private fun refreshUser() { user.value = auth.currentUser?.let { AuthUser(it.uid, it.email.orEmpty()) } }

    private val orders = db.collection("orders")

    override val config: Flow<AppConfig> = db.document("config/app").snapshots()
        .map { d -> d?.data?.let(OrderMapper::configFromMap) ?: AppConfig(acceptingOrders = false) }

    override val stores: Flow<List<Store>> = db.collection("stores").whereEqualTo("published", true).stores()
        // Nobody could accept an order from a shop without an owner.
        .map { list -> list.map { it.copy(isOpen = it.isOpen && it.ownerIds.isNotEmpty()) } }

    override suspend fun signUp(email: String, password: String) =
        call { auth.createUserWithEmailAndPassword(email, password).await(); refreshUser() }

    override suspend fun signIn(email: String, password: String) =
        call { auth.signInWithEmailAndPassword(email, password).await(); refreshUser() }

    override suspend fun resetPassword(email: String) = call { auth.sendPasswordResetEmail(email).await(); Unit }

    override fun signOut() { auth.signOut(); refreshUser() }

    override suspend fun deleteAccount(password: String) = call {
        val u = auth.currentUser ?: throw BackendException("err_sign_in")
        u.reauthenticate(EmailAuthProvider.getCredential(u.email.orEmpty(), password)).await()
        db.document("users/${u.uid}").delete().await()
        db.document("drivers/${u.uid}").delete().await()
        u.delete().await()
        refreshUser()
    }

    override fun profile(uid: String): Flow<UserProfile?> = db.document("users/$uid").snapshots().map { s ->
        s?.data?.let { UserProfile(it.str("name"), it.str("phone")) }
    }

    override suspend fun saveProfile(uid: String, profile: UserProfile) = call {
        db.document("users/$uid").set(
            mapOf("name" to profile.name, "phone" to profile.phone, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }

    override fun driver(uid: String): Flow<DriverProfile?> = db.document("drivers/$uid").snapshots().map { s ->
        s?.data?.let {
            DriverProfile(
                it.str("name"), it.str("phone"), it.str("plate"), DeliveryVehicleType.fromKey(it.str("vehicleType")),
                it.str("zone"), it["approved"] == true, it["online"] == true
            )
        }
    }

    /**
     * A new application, or a change of name, phone, plate or vehicle, waits for approval again.
     * An approved courier who only changes their zone keeps their approval, as firestore.rules allow.
     */
    override suspend fun saveDriver(uid: String, driver: DriverProfile) = call {
        val ref = db.document("drivers/$uid")
        db.runTransaction { tx ->
            val old = tx.get(ref)
            val onlyZone = old.getBoolean("approved") == true &&
                old.getString("name") == driver.name && old.getString("phone") == driver.phone &&
                old.getString("plate") == driver.plate && old.getString("vehicleType") == driver.vehicle.key
            if (onlyZone) {
                tx.update(ref, mapOf("zone" to driver.zone, "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                tx.set(
                    ref, mapOf(
                        "name" to driver.name, "phone" to driver.phone, "plate" to driver.plate,
                        "vehicleType" to driver.vehicle.key, "zone" to driver.zone,
                        "approved" to false, "online" to false, "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            null
        }.await()
        Unit
    }

    override suspend fun setDriverOnline(uid: String, online: Boolean) =
        update(db.document("drivers/$uid"), mapOf("online" to online))

    override fun ownedStores(uid: String): Flow<List<Store>> =
        db.collection("stores").whereArrayContains("ownerIds", uid).stores()

    override suspend fun setStoreOpen(storeId: String, open: Boolean) =
        update(db.document("stores/$storeId"), mapOf("isOpen" to open))

    override suspend fun saveMenuItem(storeId: String, item: MenuItem) = call {
        db.document("stores/$storeId").update(
            FieldPath.of("menu", item.id), OrderMapper.menuItemToMap(item),
            "updatedAt", FieldValue.serverTimestamp()
        ).await()
        Unit
    }

    override fun customerOrders(uid: String) = orders.whereEqualTo("customerId", uid).recent()
    override fun storeOrders(uid: String) = orders.whereArrayContains("storeOwnerIds", uid).recent()
    override fun courierOrders(uid: String) = orders.whereEqualTo("courierId", uid).recent()
    override fun openJobs() = orders.whereEqualTo("awaitingCourier", true).limit(50).orders()
        .map { list -> list.sortedBy { it.createdAt } }

    override fun contact(orderId: String): Flow<OrderContact?> =
        orders.document(orderId).collection("private").document("contact").snapshots().map { s ->
            s?.data?.let { OrderContact(it.str("customerPhone"), it.str("receiverPhone"), it.str("instructions")) }
        }

    override fun pin(orderId: String): Flow<String?> =
        orders.document(orderId).collection("private").document("pin").snapshots().map { it?.getString("pin") }

    /** The last order that was sent but not confirmed. Retrying it reuses the same document, so it cannot be placed twice. */
    private var unconfirmed: Pair<Any, DocumentReference>? = null

    override suspend fun placeOrder(uid: String, order: NewOrder, config: AppConfig): String = call {
        val key = order.retryKey()
        val ref = unconfirmed?.takeIf { it.first == key }?.second ?: orders.document()
        unconfirmed = key to ref
        val no = Codes.orderNo(if (order is NewOrder.Parcel) "PKG" else "TRB")
        db.runTransaction { tx ->
            if (tx.get(ref).exists()) return@runTransaction null
            var data = OrderMapper.toMap(uid, no, order, config, FieldValue.serverTimestamp())
            if (order is NewOrder.FromStore) {
                data = OrderMapper.withLiveStore(data, tx.get(db.document("stores/${order.store.id}")).data.orEmpty(), order.cart)
            }
            tx.set(ref, data)
            tx.set(ref.collection("private").document("contact"), OrderMapper.contactToMap(order))
            tx.set(ref.collection("private").document("pin"), mapOf("pin" to Codes.pin()))
            null
        }.await()
        unconfirmed = null
        ref.id
    }

    override suspend fun cancelOrder(orderId: String, reason: String) = update(
        orders.document(orderId),
        mapOf("status" to OrderStatus.CANCELLED.key, "cancelReason" to reason, "awaitingCourier" to false)
    )

    override suspend fun rateOrder(orderId: String, stars: Int) = update(orders.document(orderId), mapOf("rating" to stars))

    override suspend fun acceptOrder(orderId: String) =
        update(orders.document(orderId), mapOf("status" to OrderStatus.PREPARING.key, "awaitingCourier" to true))

    override suspend fun markReady(orderId: String) = update(orders.document(orderId), mapOf("ready" to true))

    override suspend fun claimOrder(orderId: String, uid: String, driver: DriverProfile) = update(
        orders.document(orderId),
        mapOf(
            "courierId" to uid, "courierName" to driver.name, "courierPhone" to driver.phone,
            "courierPlate" to driver.plate, "awaitingCourier" to false
        )
    )

    override suspend fun releaseOrder(orderId: String) = update(
        orders.document(orderId),
        mapOf(
            "courierId" to "", "courierName" to "", "courierPhone" to "", "courierPlate" to "", "awaitingCourier" to true,
            "courierLat" to FieldValue.delete(), "courierLng" to FieldValue.delete(), "courierAt" to FieldValue.delete()
        )
    )

    override suspend fun advanceOrder(orderId: String, status: OrderStatus) =
        update(orders.document(orderId), mapOf("status" to status.key))

    /** Two writes, so the rules can count guesses: record the guess, then close the order (passes only on the right code). */
    override suspend fun deliverOrder(orderId: String, pin: String) {
        val ref = orders.document(orderId)
        try {
            update(ref, mapOf("pinGuess" to pin, "pinTries" to FieldValue.increment(1)))
        } catch (e: BackendException) {
            if (e.key != "err_order_changed") throw e
            val tries = call { ref.get().await().getLong("pinTries") ?: 0L }
            throw if (tries >= MAX_PIN_TRIES) BackendException("err_too_many_tries", e) else e
        }
        try {
            update(ref, mapOf("status" to OrderStatus.ARRIVED.key, "deliveredAt" to FieldValue.serverTimestamp()))
        } catch (e: BackendException) {
            // The rules refuse this step only when the code is wrong or the order moved on.
            throw if (e.key == "err_order_changed") BackendException("err_wrong_pin", e) else e
        }
    }

    override suspend fun updateCourierLocation(orderId: String, at: GeoCoordinate) = update(
        orders.document(orderId),
        mapOf("courierLat" to at.lat, "courierLng" to at.lng, "courierAt" to FieldValue.serverTimestamp())
    )

    override fun messages(orderId: String, channel: ChatChannel): Flow<List<ChatMessage>> =
        orders.document(orderId).collection("messages")
            .whereEqualTo("channel", channel.key).orderBy("at").limitToLast(200)
            .docs { d ->
                val m = d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty()
                ChatMessage(d.id, m.str("senderId"), m.str("text"), millis(m["at"]) ?: 0L)
            }

    override suspend fun sendMessage(orderId: String, channel: ChatChannel, uid: String, text: String) = call {
        orders.document(orderId).collection("messages").add(
            mapOf("channel" to channel.key, "senderId" to uid, "text" to text, "at" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }

    // ---- helpers ----

    private fun millis(v: Any?) = (v as? Timestamp)?.toDate()?.time

    private fun Query.recent() = orderBy("createdAt", Query.Direction.DESCENDING).limit(100).orders()

    private fun Query.orders(): Flow<List<Order>> = docs { d ->
        OrderMapper.fromMap(d.id, d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).orEmpty(), ::millis)
    }

    private fun Query.stores(): Flow<List<Store>> = docs { OrderMapper.storeFromMap(it.id, it.data.orEmpty()) }

    /** A listener that is refused (signed out, role removed) ends as an empty list instead of crashing. */
    private fun <T : Any> Query.docs(convert: (DocumentSnapshot) -> T?): Flow<List<T>> = callbackFlow {
        val reg = addSnapshotListener { snap, error ->
            if (error != null) android.util.Log.w("TerbBackend", "Listener stopped", error)
            trySend(snap?.documents.orEmpty().mapNotNull(convert))
        }
        awaitClose { reg.remove() }
    }

    private fun DocumentReference.snapshots(): Flow<DocumentSnapshot?> = callbackFlow {
        val reg = addSnapshotListener { snap, error ->
            if (error != null) android.util.Log.w("TerbBackend", "Listener stopped", error)
            trySend(snap)
        }
        awaitClose { reg.remove() }
    }

    /**
     * Transactions, not plain writes: Firestore keeps plain writes made offline and
     * sends them later, which could place an order twice after the customer retries.
     */
    private suspend fun update(ref: DocumentReference, fields: Map<String, Any>) = call {
        db.runTransaction { tx ->
            tx.update(ref, fields + ("updatedAt" to FieldValue.serverTimestamp()))
            null
        }.await()
        Unit
    }

    private suspend fun <T> call(block: suspend () -> T): T = try {
        withTimeout(20_000) { block() }
    } catch (e: BackendException) {
        throw e
    } catch (e: TimeoutCancellationException) {
        throw BackendException("err_network", e)
    } catch (e: FirebaseNetworkException) {
        throw BackendException("err_network", e)
    } catch (e: FirebaseTooManyRequestsException) {
        throw BackendException("err_too_many", e)
    } catch (e: FirebaseAuthWeakPasswordException) {
        throw BackendException("err_weak_password", e)
    } catch (e: FirebaseAuthUserCollisionException) {
        throw BackendException("err_email_used", e)
    } catch (e: FirebaseAuthInvalidCredentialsException) {
        throw BackendException("err_bad_login", e)
    } catch (e: FirebaseAuthInvalidUserException) {
        throw BackendException("err_bad_login", e)
    } catch (e: FirebaseFirestoreException) {
        throw BackendException(
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED,
                FirebaseFirestoreException.Code.NOT_FOUND,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION -> "err_order_changed"
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> "err_network"
                else -> "err_generic"
            }, e
        )
    } catch (e: FirebaseException) {
        // Firebase Auth reports some lost connections as an "internal error".
        throw BackendException(if (e.message.orEmpty().contains("connect", ignoreCase = true)) "err_network" else "err_generic", e)
    }
}
