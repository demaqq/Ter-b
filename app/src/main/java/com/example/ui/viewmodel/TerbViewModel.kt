package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CatalogRepository
import com.example.data.local.TerbDatabase
import com.example.data.local.entity.OrderEntity
import com.example.data.local.entity.SavedAddressEntity
import com.example.data.local.entity.WalletTransactionEntity
import com.example.model.CartItem
import com.example.model.CourierDriver
import com.example.model.DeliveryPaymentMethod
import com.example.model.DeliveryVehicleType
import com.example.model.DriverProfile
import com.example.model.GeoCoordinate
import com.example.model.Language
import com.example.model.MenuItem
import com.example.model.PackageType
import com.example.model.Store
import com.example.model.StoreCategory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class AppScreen {
    HOME,
    MAP,
    STORE_DETAIL,
    EXPRESS_PKG,
    CART_CHECKOUT,
    LIVE_TRACKING,
    CHAT,
    WALLET,
    PROFILE,
    DRIVER_PORTAL
}

enum class ChatChannel(val id: String, val titleAm: String, val titleEn: String, val emoji: String) {
    DRIVER("driver", "አድራሽ", "Courier", "🛵"),
    SUPPORT("support", "ድጋፍ", "Support", "🎧"),
    KITCHEN("kitchen", "ሬስቶራንት", "Kitchen", "🍳")
}

enum class PromoResult {
    SUCCESS,
    ALREADY_USED,
    INVALID
}

data class ChatMessage(
    val id: String,
    val sender: String,
    val text: String,
    val isFromUser: Boolean,
    val time: String
)

class TerbViewModel(application: Application) : AndroidViewModel(application) {

    private val db = TerbDatabase.getDatabase(application)
    private val orderDao = db.orderDao()
    private val addressDao = db.addressDao()
    private val walletDao = db.walletDao()

    // Theme: false = White / Light theme (default), true = Dark theme
    private val _isDarkTheme = MutableStateFlow(false)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    fun toggleTheme() {
        _isDarkTheme.value = !_isDarkTheme.value
    }

    fun setDarkTheme(dark: Boolean) {
        _isDarkTheme.value = dark
    }

    // Map Provider: 0 = Google Maps Real Tile Engine, 1 = Vector 3D Engine
    private val _mapProviderMode = MutableStateFlow(0)
    val mapProviderMode: StateFlow<Int> = _mapProviderMode.asStateFlow()

    fun setMapProviderMode(mode: Int) {
        _mapProviderMode.value = mode
    }

    // Mode: Customer vs Captain (Driver)
    private val _isCaptainMode = MutableStateFlow(false)
    val isCaptainMode: StateFlow<Boolean> = _isCaptainMode.asStateFlow()

    // App Navigation & Back Stack Origin
    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _previousScreen = MutableStateFlow(AppScreen.HOME)
    val previousScreen: StateFlow<AppScreen> = _previousScreen.asStateFlow()

    private val _selectedLanguage = MutableStateFlow(Language.AMHARIC)
    val selectedLanguage: StateFlow<Language> = _selectedLanguage.asStateFlow()

    // Active Store in Detail view
    private val _selectedStore = MutableStateFlow<Store?>(null)
    val selectedStore: StateFlow<Store?> = _selectedStore.asStateFlow()

    // Category Filter & Search
    private val _selectedCategory = MutableStateFlow(StoreCategory.ALL)
    val selectedCategory: StateFlow<StoreCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Customer Favorites & Map Screen State
    private val _favoriteStoreIds = MutableStateFlow(setOf("st_kategna", "st_tomoca"))
    val favoriteStoreIds: StateFlow<Set<String>> = _favoriteStoreIds.asStateFlow()

    private val _mapCategoryFilter = MutableStateFlow(StoreCategory.ALL)
    val mapCategoryFilter: StateFlow<StoreCategory> = _mapCategoryFilter.asStateFlow()

    private val _selectedMapStore = MutableStateFlow<Store?>(CatalogRepository.stores.firstOrNull())
    val selectedMapStore: StateFlow<Store?> = _selectedMapStore.asStateFlow()

    // Delivery Location
    private val _currentAddress = MutableStateFlow("Bole Atlas, Addis Ababa")
    val currentAddress: StateFlow<String> = _currentAddress.asStateFlow()

