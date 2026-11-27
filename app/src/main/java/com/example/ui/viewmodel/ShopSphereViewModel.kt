package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ThemePreferences
import com.example.data.model.Address
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderReceiptSnapshot
import com.example.data.model.PendingSignUpData
import com.example.data.model.PlatformSetting
import com.example.data.model.Product
import com.example.data.model.Review
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.Vendor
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

class ShopSphereViewModel(
    private val repository: MarketplaceRepository,
    private val themePreferences: ThemePreferences,
    private val currentUserId: String,
    pendingSignUpData: PendingSignUpData? = null
) : ViewModel() {

    private companion object {
        const val TAG = "ShopSphereVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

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

    val orderAlertsEnabled: StateFlow<Boolean> = themePreferences.orderAlertsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = true
    )

    val promoAlertsEnabled: StateFlow<Boolean> = themePreferences.promoAlertsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = true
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

    // Profile & Catalog Bootstrap Authorization
    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(currentUserId).safeState(null, "userProfile")

    val canSeedEmptyCatalog: StateFlow<Boolean> = userProfile.map { profile ->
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

    val wishlistItems: StateFlow<List<WishlistItem>> =
        repository.observeWishlist(currentUserId).safeState(emptyList(), "wishlist")

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).toUiState("customerOrders")

    val customerVendorOrders: StateFlow<List<VendorOrder>> =
        repository.observeCustomerVendorOrders(currentUserId).safeState(emptyList(), "customerVendorOrders")

    // Store Builder Applications submitted by this user (managed in upcoming Seller/Admin companion app)
    val myStoreApplications: StateFlow<List<Vendor>> =
        repository.observeMyVendors(currentUserId).safeState(emptyList(), "myStoreApplications")

    // Help & Support Tickets submitted by this user
    val supportTickets: StateFlow<List<SupportTicket>> =
        repository.observeSupportTickets(currentUserId).safeState(emptyList(), "supportTickets")

    init {
        val currentFirebaseUser = Firebase.auth.currentUser
        if (currentFirebaseUser != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(currentFirebaseUser, pendingSignUpData)
                if (pendingSignUpData != null && pendingSignUpData.city.isNotBlank()) {
                    val cityLabel = listOf(pendingSignUpData.city, pendingSignUpData.province)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")
                    if (cityLabel.isNotBlank()) {
                        themePreferences.setActiveCity(cityLabel)
                    }
                }
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setDarkMode(enabled) }
    }

    fun setActiveCity(city: String) {
        viewModelScope.launch { themePreferences.setActiveCity(city) }
    }

    fun setOrderAlerts(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setOrderAlerts(enabled) }
    }

    fun setPromoAlerts(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setPromoAlerts(enabled) }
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

    // Profile & Settings Actions
    fun updateProfile(
        displayName: String,
        phone: String,
        city: String,
        province: String,
        bio: String,
        gender: String,
        dateOfBirth: String,
        photoUrl: String? = null,
        onSaved: () -> Unit = {}
    ) = runAction("Profile updated successfully", onSuccess = onSaved) {
        if (city.isNotBlank()) {
            val formatted = listOf(city.trim(), province.trim()).filter { it.isNotBlank() }.joinToString(", ")
            themePreferences.setActiveCity(formatted)
        }
        repository.updateUserProfile(
            displayName = displayName,
            phone = phone,
            city = city,
            province = province,
            bio = bio,
            gender = gender,
            dateOfBirth = dateOfBirth,
            photoUrl = photoUrl
        )
    }

    fun updateProfilePhoto(photoDataUri: String) =
        runAction("Profile photo updated") { repository.updateUserPhoto(photoDataUri) }

    // Support Tickets
    fun submitSupportTicket(
        category: String,
        subject: String,
        message: String,
        onSubmitted: () -> Unit = {}
    ) = runAction("Support ticket submitted! Our team will respond soon.", onSuccess = onSubmitted) {
        repository.submitSupportTicket(category, subject, message)
    }

    // Store Builder (Managed by future Seller & Admin Companion App)
    fun buildStoreApplication(
        storeName: String,
        description: String,
        city: String,
        province: String,
        category: String,
        supportPhone: String,
        logoData: String,
        onSubmitted: () -> Unit = {}
    ) = runAction("Store application created! Manage it in the upcoming Seller Companion App.", onSuccess = onSubmitted) {
        repository.submitVendorApplication(
            storeName = storeName,
            description = description,
            city = city,
            province = province,
            businessCategory = category,
            supportPhone = supportPhone,
            logoData = logoData
        )
    }

    // Customer Shopping Actions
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
        expressDelivery: Boolean,
        coupon: Coupon?,
        onOrderCreated: (OrderReceiptSnapshot) -> Unit
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val result = repository.placeMultiVendorOrder(
                selectedItems = selectedItems,
                address = address,
                expressDelivery = expressDelivery,
                appliedCoupon = coupon,
                settings = platformSettings.value
            )
            _busyAction.value = false
            result.fold(
                onSuccess = { receipt ->
                    emitMessage("Order placed! Receipt ${receipt.receiptNumber} & Tracking ${receipt.trackingNumber} generated.")
                    onOrderCreated(receipt)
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

    fun seedDemoMarketplace() = runAction("ShopSphere catalog loaded!") {
        repository.seedMarketplaceCatalog()
    }
}
