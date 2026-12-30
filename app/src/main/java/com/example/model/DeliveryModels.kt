package com.example.model

enum class StoreCategory(val key: String) {
    ALL("all"),
    RESTAURANTS("food_restaurants"),
    GROCERIES("groceries"),
    PACKAGE("package_courier"),
    PHARMACY("pharmacy"),
    BAKERY("cafe_bakery");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: RESTAURANTS
    }
}

/** [speedKmh] is only used for the "about N min" estimate shown to customers. */
enum class DeliveryVehicleType(
    val key: String,
    val labelAm: String,
    val labelEn: String,
    val emoji: String,
    val speedKmh: Double,
    val capacityKg: Int
) {
    BICYCLE("bike_normal", "ብስክሌት", "Bicycle", "🚲", 12.0, 5),
    E_BIKE_SCOOTER("ebike_scooter", "ኤሌክትሪክ ስኩተር", "E-bike / Scooter", "🛴", 18.0, 8),
    MOTORBIKE("motorbike", "ሞተር", "Motorbike", "🛵", 25.0, 15),
    CAR_VAN("car_van", "መኪና / ቫን", "Car / Van", "🚗", 20.0, 150);

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: MOTORBIKE
    }
}

enum class PackageType(val key: String, val emoji: String) {
    DOCUMENT("pkg_doc", "📄"),
    BOX("pkg_box", "📦"),
    FOOD("pkg_food", "🍱"),
    FRAGILE("pkg_fragile", "💎");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key }
    }
}

/** All payments happen at the door, to the courier. Nothing is charged inside the app. */
enum class PaymentMethod(val key: String, val emoji: String) {
    CASH("cash", "💵"),
    TELEBIRR("telebirr", "📱"),
    CBE_BIRR("cbe_birr", "🏦");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: CASH
    }
}

enum class OrderStatus(val key: String, val step: Int) {
    PLACED("placed", 0),
    PREPARING("preparing", 1),
    PICKED_UP("picked", 2),
    ON_THE_WAY("on_the_way", 3),
    ARRIVED("arrived", 4),
    CANCELLED("cancelled", -1);

    val isFinished get() = this == ARRIVED || this == CANCELLED

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: PLACED
    }
}

/** Prices are whole birr. They live in Firestore (config/app) so they can change without an app update. */
data class AppConfig(
    val acceptingOrders: Boolean = true,
    val vehicleFees: Map<String, Int> = mapOf(
        "bike_normal" to 30, "ebike_scooter" to 40, "motorbike" to 50, "car_van" to 120
    ),
    val parcelPrices: Map<String, Int> = mapOf(
        "pkg_doc" to 70, "pkg_box" to 120, "pkg_food" to 90, "pkg_fragile" to 150
    ),
    val supportPhone: String = "",
    val privacyUrl: String = ""
) {
    fun fee(vehicle: DeliveryVehicleType) = vehicleFees[vehicle.key] ?: 0
    fun parcelFee(vehicle: DeliveryVehicleType, type: PackageType) = fee(vehicle) + (parcelPrices[type.key] ?: 0)
}

data class MenuItem(
    val id: String,
    val name: String,
    val amharicName: String = "",
    val description: String = "",
    val price: Int,
    val emoji: String = "🍽️",
    val imageUrl: String = "",
    val available: Boolean = true,
    val popular: Boolean = false,
    val vegetarian: Boolean = false
)

data class Store(
    val id: String,
    val name: String,
    val amharicName: String = "",
    val category: StoreCategory,
    val address: String,
    val neighborhood: String,
    val emoji: String,
    val tags: List<String> = emptyList(),
    val coordinate: GeoCoordinate,
    val prepMinutes: Int = 20,
    /** Optional https photo for the shop's card; the emoji on a colour is shown without one. */
    val coverUrl: String = "",
    val isOpen: Boolean = true,
    val published: Boolean = true,
    val ownerIds: List<String> = emptyList(),
    val menuItems: List<MenuItem> = emptyList()
)

data class CartLine(val item: MenuItem, val quantity: Int, val note: String = "")

data class Cart(val storeId: String = "", val lines: List<CartLine> = emptyList()) {
    val subtotal get() = lines.sumOf { it.item.price * it.quantity }
    val count get() = lines.sumOf { it.quantity }
    val isEmpty get() = lines.isEmpty()

    companion object {
        /** Same limits as firebase/firestore.rules. */
        const val MAX_LINES = 12
        const val MAX_QTY = 50
    }
}

data class OrderLine(val name: String, val amharicName: String, val price: Int, val quantity: Int, val note: String, val itemId: String)

data class Order(
    val id: String,
    val orderNo: String,
    val isParcel: Boolean,
    val customerId: String,
    val customerName: String,
    val storeId: String = "",
    val storeName: String = "",
    val storeOwnerIds: List<String> = emptyList(),
    val lines: List<OrderLine> = emptyList(),
    val parcelType: PackageType? = null,
    val subtotal: Int,
    val deliveryFee: Int,
    val tip: Int,
    val total: Int,
    val vehicle: DeliveryVehicleType,
    val payment: PaymentMethod,
    val status: OrderStatus = OrderStatus.PLACED,
    val ready: Boolean = false,
    val awaitingCourier: Boolean = false,
    val courierId: String = "",
    val courierName: String = "",
    val courierPhone: String = "",
    val courierPlate: String = "",
    val courierLocation: GeoCoordinate? = null,
    val courierLocationAt: Long? = null,
    val origin: GeoCoordinate,
    val originAddress: String,
    val destination: GeoCoordinate,
    val destinationAddress: String,
    val createdAt: Long,
    val deliveredAt: Long? = null,
    val cancelReason: String = "",
    val rating: Int? = null
) {
    val hasCourier get() = courierId.isNotEmpty()
    val customerCanCancel get() = status == OrderStatus.PLACED && !hasCourier
    val storeCanCancel get() = (status == OrderStatus.PLACED || status == OrderStatus.PREPARING) && !hasCourier
    val courierCanRelease get() = hasCourier && (status == OrderStatus.PLACED || status == OrderStatus.PREPARING)
    /** The steps the tracking screen shows. Parcels go straight from ordered to picked up, with no shop preparing them. */
    val trackingSteps: List<OrderStatus>
        get() = OrderStatus.entries.filter { it.step >= 0 && !(isParcel && it == OrderStatus.PREPARING) }
    /** What the courier keeps from this order. */
    val courierEarning get() = deliveryFee + tip

    /** The next step the assigned courier can take, or null when the order is closed. */
    val courierNext: OrderStatus?
        get() = when (status) {
            OrderStatus.PLACED -> if (isParcel) OrderStatus.PICKED_UP else null
            OrderStatus.PREPARING -> OrderStatus.PICKED_UP
            OrderStatus.PICKED_UP -> OrderStatus.ON_THE_WAY
            OrderStatus.ON_THE_WAY -> OrderStatus.ARRIVED
            else -> null
        }
}

/** Only the customer, the shop and the assigned courier can read this. */
data class OrderContact(val customerPhone: String, val receiverPhone: String = "", val instructions: String = "")

data class AuthUser(val uid: String, val email: String)

data class UserProfile(val name: String, val phone: String)

data class DriverProfile(
    val name: String,
    val phone: String,
    val plate: String,
    val vehicle: DeliveryVehicleType,
    val zone: String,
    val approved: Boolean = false,
    val online: Boolean = false
)

enum class ChatChannel(val key: String, val emoji: String) { COURIER("courier", "🛵"), STORE("store", "🍳") }

data class ChatMessage(val id: String, val senderId: String, val text: String, val at: Long)