    // Customer Selected Delivery Vehicle Type
    private val _customerVehicleType = MutableStateFlow(DeliveryVehicleType.MOTORBIKE)
    val customerVehicleType: StateFlow<DeliveryVehicleType> = _customerVehicleType.asStateFlow()

    // Cart State
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _courierTipEtb = MutableStateFlow(20.0)
    val courierTipEtb: StateFlow<Double> = _courierTipEtb.asStateFlow()

    private val _selectedPaymentMethod = MutableStateFlow(DeliveryPaymentMethod.TELEBIRR)
    val selectedPaymentMethod: StateFlow<DeliveryPaymentMethod> = _selectedPaymentMethod.asStateFlow()

    // Wallet Balance & Redeemed Promo Codes
    private val _walletBalance = MutableStateFlow(1250.0)
    val walletBalance: StateFlow<Double> = _walletBalance.asStateFlow()

    private val _redeemedPromoCodes = MutableStateFlow<Set<String>>(emptySet())
    val redeemedPromoCodes: StateFlow<Set<String>> = _redeemedPromoCodes.asStateFlow()

    // Active Live Tracking Order
    private val _activeOrder = MutableStateFlow<OrderEntity?>(null)
    val activeOrder: StateFlow<OrderEntity?> = _activeOrder.asStateFlow()

    // Order History
    private val _orderHistory = MutableStateFlow<List<OrderEntity>>(emptyList())
    val orderHistory: StateFlow<List<OrderEntity>> = _orderHistory.asStateFlow()

    // Wallet Transactions
    private val _walletTransactions = MutableStateFlow<List<WalletTransactionEntity>>(emptyList())
    val walletTransactions: StateFlow<List<WalletTransactionEntity>> = _walletTransactions.asStateFlow()

    // Saved Addresses
    private val _savedAddresses = MutableStateFlow<List<SavedAddressEntity>>(emptyList())
    val savedAddresses: StateFlow<List<SavedAddressEntity>> = _savedAddresses.asStateFlow()

    // Driver / Captain Portal State
    private val _driverProfile = MutableStateFlow(DriverProfile())
    val driverProfile: StateFlow<DriverProfile> = _driverProfile.asStateFlow()

    private val _isDriverOnline = MutableStateFlow(true)
    val isDriverOnline: StateFlow<Boolean> = _isDriverOnline.asStateFlow()

    private val _incomingDispatchOrder = MutableStateFlow<OrderEntity?>(null)
    val incomingDispatchOrder: StateFlow<OrderEntity?> = _incomingDispatchOrder.asStateFlow()

    private val _activeDriverJob = MutableStateFlow<OrderEntity?>(null)
    val activeDriverJob: StateFlow<OrderEntity?> = _activeDriverJob.asStateFlow()

    // Live Tracking Simulation Job
    private var trackingSimulationJob: Job? = null

    // Driver & Persistent Channel Chat Messages
    val activeCourier = MutableStateFlow(CourierDriver())

    private val _channelMessages = MutableStateFlow<Map<ChatChannel, List<ChatMessage>>>(
        mapOf(
            ChatChannel.DRIVER to listOf(
                ChatMessage("d1", "Abebe Kebede", "ሰላም! ትዕዛዝዎን ተረክቤ ወደ እርስዎ እየመጣሁ ነው። 🛵", false, "10:12"),
                ChatMessage("d2", "Abebe Kebede", "ዋናው በር ጋር ስደርስ እደውልልዎታለሁ።", false, "10:14")
            ),
            ChatChannel.SUPPORT to listOf(
                ChatMessage("s1", "Sara (Terb Care)", "እንኳን ወደ ተርብ የደንበኞች ድጋፍ በደህና መጡ! በምን ላግዝዎ እችላለሁ? 👋", false, "10:00"),
                ChatMessage("s2", "Sara (Terb Care)", "የቴሌብር ወይም የሲቢኢ ክፍያ፣ የትዕዛዝ ጥያቄ ወይም እርዳታ ካስፈለገዎት ያሳውቁን።", false, "10:01")
            ),
            ChatChannel.KITCHEN to listOf(
                ChatMessage("k1", "Store Kitchen", "ሰላም! ትዕዛዝዎ በትኩሱ እየተዘጋጀ ነው። 🥘", false, "10:10"),
                ChatMessage("k2", "Store Kitchen", "በጥንቃቄ ታሽጎ ለአድራሹ እናስረክባለን!", false, "10:13")
            )
        )
    )
    val channelMessages: StateFlow<Map<ChatChannel, List<ChatMessage>>> = _channelMessages.asStateFlow()

