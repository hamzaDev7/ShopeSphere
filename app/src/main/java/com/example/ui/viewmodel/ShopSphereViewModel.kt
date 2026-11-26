package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ThemePreferences
import com.example.data.model.Address
import com.example.data.model.AuditLog
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.LedgerEntry
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PayoutRequest
import com.example.data.model.PlatformSetting
import com.example.data.model.Product
import com.example.data.model.Review
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.Vendor
import com.example.data.model.VendorApplicationStatus
import com.example.data.model.VendorOrder
import com.example.data.model.WishlistItem
import com.example.data.remote.MarketplaceRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WorkspaceMode(val label: String) {
    CUSTOMER("Shop"),
    VENDOR("Seller"),
    ADMIN("Admin")
}

class ShopSphereViewModel(
    private val repository: MarketplaceRepository,
    private val themePreferences: ThemePreferences,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "ShopSphereVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _workspaceMode = MutableStateFlow(WorkspaceMode.CUSTOMER)
    val workspaceMode: StateFlow<WorkspaceMode> = _workspaceMode.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private val _selectedProductIdForReviews = MutableStateFlow<String?>(null)

    val darkModeEnabled: StateFlow<Boolean> = themePreferences.darkModeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = false
    )

    val activeCity: StateFlow<String> = themePreferences.activeCityFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = "Lahore, Punjab"
    )

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<T>.safeState(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error in stream $label", firestoreError ?: error)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = initial
        )

    // Profile & Role Authorization
    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(currentUserId).safeState(null, "userProfile")

    val isAdminAuthorized: StateFlow<Boolean> = userProfile.map { profile ->
        val firebaseUser = Firebase.auth.currentUser
        val isBootstrap = firebaseUser != null &&
            firebaseUser.email.equals(MarketplaceRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) &&
            firebaseUser.isEmailVerified
        isBootstrap || profile?.parsedRole == UserRole.ADMIN
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    // Marketplace Catalog Streams
    val categoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeCategories(currentUserId).toUiState("categories")

    val banners: StateFlow<List<Banner>> =
        repository.observeBanners(currentUserId).safeState(emptyList(), "banners")

    val approvedVendors: StateFlow<List<Vendor>> =
        repository.observeApprovedVendors(currentUserId).safeState(emptyList(), "vendors")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeApprovedProducts(currentUserId).toUiState("products")

    val coupons: StateFlow<List<Coupon>> =
        repository.observeActiveCoupons(currentUserId).safeState(emptyList(), "coupons")

    val platformSettings: StateFlow<PlatformSetting> =
        repository.observePlatformSettings(currentUserId).safeState(PlatformSetting(), "settings")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedProductReviews: StateFlow<List<Review>> =
        _selectedProductIdForReviews.flatMapLatest { prodId ->
            if (prodId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeProductReviews(prodId, currentUserId)
        }.safeState(emptyList(), "reviews")

    // Customer Scoped Streams
    val addresses: StateFlow<List<Address>> =
        repository.observeAddresses(currentUserId).safeState(emptyList(), "addresses")

    val cartItems: StateFlow<List<CartItem>> =
        repository.observeCart(currentUserId).safeState(emptyList(), "cart")

    val wishlistItems: StateFlow<List<WishlistItem>> =
        repository.observeWishlist(currentUserId).safeState(emptyList(), "wishlist")

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).toUiState("customerOrders")

    val customerVendorOrders: StateFlow<List<VendorOrder>> =
        repository.observeCustomerVendorOrders(currentUserId).safeState(emptyList(), "customerVendorOrders")

    // Vendor Scoped Streams
    val myVendors: StateFlow<List<Vendor>> =
        repository.observeMyVendors(currentUserId).safeState(emptyList(), "myVendors")

    val myVendorProducts: StateFlow<List<Product>> =
        repository.observeVendorProducts(currentUserId).safeState(emptyList(), "myVendorProducts")

    val myVendorOrders: StateFlow<List<VendorOrder>> =
        repository.observeVendorOrdersForSeller(currentUserId).safeState(emptyList(), "myVendorOrders")

    val myVendorLedger: StateFlow<List<LedgerEntry>> =
        repository.observeVendorLedger(currentUserId).safeState(emptyList(), "myVendorLedger")

    val myVendorPayouts: StateFlow<List<PayoutRequest>> =
        repository.observeVendorPayouts(currentUserId).safeState(emptyList(), "myVendorPayouts")

    // Admin Streams (ONLY subscribed when authorized as Admin!)
    @OptIn(ExperimentalCoroutinesApi::class)
    val adminVendors: StateFlow<List<Vendor>> = isAdminAuthorized.flatMapLatest { admin ->
        if (admin) repository.observeAllVendorsAdmin(currentUserId) else flowOf(emptyList())
    }.safeState(emptyList(), "adminVendors")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminProducts: StateFlow<List<Product>> = isAdminAuthorized.flatMapLatest { admin ->
        if (admin) repository.observeAllProductsAdmin(currentUserId) else flowOf(emptyList())
    }.safeState(emptyList(), "adminProducts")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminOrders: StateFlow<List<Order>> = isAdminAuthorized.flatMapLatest { admin ->
        if (admin) repository.observeAllOrdersAdmin(currentUserId) else flowOf(emptyList())
    }.safeState(emptyList(), "adminOrders")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminVendorOrders: StateFlow<List<VendorOrder>> = isAdminAuthorized.flatMapLatest { admin ->
        if (admin) repository.observeAllVendorOrdersAdmin(currentUserId) else flowOf(emptyList())
    }.safeState(emptyList(), "adminVendorOrders")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminPayouts: StateFlow<List<PayoutRequest>> = isAdminAuthorized.flatMapLatest { admin ->
        if (admin) repository.observeAllPayoutsAdmin(currentUserId) else flowOf(emptyList())
    }.safeState(emptyList(), "adminPayouts")

    @OptIn(ExperimentalCoroutinesApi::class)
    val adminAuditLogs: StateFlow<List<AuditLog>> = isAdminAuthorized.flatMapLatest { admin ->
        if (admin) repository.observeAuditLogsAdmin(currentUserId) else flowOf(emptyList())
    }.safeState(emptyList(), "adminAuditLogs")

    init {
        val currentFirebaseUser = Firebase.auth.currentUser
        if (currentFirebaseUser != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(currentFirebaseUser)
            }
        }
    }

    fun selectWorkspaceMode(mode: WorkspaceMode) {
        if (mode == WorkspaceMode.ADMIN && !isAdminAuthorized.value) {
            emitMessage("Admin access requires an authorized administrator account.")
            return
        }
        _workspaceMode.value = mode
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setDarkMode(enabled) }
    }

    fun setActiveCity(city: String) {
        viewModelScope.launch { themePreferences.setActiveCity(city) }
    }

    fun watchProductReviews(productId: String) {
        _selectedProductIdForReviews.value = productId
    }

    fun emitMessage(msg: String) {
        _snackbarEvents.tryEmit(msg)
    }

    private fun runAction(
        successMessage: String? = null,
        onSuccess: (() -> Unit)? = null,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = block()
            _busyAction.value = false
            result.fold(
                onSuccess = {
                    if (successMessage != null) emitMessage(successMessage)
                    onSuccess?.invoke()
                },
                onFailure = { error ->
                    emitMessage(error.localizedMessage ?: "Action could not be completed")
                }
            )
        }
    }

    // Customer Actions
    fun updateProfile(name: String, phone: String) =
        runAction("Profile updated") { repository.updateUserProfile(name, phone) }

    fun addAddress(
        label: String,
        recipientName: String,
        phone: String,
        street: String,
        city: String,
        province: String,
        postalCode: String,
        makeDefault: Boolean
    ) = runAction("Delivery address saved") {
        repository.saveAddress(label, recipientName, phone, street, city, province, postalCode, makeDefault)
    }

    fun deleteAddress(addressId: String) =
        runAction("Address removed") { repository.deleteAddress(addressId) }

    fun addToCart(product: Product, size: String, color: String, quantity: Int = 1) =
        runAction("Added ${product.name} to bag") {
            repository.addToCart(product, size, color, quantity)
        }

    fun updateCartQuantity(itemId: String, newQty: Int) =
        runAction { repository.updateCartItemQuantity(itemId, newQty) }

    fun toggleCartSelected(itemId: String, selected: Boolean) =
        runAction { repository.toggleCartItemSelected(itemId, selected) }

    fun removeCartItem(itemId: String) =
        runAction("Removed from cart") { repository.removeCartItem(itemId) }

    fun toggleWishlist(product: Product, saved: Boolean) =
        runAction(if (saved) "Removed from wishlist" else "Saved to wishlist") {
            repository.toggleWishlist(product, saved)
        }

    fun submitReview(productId: String, rating: Int, comment: String) =
        runAction("Thank you for your review") {
            repository.submitReview(productId, rating, comment)
        }

    fun placeOrder(
        selectedItems: List<CartItem>,
        address: Address,
        paymentMethod: PaymentMethod,
        expressDelivery: Boolean,
        coupon: Coupon?,
        onOrderCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.placeMultiVendorOrder(
                selectedItems = selectedItems,
                address = address,
                paymentMethod = paymentMethod,
                expressDelivery = expressDelivery,
                appliedCoupon = coupon,
                settings = platformSettings.value
            )
            _busyAction.value = false
            result.fold(
                onSuccess = { orderId ->
                    emitMessage("Order placed! Split across ${selectedItems.map { it.vendorId }.distinct().size} vendor(s).")
                    onOrderCreated(orderId)
                },
                onFailure = { err ->
                    emitMessage(err.localizedMessage ?: "Checkout failed")
                }
            )
        }
    }

    fun cancelOrder(orderId: String, vendorOrderIds: List<String>) =
        runAction("Order cancelled") { repository.cancelCustomerOrder(orderId, vendorOrderIds) }

    fun requestReturn(orderId: String, vendorOrderIds: List<String>) =
        runAction("Return request submitted") { repository.requestOrderReturn(orderId, vendorOrderIds) }

    // Vendor Actions
    fun applyAsVendor(
        storeName: String,
        description: String,
        city: String,
        province: String,
        category: String
    ) = runAction("Seller application submitted for admin review") {
        repository.submitVendorApplication(storeName, description, city, province, category)
    }

    fun addVendorProduct(
        vendor: Vendor,
        name: String,
        brand: String,
        description: String,
        material: String,
        categoryId: String,
        categoryName: String,
        sku: String,
        imageKey: String,
        pricePkr: Double,
        originalPricePkr: Double,
        stock: Int,
        sizes: List<String>,
        colors: List<String>
    ) = runAction(
        if (isAdminAuthorized.value) "Product published live to catalog" else "Product submitted for admin approval"
    ) {
        repository.createVendorProduct(
            vendor = vendor,
            name = name,
            brand = brand,
            description = description,
            material = material,
            categoryId = categoryId,
            categoryName = categoryName,
            sku = sku,
            imageKey = imageKey,
            pricePkr = pricePkr,
            originalPricePkr = originalPricePkr,
            stock = stock,
            sizes = sizes,
            colors = colors,
            asAdmin = isAdminAuthorized.value
        )
    }

    fun updateProductStockPrice(productId: String, price: Double, originalPrice: Double, stock: Int) =
        runAction("Inventory & pricing updated") {
            repository.updateProductInventoryAndPrice(productId, price, originalPrice, stock)
        }

    fun advanceVendorOrder(vendorOrder: VendorOrder, nextStatus: OrderStatus, tracking: String?) =
        runAction("Shipment updated to ${nextStatus.label}") {
            repository.updateVendorOrderFulfillment(vendorOrder, nextStatus, tracking)
        }

    fun requestPayout(vendor: Vendor, amountPkr: Double, bankLabel: String) =
        runAction("Payout request submitted for verification") {
            repository.requestVendorPayout(vendor, amountPkr, bankLabel)
        }

    // Admin Actions
    fun adminUpdateVendor(
        vendor: Vendor,
        status: VendorApplicationStatus,
        commissionRate: Double,
        rejectionReason: String? = null
    ) = runAction("${vendor.storeName} marked ${status.label}") {
        repository.adminUpdateVendorStatus(
            vendor = vendor,
            status = status.name,
            active = status == VendorApplicationStatus.APPROVED,
            commissionRate = commissionRate,
            rejectionReason = rejectionReason
        )
    }

    fun adminModerateProduct(product: Product, status: String, featured: Boolean) =
        runAction("${product.name} updated ($status)") {
            repository.adminModerateProduct(product, status, featured)
        }

    fun adminUpdateOrderStatus(order: Order, status: OrderStatus, paymentStatus: String) =
        runAction("${order.orderNumber} updated to ${status.label}") {
            repository.adminSyncOrderStatus(order, status, paymentStatus)
        }

    fun adminProcessPayout(payout: PayoutRequest, status: String, ref: String?, reason: String?) =
        runAction("Payout ${status.lowercase()}") {
            repository.adminProcessPayout(payout, status, ref, reason)
        }

    fun adminSaveSettings(
        commissionRate: Double,
        standardShipping: Double,
        expressShipping: Double,
        codEnabled: Boolean,
        jazzCashEnabled: Boolean,
        easypaisaEnabled: Boolean
    ) = runAction("Platform settings saved") {
        repository.adminSavePlatformSettings(
            defaultCommissionRate = commissionRate,
            standardShippingPkr = standardShipping,
            expressShippingPkr = expressShipping,
            codEnabled = codEnabled,
            jazzCashEnabled = jazzCashEnabled,
            easypaisaEnabled = easypaisaEnabled
        )
    }

    fun seedDemoMarketplace() = runAction("ShopSphere catalog seeded to Firestore!") {
        repository.seedMarketplaceCatalog()
    }
}
