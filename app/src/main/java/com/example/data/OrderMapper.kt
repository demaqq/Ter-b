package com.example.data

import com.example.model.AppConfig
import com.example.model.Cart
import com.example.model.DeliveryVehicleType
import com.example.model.GeoCoordinate
import com.example.model.MenuItem
import com.example.model.Order
import com.example.model.OrderLine
import com.example.model.OrderStatus
import com.example.model.PackageType
import com.example.model.PaymentMethod
import com.example.model.Store
import com.example.model.StoreCategory

/**
 * Converts between app models and Firestore documents. Pure functions, so the
 * exact map written to Firestore is unit-tested and replayed against the
 * security rules (firebase/test/fixtures).
 */
object OrderMapper {

    /** [now] is FieldValue.serverTimestamp() in production. */
    fun toMap(uid: String, orderNo: String, order: NewOrder, config: AppConfig, now: Any): Map<String, Any> {
        val common = mapOf(
            "orderNo" to orderNo,
            "customerId" to uid,
            "customerName" to order.customerName,
            "tip" to order.tip,
            "vehicleType" to order.vehicle.key,
            "payment" to order.payment.key,
            "status" to OrderStatus.PLACED.key,
            "ready" to false,
            "destLat" to order.destination.lat,
            "destLng" to order.destination.lng,
            "destAddress" to order.destinationAddress,
            "createdAt" to now,
            "updatedAt" to now
        )
        return common + when (order) {
            is NewOrder.FromStore -> {
                val fee = config.fee(order.vehicle)
                mapOf(
                    "type" to "store",
                    "storeId" to order.store.id,
                    "storeName" to order.store.name,
                    "storeOwnerIds" to order.store.ownerIds,
                    "lines" to order.cart.lines.map { mapOf("id" to it.item.id, "qty" to it.quantity, "note" to it.note) },
                    "menu" to order.cart.lines.associate { it.item.id to menuItemToMap(it.item) },
                    "parcelType" to "",
                    "subtotal" to order.cart.subtotal,
                    "deliveryFee" to fee,
                    "total" to order.cart.subtotal + fee + order.tip,
                    "awaitingCourier" to false,
                    "originLat" to order.store.coordinate.lat,
                    "originLng" to order.store.coordinate.lng,
                    "originAddress" to order.store.address
                )
            }
            is NewOrder.Parcel -> {
                val fee = config.parcelFee(order.vehicle, order.type)
                mapOf(
                    "type" to "parcel",
                    "storeId" to "",
                    "storeName" to "",
                    "storeOwnerIds" to emptyList<String>(),
                    "lines" to emptyList<Any>(),
                    "menu" to emptyMap<String, Any>(),
                    "parcelType" to order.type.key,
                    "subtotal" to 0,
                    "deliveryFee" to fee,
                    "total" to fee,
                    "awaitingCourier" to true,
                    "originLat" to order.origin.lat,
                    "originLng" to order.origin.lng,
                    "originAddress" to order.originAddress
                )
            }
        }
    }

    /**
     * Copies the shop's own values into the order, exactly as stored. The rules compare them
     * one to one, so a dish typed into the Firebase console with a missing field still works.
     * Stops when a price or availability differs from what the customer saw.
     */
    fun withLiveStore(order: Map<String, Any>, store: Map<String, Any?>, cart: Cart): Map<String, Any> {
        val menu = store.map("menu")
        val picked = cart.lines.associate { line ->
            val live = menu.map(line.item.id)
            if (live["available"] != true || live.int("price") != line.item.price) throw BackendException("err_order_changed")
            line.item.id to live
        }
        return order + mapOf(
            "menu" to picked, "storeName" to store.str("name"), "storeOwnerIds" to store.strings("ownerIds"),
            "originLat" to (store["lat"] ?: 0), "originLng" to (store["lng"] ?: 0), "originAddress" to store.str("address")
        )
    }

    fun contactToMap(order: NewOrder) = mapOf(
        "customerPhone" to order.contact.customerPhone,
        "receiverPhone" to order.contact.receiverPhone,
        "instructions" to order.contact.instructions
    )