    init {
        // Observe orders from Room
        viewModelScope.launch {
            orderDao.getAllOrders().collect { orders ->
                _orderHistory.value = orders
                if (_activeOrder.value == null && orders.isNotEmpty()) {
                    val ongoing = orders.find { it.orderStatus != "status_arrived" }
                    if (ongoing != null) {
                        _activeOrder.value = ongoing
                        startTrackingSimulation(ongoing)
                    } else {
                        _activeOrder.value = orders.firstOrNull()
                    }
                }
            }
        }

        // Observe transactions continuously
        viewModelScope.launch {
            walletDao.getAllTransactions().collect { list ->
                _walletTransactions.value = list
            }
        }

        // Observe saved addresses continuously
        viewModelScope.launch {
            addressDao.getAllAddresses().collect { list ->
                _savedAddresses.value = list
            }
        }

        // Seed sample addresses, transactions, and initial demo order if empty
        viewModelScope.launch {
            val addresses = addressDao.getAllAddresses().firstOrNull()
            if (addresses.isNullOrEmpty()) {
                val seedAddresses = listOf(
                    SavedAddressEntity("addr_home", "መኖሪያ ቤት (Home)", "Bole Atlas, House #402, Addis Ababa", 8.9952, 38.7884, "home", true),
                    SavedAddressEntity("addr_work", "ቢሮ (Work Office)", "Kazanchis ECA Building 5th Floor", 9.0195, 38.7725, "work", false),
                    SavedAddressEntity("addr_family", "ቤተሰብ (Family)", "Sarbet near AU Compound", 8.9980, 38.7360, "star", false)
                )
                addressDao.insertAll(seedAddresses)
            }

            val txs = walletDao.getAllTransactions().firstOrNull()
            if (txs.isNullOrEmpty()) {
                val seedTxs = listOf(
                    WalletTransactionEntity("tx_1", "Telebirr Top-Up", 1500.0, true, "Telebirr", System.currentTimeMillis() - 86400000, "TLB-984210"),
                    WalletTransactionEntity("tx_2", "Kategna Food Delivery", 480.0, false, "Terb Wallet", System.currentTimeMillis() - 43200000, "TRB-441029"),
                    WalletTransactionEntity("tx_3", "Terb Flash Reward Cashback", 50.0, true, "Cashback", System.currentTimeMillis() - 21600000, "CBK-001293")
                )
                walletDao.insertAll(seedTxs)
            }

            val currentOrders = orderDao.getAllOrders().firstOrNull()
            if (currentOrders.isNullOrEmpty()) {
                val kategna = CatalogRepository.stores.first()
                val initialOrder = OrderEntity(
                    orderId = "TRB-" + (1000..9999).random(),
                    storeOrSenderName = "${kategna.name} (ካቴኛ)",
                    itemsSummary = "Special Kategna Kitfo x1, Shekla Tibs x1",
                    totalAmountEtb = 980.0,
                    deliveryFeeEtb = DeliveryVehicleType.MOTORBIKE.baseFeeEtb,
                    paymentMethod = "Telebirr",
                    orderStatus = "status_on_the_way",
                    originLat = kategna.coordinate.lat,
                    originLng = kategna.coordinate.lng,
                    destinationLat = 9.0195,
                    destinationLng = 38.7725,
                    originAddress = kategna.address,
                    destinationAddress = "Kazanchis, Addis Ababa",
                    courierName = "Abebe Kebede",
                    courierPhone = "+251 91 234 5678",
                    courierPlate = "AA 2-B45920",
                    createdAtTimestamp = System.currentTimeMillis(),
                    isExpressPackage = false,
                    currentProgress = 0.45f
                )
                orderDao.insertOrder(initialOrder)
                _activeOrder.value = initialOrder
                startTrackingSimulation(initialOrder)
            }
        }
    }

