package com.example.model

enum class StoreCategory(val key: String, val iconName: String) {
    ALL("all", "Grid"),
    RESTAURANTS("food_restaurants", "Restaurant"),
    GROCERIES("groceries", "ShoppingBag"),
    PACKAGE("package_courier", "LocalShipping"),
    PHARMACY("pharmacy", "LocalPharmacy"),
    BAKERY("cafe_bakery", "BakeryDining")
}

enum class DeliveryVehicleType(
    val key: String,
    val labelAm: String,
    val labelEn: String,
    val emoji: String,
    val baseFeeEtb: Double,
    val speedFactor: Float, // multiplier for ETA
    val capacityKg: Int,
    val description: String
) {
    BICYCLE(
        "bike_normal",
        "መደበኛ ብስክሌት",
        "Normal Bicycle",
        "🚲",
        30.0,
        1.25f,
        5,
        "Eco-friendly, zero emissions, best for short trips (<3 km)"
    ),
    E_BIKE_SCOOTER(
        "ebike_scooter",
        "ኤሌክትሪክ ስኩተር / ኢ-ባይክ",
        "E-Bike / Electric Scooter",
        "⚡🛴",
        40.0,
        0.95f,
        8,
        "Fast & agile through Addis traffic jams, eco-smart"
    ),
    MOTORBIKE(
        "motorbike",
        "ተርብ ፈጣን ሞተር",
        "Wasp Flash Motorbike",
        "🛵",
        50.0,
        0.80f,
        15,
        "Ultra fast 10-15 min express delivery, city-wide"
    ),
    CAR_VAN(
        "car_van",
        "መኪና / ኤክስፕረስ ቫን",
        "Express Car / Van",
        "🚗",
        120.0,
        1.10f,
        150,
        "Large packages, multiple boxes, rain-proof & catering"
    )
}

data class DriverProfile(
    val id: String = "drv_" + (1000..9999).random(),
    val fullName: String = "Dawit Tadesse",
    val phone: String = "+251 92 876 5432",
    val cityZone: String = "Bole / Kazanchis",
    val vehicleType: DeliveryVehicleType = DeliveryVehicleType.MOTORBIKE,
    val vehiclePlate: String = "AA 2-B45920",
    val rating: Double = 4.95,
    val totalTrips: Int = 894,
    val todayEarningsEtb: Double = 1450.0,
    val totalEarningsEtb: Double = 28600.0,
    val isOnline: Boolean = true,
    val acceptanceRate: Int = 98,
    val avatarEmoji: String = "🛵"
)

data class Store(
    val id: String,
    val name: String,
    val amharicName: String,
    val category: StoreCategory,
    val rating: Double,
    val reviewsCount: Int,
    val deliveryTimeMin: Int,
    val deliveryFeeEtb: Double,
    val address: String,
    val bannerEmoji: String,
    val accentColorHex: Long = 0xFFFFB800,
    val tags: List<String> = emptyList(),
    val menuItems: List<MenuItem> = emptyList(),
    val coordinate: GeoCoordinate = GeoCoordinate(9.005401, 38.763611),
    val neighborhood: String = "Addis Ababa"
)

data class MenuItem(
    val id: String,
    val storeId: String,
    val name: String,
    val amharicName: String,
    val description: String,
    val priceEtb: Double,
    val imageEmoji: String,
    val category: String,
    val isPopular: Boolean = false,
    val isVegetarian: Boolean = false
)

data class CartItem(
    val menuItem: MenuItem,
    val storeName: String,
    var quantity: Int = 1,
    val specialNotes: String = ""
)

enum class OrderStatus(val stepIndex: Int, val statusKey: String) {
    PLACED(0, "status_placed"),
    PREPARING(1, "status_preparing"),
    PICKED_UP(2, "status_picked"),
    ON_THE_WAY(3, "status_on_the_way"),
    ARRIVED(4, "status_arrived")
}

enum class DeliveryPaymentMethod(val methodKey: String, val brandColor: Long) {
    TELEBIRR("telebirr", 0xFF0072BC),
    CBE_BIRR("cbe_birr", 0xFF7B1FA2),
    CHAPA("chapa", 0xFF00A859),
    WALLET("wallet_pay", 0xFFFFB800),
    CASH("cash_on_delivery", 0xFF10B981)
}

data class CourierDriver(
    val id: String = "c_01",
    val name: String = "Abebe Kebede",
    val phone: String = "+251 91 234 5678",
    val motorbikePlate: String = "AA 2-B45920",
    val vehicleType: DeliveryVehicleType = DeliveryVehicleType.MOTORBIKE,
    val rating: Double = 4.9,
    val tripsCount: Int = 1420,
    val avatarEmoji: String = "🛵"
)

enum class PackageType(val key: String, val basePrice: Double) {
    DOCUMENT("pkg_doc", 70.0),
    BOX("pkg_box", 120.0),
    FOOD("pkg_food", 90.0),
    FRAGILE("pkg_fragile", 150.0)
}