    /** [millis] turns the stored timestamp type into epoch milliseconds. */
    fun fromMap(id: String, d: Map<String, Any?>, millis: (Any?) -> Long?): Order {
        val menu = d.map("menu")
        return Order(
            id = id,
            orderNo = d.str("orderNo"),
            isParcel = d.str("type") == "parcel",
            customerId = d.str("customerId"),
            customerName = d.str("customerName"),
            storeId = d.str("storeId"),
            storeName = d.str("storeName"),
            storeOwnerIds = d.strings("storeOwnerIds"),
            lines = (d["lines"] as? List<*>).orEmpty().filterIsInstance<Map<*, *>>().map { raw ->
                @Suppress("UNCHECKED_CAST") val line = raw as Map<String, Any?>
                val item = menuItemFromMap(line.str("id"), menu.map(line.str("id")))
                OrderLine(item.name, item.amharicName, item.price, line.int("qty"), line.str("note"), item.id)
            },
            parcelType = PackageType.fromKey(d.str("parcelType")),
            subtotal = d.int("subtotal"),
            deliveryFee = d.int("deliveryFee"),
            tip = d.int("tip"),
            total = d.int("total"),
            vehicle = DeliveryVehicleType.fromKey(d.str("vehicleType")),
            payment = PaymentMethod.fromKey(d.str("payment")),
            status = OrderStatus.fromKey(d.str("status")),
            ready = d["ready"] == true,
            awaitingCourier = d["awaitingCourier"] == true,
            courierId = d.str("courierId"),
            courierName = d.str("courierName"),
            courierPhone = d.str("courierPhone"),
            courierPlate = d.str("courierPlate"),
            courierLocation = d.coordinate("courierLat", "courierLng"),
            courierLocationAt = millis(d["courierAt"]),
            origin = d.coordinate("originLat", "originLng") ?: GeoCoordinate(0.0, 0.0),
            originAddress = d.str("originAddress"),
            destination = d.coordinate("destLat", "destLng") ?: GeoCoordinate(0.0, 0.0),
            destinationAddress = d.str("destAddress"),
            createdAt = millis(d["createdAt"]) ?: System.currentTimeMillis(),
            deliveredAt = millis(d["deliveredAt"]),
            cancelReason = d.str("cancelReason"),
            rating = (d["rating"] as? Number)?.toInt()
        )
    }

    fun menuItemToMap(i: MenuItem): Map<String, Any> = mapOf(
        "name" to i.name, "nameAm" to i.amharicName, "description" to i.description, "price" to i.price,
        "emoji" to i.emoji, "imageUrl" to i.imageUrl, "available" to i.available,
        "popular" to i.popular, "vegetarian" to i.vegetarian
    )

    fun menuItemFromMap(id: String, d: Map<String, Any?>) = MenuItem(
        id = id, name = d.str("name"), amharicName = d.str("nameAm"), description = d.str("description"),
        price = d.int("price"), emoji = d.str("emoji").ifEmpty { "🍽️" }, imageUrl = d.str("imageUrl"),
        available = d["available"] == true, popular = d["popular"] == true, vegetarian = d["vegetarian"] == true
    )

    fun storeFromMap(id: String, d: Map<String, Any?>): Store? {
        val coordinate = d.coordinate("lat", "lng") ?: return null
        val menu = d.map("menu")
        return Store(
            id = id, name = d.str("name"), amharicName = d.str("nameAm"),
            category = StoreCategory.fromKey(d.str("category")),
            address = d.str("address"), neighborhood = d.str("neighborhood"),
            emoji = d.str("emoji").ifEmpty { "🏪" }, tags = d.strings("tags"), coordinate = coordinate,
            prepMinutes = d.int("prepMinutes").coerceAtLeast(0), coverUrl = d.str("coverUrl").takeIf { it.startsWith("https://") }.orEmpty(),
            isOpen = d["isOpen"] == true,
            published = d["published"] == true, ownerIds = d.strings("ownerIds"),
            menuItems = menu.keys.sorted().map { menuItemFromMap(it, menu.map(it)) }
        )
    }

    fun configFromMap(d: Map<String, Any?>) = AppConfig(
        acceptingOrders = d["acceptingOrders"] == true,
        vehicleFees = d.ints("vehicleFees"),
        parcelPrices = d.ints("parcelPrices"),
        supportPhone = d.str("supportPhone"),
        privacyUrl = d.str("privacyUrl")
    )
}

internal fun Map<String, Any?>.str(key: String) = this[key] as? String ?: ""
internal fun Map<String, Any?>.int(key: String) = (this[key] as? Number)?.toInt() ?: 0
internal fun Map<String, Any?>.strings(key: String) = (this[key] as? List<*>).orEmpty().filterIsInstance<String>()
@Suppress("UNCHECKED_CAST")
internal fun Map<String, Any?>.map(key: String) = this[key] as? Map<String, Any?> ?: emptyMap()
internal fun Map<String, Any?>.ints(key: String) =
    map(key).mapNotNull { (k, v) -> (v as? Number)?.let { k to it.toInt() } }.toMap()
internal fun Map<String, Any?>.coordinate(lat: String, lng: String): GeoCoordinate? {
    val a = (this[lat] as? Number)?.toDouble() ?: return null
    val b = (this[lng] as? Number)?.toDouble() ?: return null
    return GeoCoordinate(a, b)
}