    fun toggleAppMode() {
        _isCaptainMode.value = !_isCaptainMode.value
        if (_isCaptainMode.value) {
            navigateTo(AppScreen.DRIVER_PORTAL)
        } else {
            navigateTo(AppScreen.HOME)
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (_currentScreen.value != screen) {
            _previousScreen.value = _currentScreen.value
            _currentScreen.value = screen
        }
    }

    fun navigateBack(fallback: AppScreen = AppScreen.HOME) {
        val target = if (_previousScreen.value != _currentScreen.value) _previousScreen.value else fallback
        _currentScreen.value = target
    }

    fun setLanguage(language: Language) {
        _selectedLanguage.value = language
    }

    fun setCategory(category: StoreCategory) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectStore(store: Store) {
        _previousScreen.value = _currentScreen.value
        _selectedStore.value = store
        _currentScreen.value = AppScreen.STORE_DETAIL
    }

    fun setDeliveryAddress(address: String) {
        _currentAddress.value = address
    }

    fun addSavedAddress(title: String, fullAddress: String, iconType: String = "home", coordinate: GeoCoordinate = GeoCoordinate(9.005401, 38.763611)) {
        if (title.isBlank() || fullAddress.isBlank()) return
        val newAddress = SavedAddressEntity(
            id = "addr_${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            fullAddress = fullAddress.trim(),
            latitude = coordinate.lat,
            longitude = coordinate.lng,
            iconType = iconType,
            isDefault = false
        )
        viewModelScope.launch {
            addressDao.insertAddress(newAddress)
            _currentAddress.value = newAddress.fullAddress
        }
    }

    fun setCustomerVehicleType(type: DeliveryVehicleType) {
        _customerVehicleType.value = type
    }

    fun toggleFavoriteStore(storeId: String) {
        val current = _favoriteStoreIds.value.toMutableSet()
        if (!current.add(storeId)) {
            current.remove(storeId)
        }
        _favoriteStoreIds.value = current
    }

    fun setMapCategoryFilter(category: StoreCategory) {
        _mapCategoryFilter.value = category
        val matching = CatalogRepository.stores.filter {
            category == StoreCategory.ALL || it.category == category
        }
        if (_selectedMapStore.value !in matching) {
            _selectedMapStore.value = matching.firstOrNull()
        }
    }

    fun selectMapStore(store: Store?) {
        _selectedMapStore.value = store
    }

    // Cart Management
    fun addToCart(menuItem: MenuItem, storeName: String) {
        val current = _cartItems.value.toMutableList()
        val existingIndex = current.indexOfFirst { it.menuItem.id == menuItem.id }
        if (existingIndex >= 0) {
            val item = current[existingIndex]
            current[existingIndex] = item.copy(quantity = item.quantity + 1)
        } else {
            current.add(CartItem(menuItem = menuItem, storeName = storeName, quantity = 1))
        }
        _cartItems.value = current
    }

    fun updateCartQuantity(menuItemId: String, delta: Int) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.menuItem.id == menuItemId }
        if (index >= 0) {
            val item = current[index]
            val newQty = item.quantity + delta
            if (newQty <= 0) {
                current.removeAt(index)
            } else {
                current[index] = item.copy(quantity = newQty)
            }
            _cartItems.value = current
        }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun setCourierTip(tip: Double) {
        _courierTipEtb.value = tip.coerceAtLeast(0.0)
    }

    fun setPaymentMethod(method: DeliveryPaymentMethod) {
        _selectedPaymentMethod.value = method
    }

    fun getCartSubtotal(): Double {
        return _cartItems.value.sumOf { it.menuItem.priceEtb * it.quantity }
    }

    fun getDeliveryFee(): Double {
        return if (_cartItems.value.isNotEmpty()) _customerVehicleType.value.baseFeeEtb else 0.0
    }

    fun getCartTotal(): Double {
        val subtotal = getCartSubtotal()
        val delivery = getDeliveryFee()
        return subtotal + delivery + if (subtotal > 0) _courierTipEtb.value else 0.0
    }

    private fun resolveDestinationCoordinate(addressText: String): GeoCoordinate {
        val savedMatch = _savedAddresses.value.firstOrNull {
            it.fullAddress.equals(addressText, ignoreCase = true) || addressText.contains(it.title, ignoreCase = true)
        }
        if (savedMatch != null) return GeoCoordinate(savedMatch.latitude, savedMatch.longitude)

        val landmarkMatch = CatalogRepository.addisLandmarks.firstOrNull {
            addressText.contains(it.name, ignoreCase = true) || addressText.contains(it.amharicName, ignoreCase = true)
        }
        return landmarkMatch?.coordinate ?: GeoCoordinate(8.9952, 38.7884)
    }

    // Place Restaurant/Store Order. Returns false if wallet balance is insufficient.
    fun placeOrder(paymentRef: String = "REF-${System.currentTimeMillis() % 100000}"): Boolean {
        if (_cartItems.value.isEmpty()) return false
        val total = getCartTotal()
        if (_selectedPaymentMethod.value == DeliveryPaymentMethod.WALLET && _walletBalance.value < total) {
            return false
        }

        val firstItem = _cartItems.value.first()
        val store = CatalogRepository.getStoreById(firstItem.menuItem.storeId)
            ?: CatalogRepository.stores.firstOrNull { it.name == firstItem.storeName }
        val storeName = store?.name ?: firstItem.storeName
        val originCoord = store?.coordinate ?: GeoCoordinate(9.0105, 38.7618)
        val destCoord = resolveDestinationCoordinate(_currentAddress.value)
        val summary = _cartItems.value.joinToString(", ") { "${it.menuItem.name} x${it.quantity}" }
        val deliveryFee = getDeliveryFee()

        val order = OrderEntity(
            orderId = "TRB-" + (1000..9999).random(),
            storeOrSenderName = storeName,
            itemsSummary = summary,
            totalAmountEtb = total,
            deliveryFeeEtb = deliveryFee,
            paymentMethod = _selectedPaymentMethod.value.methodKey,
            orderStatus = "status_placed",
            originLat = originCoord.lat,
            originLng = originCoord.lng,
            destinationLat = destCoord.lat,
            destinationLng = destCoord.lng,
            originAddress = store?.address ?: storeName,
            destinationAddress = _currentAddress.value,
            courierName = _driverProfile.value.fullName,
            courierPhone = _driverProfile.value.phone,
            courierPlate = _driverProfile.value.vehiclePlate,
            createdAtTimestamp = System.currentTimeMillis(),
            isExpressPackage = false,
            currentProgress = 0.05f
        )

        if (_selectedPaymentMethod.value == DeliveryPaymentMethod.WALLET) {
            _walletBalance.value = (_walletBalance.value - total).coerceAtLeast(0.0)
        }

        viewModelScope.launch {
            orderDao.insertOrder(order)
            if (_selectedPaymentMethod.value == DeliveryPaymentMethod.WALLET) {
                walletDao.insertTransaction(
                    WalletTransactionEntity(
                        transactionId = "tx_${UUID.randomUUID().toString().take(8)}",
                        title = "$storeName Order",
                        amountEtb = total,
                        isCredit = false,
                        method = "Terb Wallet",
                        timestamp = System.currentTimeMillis(),
                        referenceCode = paymentRef
                    )
                )
            }
            _activeOrder.value = order
            clearCart()
            navigateTo(AppScreen.LIVE_TRACKING)
            startTrackingSimulation(order)

            if (_isDriverOnline.value) {
                _incomingDispatchOrder.value = order
            }
        }
        return true
    }

    // Book Express Package Courier with selected vehicle and real coordinates. Returns false if wallet insufficient.
    fun bookExpressPackage(
        pickupAddr: String,
        dropoffAddr: String,
        senderPhone: String,
        receiverPhone: String,
        pkgType: PackageType,
        vehicleType: DeliveryVehicleType,
        totalPrice: Double,
        originCoord: GeoCoordinate? = null,
        destCoord: GeoCoordinate? = null,
        paymentMethod: DeliveryPaymentMethod = _selectedPaymentMethod.value
    ): Boolean {
        if (pickupAddr.isBlank() || dropoffAddr.isBlank()) return false
        if (paymentMethod == DeliveryPaymentMethod.WALLET && _walletBalance.value < totalPrice) {
            return false
        }

        val resolvedOrigin = originCoord ?: resolveDestinationCoordinate(pickupAddr)
        val resolvedDest = destCoord ?: resolveDestinationCoordinate(dropoffAddr)
        _selectedPaymentMethod.value = paymentMethod

        val order = OrderEntity(
            orderId = "PKG-" + (1000..9999).random(),
            storeOrSenderName = "Express (${vehicleType.emoji} ${vehicleType.labelEn})",
            itemsSummary = "${pkgType.name} ($senderPhone ➔ $receiverPhone)",
            totalAmountEtb = totalPrice,
            deliveryFeeEtb = totalPrice,
            paymentMethod = paymentMethod.methodKey,
            orderStatus = "status_placed",
            originLat = resolvedOrigin.lat,
            originLng = resolvedOrigin.lng,
            destinationLat = resolvedDest.lat,
            destinationLng = resolvedDest.lng,
            originAddress = pickupAddr.trim(),
            destinationAddress = dropoffAddr.trim(),
            courierName = _driverProfile.value.fullName,
            courierPhone = _driverProfile.value.phone,
            courierPlate = _driverProfile.value.vehiclePlate,
            createdAtTimestamp = System.currentTimeMillis(),
            isExpressPackage = true,
            currentProgress = 0.05f
        )

        if (paymentMethod == DeliveryPaymentMethod.WALLET) {
            _walletBalance.value = (_walletBalance.value - totalPrice).coerceAtLeast(0.0)
        }

        viewModelScope.launch {
            orderDao.insertOrder(order)
            if (paymentMethod == DeliveryPaymentMethod.WALLET) {
                walletDao.insertTransaction(
                    WalletTransactionEntity(
                        transactionId = "tx_${UUID.randomUUID().toString().take(8)}",
                        title = "Express Package (${vehicleType.emoji})",
                        amountEtb = totalPrice,
                        isCredit = false,
                        method = "Terb Wallet",
                        timestamp = System.currentTimeMillis(),
                        referenceCode = "PKG-${System.currentTimeMillis() % 100000}"
                    )
                )
            }
            _activeOrder.value = order
            navigateTo(AppScreen.LIVE_TRACKING)
            startTrackingSimulation(order)

            if (_isDriverOnline.value) {
                _incomingDispatchOrder.value = order
            }
        }
        return true
    }

    // Driver Portal Operations
    fun toggleDriverOnlineStatus() {
        _isDriverOnline.value = !_isDriverOnline.value
        _driverProfile.value = _driverProfile.value.copy(isOnline = _isDriverOnline.value)
    }

    fun updateDriverVehicle(vehicleType: DeliveryVehicleType) {
        _driverProfile.value = _driverProfile.value.copy(vehicleType = vehicleType)
    }

    fun registerDriver(profile: DriverProfile) {
        _driverProfile.value = profile
        _isDriverOnline.value = true
    }

    fun acceptIncomingDispatch() {
        val incoming = _incomingDispatchOrder.value ?: return
        _activeDriverJob.value = incoming
        _incomingDispatchOrder.value = null
        val payout = incoming.deliveryFeeEtb + 20.0
        _driverProfile.value = _driverProfile.value.copy(
            todayEarningsEtb = _driverProfile.value.todayEarningsEtb + payout,
            totalEarningsEtb = _driverProfile.value.totalEarningsEtb + payout,
            totalTrips = _driverProfile.value.totalTrips + 1
        )
    }

    fun declineIncomingDispatch() {
        _incomingDispatchOrder.value = null
    }

    fun completeActiveDriverJob() {
        _activeDriverJob.value = null
    }

    fun cashoutDriverEarnings() {
        val earned = _driverProfile.value.todayEarningsEtb
        if (earned > 0) {
            _walletBalance.value += earned
            _driverProfile.value = _driverProfile.value.copy(todayEarningsEtb = 0.0)
            viewModelScope.launch {
                walletDao.insertTransaction(
                    WalletTransactionEntity(
                        transactionId = "tx_${UUID.randomUUID().toString().take(8)}",
                        title = "Captain Earnings Cashout",
                        amountEtb = earned,
                        isCredit = true,
                        method = "Telebirr Instant",
                        timestamp = System.currentTimeMillis(),
                        referenceCode = "DRV-${(100000..999999).random()}"
                    )
                )
            }
        }
    }

    // Live Tracking Real-Time Simulation Engine
    fun startTrackingSimulation(order: OrderEntity) {
        trackingSimulationJob?.cancel()
        trackingSimulationJob = viewModelScope.launch {
            var progress = order.currentProgress
            while (isActive && progress < 1.0f) {
                delay(1400)
                progress = (progress + 0.03f).coerceAtMost(1.0f)
                val status = when {
                    progress < 0.20f -> "status_placed"
                    progress < 0.40f -> "status_preparing"
                    progress < 0.65f -> "status_picked"
                    progress < 0.95f -> "status_on_the_way"
                    else -> "status_arrived"
                }
                val updated = order.copy(
                    currentProgress = progress,
                    orderStatus = status
                )
                _activeOrder.value = updated
                orderDao.updateOrderStatus(order.orderId, status, progress)

                if (progress >= 1.0f) break
            }
        }
    }

    fun restartActiveOrderSimulation() {
        val current = _activeOrder.value ?: return
        val resetOrder = current.copy(currentProgress = 0.05f, orderStatus = "status_placed")
        _activeOrder.value = resetOrder
        viewModelScope.launch {
            orderDao.updateOrderStatus(current.orderId, "status_placed", 0.05f)
            startTrackingSimulation(resetOrder)
        }
    }

    fun selectOrderForTracking(order: OrderEntity) {
        _activeOrder.value = order
        navigateTo(AppScreen.LIVE_TRACKING)
        if (order.orderStatus != "status_arrived") {
            startTrackingSimulation(order)
        }
    }

    fun topUpWallet(amount: Double, method: String) {
        if (amount <= 0.0) return
        _walletBalance.value += amount
        viewModelScope.launch {
            val tx = WalletTransactionEntity(
                transactionId = "tx_${UUID.randomUUID().toString().take(8)}",
                title = "$method Top-Up",
                amountEtb = amount,
                isCredit = true,
                method = method,
                timestamp = System.currentTimeMillis(),
                referenceCode = "TLB-${(100000..999999).random()}"
            )
            walletDao.insertTransaction(tx)
        }
    }

    fun redeemPromoCode(rawCode: String): PromoResult {
        val code = rawCode.trim().uppercase()
        if (code != "TERBFAST" && code != "ADDIS2026") {
            return PromoResult.INVALID
        }
        if (_redeemedPromoCodes.value.contains(code)) {
            return PromoResult.ALREADY_USED
        }
        _redeemedPromoCodes.value = _redeemedPromoCodes.value + code
        topUpWallet(100.0, "Promo ($code)")
        return PromoResult.SUCCESS
    }

    fun sendChannelMessage(channel: ChatChannel, text: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val timeNow = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            sender = "Me",
            text = cleanText,
            isFromUser = true,
            time = timeNow
        )
        appendMessage(channel, userMsg)

        viewModelScope.launch {
            delay(1100)
            val reply = when (channel) {
                ChatChannel.DRIVER -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = _activeOrder.value?.courierName ?: "Abebe Kebede",
                    text = if (_selectedLanguage.value == Language.AMHARIC) {
                        "እሺ ተረድቻለሁ፣ አሁን እየመጣሁ ነው! 👍"
                    } else {
                        "Got it, thanks! I am on my way to you now. 👍"
                    },
                    isFromUser = false,
                    time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                )
                ChatChannel.SUPPORT -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = "Sara (Terb Care)",
                    text = if (_selectedLanguage.value == Language.AMHARIC) {
                        "እናመሰግናለን! ጥያቄዎን ተመልክተን ወዲያውኑ ምላሽ እንሰጣለን።"
                    } else {
                        "Thanks for reaching out! Our Addis care team is checking your request now."
                    },
                    isFromUser = false,
                    time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                )
                ChatChannel.KITCHEN -> ChatMessage(
                    id = UUID.randomUUID().toString(),
                    sender = _activeOrder.value?.storeOrSenderName ?: "Store Kitchen",
                    text = if (_selectedLanguage.value == Language.AMHARIC) {
                        "ትዕዛዝዎን በጥንቃቄ እያዘጋጀን ነው፣ እናመሰግናለን!"
                    } else {
                        "Received! Our kitchen team is handling your note with care."
                    },
                    isFromUser = false,
                    time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                )
            }
            appendMessage(channel, reply)
        }
    }

    private fun appendMessage(channel: ChatChannel, message: ChatMessage) {
        val currentMap = _channelMessages.value.toMutableMap()
        val list = currentMap[channel].orEmpty() + message
        currentMap[channel] = list
        _channelMessages.value = currentMap
    }
}
