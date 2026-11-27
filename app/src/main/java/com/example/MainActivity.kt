package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutFromShopSphere
import com.example.data.local.ThemePreferences
import com.example.data.model.Coupon
import com.example.data.model.OrderReceiptSnapshot
import com.example.data.model.PendingSignUpData
import com.example.data.remote.MarketplaceRepository
import com.example.ui.customer.CartScreen
import com.example.ui.customer.CatalogScreen
import com.example.ui.customer.CheckoutScreen
import com.example.ui.customer.CollectedInfoScreen
import com.example.ui.customer.CustomerHomeScreen
import com.example.ui.customer.CustomerOrdersScreen
import com.example.ui.customer.EditProfileScreen
import com.example.ui.customer.HelpAndSupportScreen
import com.example.ui.customer.MissingProductFeedbackScreen
import com.example.ui.customer.NotificationsScreen
import com.example.ui.customer.OrderReceiptScreen
import com.example.ui.customer.OrderTrackingHubScreen
import com.example.ui.customer.PrivacyPolicyScreen
import com.example.ui.customer.ProductDetailScreen
import com.example.ui.customer.ProfileScreen
import com.example.ui.customer.SettingsScreen
import com.example.ui.customer.StoreBuilderScreen
import com.example.ui.customer.TermsAndConditionsScreen
import com.example.ui.customer.TrackOrderScreen
import com.example.ui.customer.VendorStorefrontScreen
import com.example.ui.customer.WishlistScreen
import com.example.ui.customer.buildOrderReceiptFromOrder
import com.example.ui.theme.ShopSphereTheme
import com.example.ui.viewmodel.CartEvent
import com.example.ui.viewmodel.CartViewModel
import com.example.ui.viewmodel.ShopSphereViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.ShopNotificationHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class CustomerTab(val label: String, val icon: ImageVector, val tag: String) {
    HOME("Home", Icons.Rounded.Home, "nav_home"),
    CATEGORIES("Categories", Icons.Rounded.Category, "nav_categories"),
    WISHLIST("Wishlist", Icons.Rounded.Favorite, "nav_wishlist"),
    CART("Cart", Icons.Rounded.ShoppingCart, "nav_cart"),
    PROFILE("Profile", Icons.Rounded.Person, "nav_profile")
}

private sealed interface CustomerOverlay {
    data class ProductDetail(val productId: String) : CustomerOverlay
    data class VendorStorefront(val vendorId: String) : CustomerOverlay
    data class Checkout(val coupon: Coupon?) : CustomerOverlay
    data class OrderReceipt(val receipt: OrderReceiptSnapshot) : CustomerOverlay
    data object Orders : CustomerOverlay
    data object TrackingHub : CustomerOverlay
    data class TrackOrder(val orderId: String) : CustomerOverlay
    data object Notifications : CustomerOverlay
    data class MissingProductFeedback(val initialQuery: String = "") : CustomerOverlay
    data object Settings : CustomerOverlay
    data object EditProfile : CustomerOverlay
    data object CollectedInfo : CustomerOverlay
    data object StoreBuilder : CustomerOverlay
    data object HelpSupport : CustomerOverlay
    data object Terms : CustomerOverlay
    data object Privacy : CustomerOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ShopNotificationHelper.ensureNotificationChannels(this)
        setContent {
            ShopSphereRoot()
        }
    }
}

@Composable
private fun ShopSphereRoot() {
    val context = LocalContext.current.applicationContext
    val themePreferences = remember(context) { ThemePreferences(context) }
    val darkMode by themePreferences.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingSignUp by remember { mutableStateOf<PendingSignUpData?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    ShopSphereTheme(darkTheme = darkMode) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { signUpData ->
                    pendingSignUp = signUpData
                    currentUser = Firebase.auth.currentUser
                }
            )
        } else {
            key(user.uid) {
                val signUpSnapshot = remember(user.uid) { pendingSignUp }
                val sharedRepository = remember(user.uid) {
                    val databaseId = context.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    MarketplaceRepository(firestore, Firebase.auth)
                }
                val viewModel: ShopSphereViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            ShopSphereViewModel(
                                repository = sharedRepository,
                                themePreferences = themePreferences,
                                currentUserId = user.uid,
                                pendingSignUpData = signUpSnapshot
                            )
                        }
                    }
                )
                val cartViewModel: CartViewModel = viewModel(
                    key = "cart_${user.uid}",
                    factory = viewModelFactory {
                        initializer {
                            CartViewModel(
                                cartRepository = sharedRepository,
                                currentUserId = user.uid
                            )
                        }
                    }
                )
                AuthenticatedCustomerApp(
                    viewModel = viewModel,
                    cartViewModel = cartViewModel,
                    onSignedOut = {
                        pendingSignUp = null
                        currentUser = null
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedCustomerApp(
    viewModel: ShopSphereViewModel,
    cartViewModel: CartViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.systemNotificationEvents.collect { event ->
            ShopNotificationHelper.showSystemNotification(
                context = context,
                type = event.type,
                title = event.title,
                message = event.message
            )
        }
    }

    LaunchedEffect(cartViewModel) {
        cartViewModel.events.collect { event ->
            when (event) {
                is CartEvent.ShowSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = if (event.allowUndo) "Undo" else null,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed && event.allowUndo) {
                        cartViewModel.undoLastRemove()
                    }
                }
            }
        }
    }

    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkModeEnabled.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val orderAlerts by viewModel.orderAlertsEnabled.collectAsStateWithLifecycle()
    val promoAlerts by viewModel.promoAlertsEnabled.collectAsStateWithLifecycle()
    val reviewAlerts by viewModel.reviewAlertsEnabled.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val canSeedEmptyCatalog by viewModel.canSeedEmptyCatalog.collectAsStateWithLifecycle()

    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val approvedVendors by viewModel.approvedVendors.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
    val selectedProductReviews by viewModel.selectedProductReviews.collectAsStateWithLifecycle()

    val addresses by viewModel.addresses.collectAsStateWithLifecycle()
    val cartState by cartViewModel.uiState.collectAsStateWithLifecycle()
    val wishlistItems by viewModel.wishlistItems.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val customerVendorOrders by viewModel.customerVendorOrders.collectAsStateWithLifecycle()
    val myStores by viewModel.myStoreApplications.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val productRequests by viewModel.productRequests.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    LaunchedEffect(settings.standardShippingPkr) {
        cartViewModel.syncShippingRate(settings.standardShippingPkr)
    }

    val allProducts = remember(productsState) { (productsState as? UiState.Success)?.data.orEmpty() }
    val allCategories = remember(categoriesState) { (categoriesState as? UiState.Success)?.data.orEmpty() }
    val allCustomerOrders = remember(customerOrdersState) { (customerOrdersState as? UiState.Success)?.data.orEmpty() }
    val wishlistIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
    val cartBadgeCount = cartState.totalItemCount

    var activeTab by remember { mutableStateOf(CustomerTab.HOME) }
    var catalogInitialCategory by remember { mutableStateOf<String?>(null) }
    var overlayStack by remember { mutableStateOf<List<CustomerOverlay>>(emptyList()) }
    var showCityPicker by remember { mutableStateOf(false) }

    fun pushOverlay(overlay: CustomerOverlay) {
        overlayStack = overlayStack + overlay
    }

    fun popOverlay() {
        if (overlayStack.isNotEmpty()) {
            overlayStack = overlayStack.dropLast(1)
        }
    }

    fun clearOverlays() {
        overlayStack = emptyList()
    }

    val currentOverlay = overlayStack.lastOrNull()

    BackHandler(enabled = overlayStack.isNotEmpty() || activeTab != CustomerTab.HOME) {
        when {
            overlayStack.isNotEmpty() -> popOverlay()
            activeTab != CustomerTab.HOME -> activeTab = CustomerTab.HOME
        }
    }

    val showBottomBar = currentOverlay == null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    CustomerTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (tab == CustomerTab.CATEGORIES && activeTab != CustomerTab.CATEGORIES) {
                                    catalogInitialCategory = null
                                }
                                activeTab = tab
                            },
                            modifier = Modifier.testTag(tab.tag),
                            icon = {
                                if (tab == CustomerTab.CART && cartBadgeCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge { Text(cartBadgeCount.coerceAtMost(99).toString()) }
                                        }
                                    ) {
                                        Icon(imageVector = tab.icon, contentDescription = tab.label)
                                    }
                                } else {
                                    Icon(imageVector = tab.icon, contentDescription = tab.label)
                                }
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val handlesOwnStatusBar =
            (currentOverlay == null && activeTab == CustomerTab.HOME) ||
                currentOverlay is CustomerOverlay.ProductDetail
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (handlesOwnStatusBar) Modifier else Modifier.statusBarsPadding())
        ) {
            when (val overlay = currentOverlay) {
                is CustomerOverlay.ProductDetail -> {
                    val product = allProducts.firstOrNull { it.id == overlay.productId }
                    if (product != null) {
                        val vendor = approvedVendors.firstOrNull { it.id == product.vendorId }
                        val hasPurchased = remember(allCustomerOrders, customerVendorOrders, product.name) {
                            allCustomerOrders.any { it.primaryItemName.equals(product.name, ignoreCase = true) } ||
                                customerVendorOrders.any {
                                    it.primaryItemName.equals(product.name, ignoreCase = true) ||
                                        it.itemsSummary.contains(product.name, ignoreCase = true)
                                }
                        }
                        ProductDetailScreen(
                            product = product,
                            vendor = vendor,
                            reviews = selectedProductReviews,
                            isWishlisted = wishlistIds.contains(product.id),
                            hasPurchasedProduct = hasPurchased,
                            onWatchReviews = { viewModel.watchProductReviews(it) },
                            onBack = { popOverlay() },
                            onCartClick = {
                                clearOverlays()
                                activeTab = CustomerTab.CART
                            },
                            onWishlistToggle = {
                                viewModel.toggleWishlist(product, wishlistIds.contains(product.id))
                            },
                            onVisitStore = { store ->
                                pushOverlay(CustomerOverlay.VendorStorefront(store.id))
                            },
                            onAddToBag = { size, color ->
                                cartViewModel.addItem(product, size, color, 1)
                            },
                            onBuyNow = { size, color ->
                                cartViewModel.addItem(product, size, color, 1)
                                clearOverlays()
                                activeTab = CustomerTab.CART
                            },
                            onSubmitReview = { rating, comment, photoUri, honestTag, quality, delivery ->
                                viewModel.submitReview(
                                    productId = product.id,
                                    productName = product.name,
                                    rating = rating,
                                    comment = comment,
                                    photoDataUri = photoUri,
                                    verifiedPurchase = hasPurchased,
                                    honestRatingTag = honestTag,
                                    qualityScore = quality,
                                    deliveryScore = delivery
                                )
                            },
                            onReviewError = { msg -> viewModel.emitMessage(msg) }
                        )
                    } else {
                        LaunchedEffect(overlay.productId) { popOverlay() }
                    }
                }

                is CustomerOverlay.VendorStorefront -> {
                    val vendor = approvedVendors.firstOrNull { it.id == overlay.vendorId }
                    if (vendor != null) {
                        VendorStorefrontScreen(
                            vendor = vendor,
                            products = allProducts,
                            wishlistProductIds = wishlistIds,
                            onBack = { popOverlay() },
                            onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                            onWishlistToggle = { prod, saved -> viewModel.toggleWishlist(prod, saved) },
                            onQuickAdd = { prod -> cartViewModel.addItem(prod) }
                        )
                    } else {
                        LaunchedEffect(overlay.vendorId) { popOverlay() }
                    }
                }

                is CustomerOverlay.Checkout -> {
                    val selectedCartItems = cartState.selectedItems
                    CheckoutScreen(
                        selectedItems = selectedCartItems,
                        addresses = addresses,
                        appliedCoupon = overlay.coupon,
                        settings = settings,
                        busy = busyAction,
                        defaultRecipientName = userProfile?.displayName ?: Firebase.auth.currentUser?.displayName.orEmpty(),
                        onBack = { popOverlay() },
                        onAddAddress = { label, recipient, phone, street, city, province, postal, isDefault ->
                            viewModel.addAddress(label, recipient, phone, street, city, province, postal, isDefault)
                        },
                        onConfirmOrder = { address, express ->
                            viewModel.placeOrder(
                                selectedItems = selectedCartItems,
                                address = address,
                                expressDelivery = express,
                                coupon = overlay.coupon,
                                onOrderCreated = { receipt ->
                                    cartViewModel.clearCoupon()
                                    overlayStack = listOf(
                                        CustomerOverlay.Orders,
                                        CustomerOverlay.OrderReceipt(receipt)
                                    )
                                }
                            )
                        }
                    )
                }

                is CustomerOverlay.OrderReceipt -> {
                    OrderReceiptScreen(
                        receipt = overlay.receipt,
                        onBack = { popOverlay() },
                        onTrackOrder = {
                            pushOverlay(CustomerOverlay.TrackOrder(overlay.receipt.orderId))
                        },
                        onContinueShopping = {
                            clearOverlays()
                            activeTab = CustomerTab.HOME
                        },
                        onCopiedMessage = { msg -> viewModel.emitMessage(msg) }
                    )
                }

                is CustomerOverlay.Orders -> {
                    CustomerOrdersScreen(
                        ordersState = customerOrdersState,
                        vendorOrders = customerVendorOrders,
                        onBack = { popOverlay() },
                        onOrderClick = { order -> pushOverlay(CustomerOverlay.TrackOrder(order.id)) },
                        onViewReceipt = { order ->
                            pushOverlay(
                                CustomerOverlay.OrderReceipt(
                                    buildOrderReceiptFromOrder(order, customerVendorOrders)
                                )
                            )
                        },
                        onExploreCatalog = {
                            clearOverlays()
                            activeTab = CustomerTab.CATEGORIES
                        }
                    )
                }

                is CustomerOverlay.TrackOrder -> {
                    val order = allCustomerOrders.firstOrNull { it.id == overlay.orderId }
                    if (order != null) {
                        val relatedSubOrders = customerVendorOrders.filter { it.parentOrderId == order.id }
                        TrackOrderScreen(
                            order = order,
                            vendorOrders = customerVendorOrders,
                            onBack = { popOverlay() },
                            onGoHome = {
                                clearOverlays()
                                activeTab = CustomerTab.HOME
                            },
                            onViewReceipt = {
                                pushOverlay(
                                    CustomerOverlay.OrderReceipt(
                                        buildOrderReceiptFromOrder(order, customerVendorOrders)
                                    )
                                )
                            },
                            onCopiedMessage = { msg -> viewModel.emitMessage(msg) },
                            onCancelOrder = {
                                viewModel.cancelOrder(order.id, relatedSubOrders.map { it.id })
                            },
                            onRequestReturn = {
                                viewModel.requestReturn(order.id, relatedSubOrders.map { it.id })
                            }
                        )
                    } else {
                        CustomerOrdersScreen(
                            ordersState = customerOrdersState,
                            vendorOrders = customerVendorOrders,
                            onBack = { popOverlay() },
                            onOrderClick = { o -> pushOverlay(CustomerOverlay.TrackOrder(o.id)) },
                            onViewReceipt = { o ->
                                pushOverlay(
                                    CustomerOverlay.OrderReceipt(
                                        buildOrderReceiptFromOrder(o, customerVendorOrders)
                                    )
                                )
                            },
                            onExploreCatalog = {
                                clearOverlays()
                                activeTab = CustomerTab.CATEGORIES
                            }
                        )
                    }
                }

                is CustomerOverlay.TrackingHub -> {
                    OrderTrackingHubScreen(
                        orders = allCustomerOrders,
                        vendorOrders = customerVendorOrders,
                        onBack = { popOverlay() },
                        onOpenOrderDetail = { order -> pushOverlay(CustomerOverlay.TrackOrder(order.id)) },
                        onOpenReceipt = { order ->
                            pushOverlay(
                                CustomerOverlay.OrderReceipt(
                                    buildOrderReceiptFromOrder(order, customerVendorOrders)
                                )
                            )
                        },
                        onExploreCatalog = {
                            clearOverlays()
                            activeTab = CustomerTab.CATEGORIES
                        },
                        onCopiedMessage = { msg -> viewModel.emitMessage(msg) }
                    )
                }

                is CustomerOverlay.MissingProductFeedback -> {
                    MissingProductFeedbackScreen(
                        existingRequests = productRequests,
                        busy = busyAction,
                        initialQuery = overlay.initialQuery,
                        onBack = { popOverlay() },
                        onSubmitRequest = { reqType, category, productName, budget, details, onDone ->
                            viewModel.submitProductRequest(
                                requestType = reqType,
                                missingCategory = category,
                                missingProductName = productName,
                                preferredPriceRange = budget,
                                details = details,
                                onSubmitted = onDone
                            )
                        },
                        onDeleteRequest = { requestId -> viewModel.deleteProductRequest(requestId) }
                    )
                }

                is CustomerOverlay.Notifications -> {
                    NotificationsScreen(
                        notifications = notifications,
                        orderAlertsEnabled = orderAlerts,
                        promoAlertsEnabled = promoAlerts,
                        reviewAlertsEnabled = reviewAlerts,
                        onBack = { popOverlay() },
                        onToggleOrderAlerts = { viewModel.setOrderAlerts(it) },
                        onTogglePromoAlerts = { viewModel.setPromoAlerts(it) },
                        onToggleReviewAlerts = { viewModel.setReviewAlerts(it) },
                        onSendTestNotification = { viewModel.sendTestNotification() },
                        onMarkRead = { id -> viewModel.markNotificationRead(id) },
                        onMarkAllRead = { viewModel.markAllNotificationsRead() },
                        onDeleteNotification = { id -> viewModel.deleteNotification(id) },
                        onMessage = { msg -> viewModel.emitMessage(msg) }
                    )
                }

                is CustomerOverlay.Settings -> {
                    SettingsScreen(
                        userProfile = userProfile,
                        activeCity = activeCity,
                        darkMode = darkMode,
                        orderAlerts = orderAlerts,
                        promoAlerts = promoAlerts,
                        reviewAlerts = reviewAlerts,
                        unreadNotificationCount = unreadNotificationCount,
                        addresses = addresses,
                        onBack = { popOverlay() },
                        onEditProfile = { pushOverlay(CustomerOverlay.EditProfile) },
                        onOpenCollectedInfo = { pushOverlay(CustomerOverlay.CollectedInfo) },
                        onOpenStoreBuilder = { pushOverlay(CustomerOverlay.StoreBuilder) },
                        onOpenNotifications = { pushOverlay(CustomerOverlay.Notifications) },
                        onSelectCity = { showCityPicker = true },
                        onToggleDarkMode = { viewModel.setDarkMode(it) },
                        onToggleOrderAlerts = { viewModel.setOrderAlerts(it) },
                        onTogglePromoAlerts = { viewModel.setPromoAlerts(it) },
                        onToggleReviewAlerts = { viewModel.setReviewAlerts(it) },
                        onSendTestNotification = { viewModel.sendTestNotification() },
                        onAddAddress = { label, recipient, phone, street, city, province, postal, isDefault ->
                            viewModel.addAddress(label, recipient, phone, street, city, province, postal, isDefault)
                        },
                        onDeleteAddress = { viewModel.deleteAddress(it) },
                        onOpenHelpSupport = { pushOverlay(CustomerOverlay.HelpSupport) },
                        onOpenTerms = { pushOverlay(CustomerOverlay.Terms) },
                        onOpenPrivacy = { pushOverlay(CustomerOverlay.Privacy) },
                        onSignOut = {
                            signOutFromShopSphere(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                    )
                }

                is CustomerOverlay.EditProfile -> {
                    EditProfileScreen(
                        userProfile = userProfile,
                        busy = busyAction,
                        onBack = { popOverlay() },
                        onSaveProfile = { name, phone, city, province, bio, gender, dob, photoUrl, onDone ->
                            viewModel.updateProfile(
                                displayName = name,
                                phone = phone,
                                city = city,
                                province = province,
                                bio = bio,
                                gender = gender,
                                dateOfBirth = dob,
                                photoUrl = photoUrl,
                                onSaved = onDone
                            )
                        },
                        onMessage = { viewModel.emitMessage(it) }
                    )
                }

                is CustomerOverlay.CollectedInfo -> {
                    CollectedInfoScreen(
                        userProfile = userProfile,
                        addresses = addresses,
                        orderCount = allCustomerOrders.size,
                        wishlistCount = wishlistItems.size,
                        cartCount = cartBadgeCount,
                        storeApplications = myStores,
                        supportTicketCount = supportTickets.size,
                        darkMode = darkMode,
                        orderAlerts = orderAlerts,
                        promoAlerts = promoAlerts,
                        onBack = { popOverlay() },
                        onEditProfile = { pushOverlay(CustomerOverlay.EditProfile) },
                        onOpenPrivacy = { pushOverlay(CustomerOverlay.Privacy) },
                        onCopiedMessage = { viewModel.emitMessage(it) }
                    )
                }

                is CustomerOverlay.StoreBuilder -> {
                    StoreBuilderScreen(
                        myStores = myStores,
                        userProfile = userProfile,
                        busy = busyAction,
                        onBack = { popOverlay() },
                        onOpenTerms = { pushOverlay(CustomerOverlay.Terms) },
                        onSubmitStore = { storeName, desc, city, province, cat, phone, logo, onDone ->
                            viewModel.buildStoreApplication(
                                storeName = storeName,
                                description = desc,
                                city = city,
                                province = province,
                                category = cat,
                                supportPhone = phone,
                                logoData = logo,
                                onSubmitted = onDone
                            )
                        },
                        onMessage = { viewModel.emitMessage(it) }
                    )
                }

                is CustomerOverlay.HelpSupport -> {
                    HelpAndSupportScreen(
                        isSignedIn = true,
                        supportTickets = supportTickets,
                        busy = busyAction,
                        onBack = { popOverlay() },
                        onSubmitTicket = { cat, subject, message, onDone ->
                            viewModel.submitSupportTicket(cat, subject, message, onDone)
                        }
                    )
                }

                is CustomerOverlay.Terms -> {
                    TermsAndConditionsScreen(onBack = { popOverlay() })
                }

                is CustomerOverlay.Privacy -> {
                    PrivacyPolicyScreen(onBack = { popOverlay() })
                }

                null -> {
                    when (activeTab) {
                        CustomerTab.HOME -> {
                            CustomerHomeScreen(
                                userName = userProfile?.displayName?.ifBlank { "Shopper" } ?: "Shopper",
                                activeCity = activeCity,
                                cartCount = cartBadgeCount,
                                unreadNotificationCount = unreadNotificationCount,
                                categoriesState = categoriesState,
                                banners = banners,
                                vendors = approvedVendors,
                                productsState = productsState,
                                wishlistProductIds = wishlistIds,
                                isAdmin = canSeedEmptyCatalog,
                                onCityClick = { showCityPicker = true },
                                onSearchClick = {
                                    catalogInitialCategory = null
                                    activeTab = CustomerTab.CATEGORIES
                                },
                                onCartClick = { activeTab = CustomerTab.CART },
                                onNotificationsClick = { pushOverlay(CustomerOverlay.Notifications) },
                                onCategoryClick = { catId ->
                                    catalogInitialCategory = catId
                                    activeTab = CustomerTab.CATEGORIES
                                },
                                onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                                onVendorClick = { vendor -> pushOverlay(CustomerOverlay.VendorStorefront(vendor.id)) },
                                onWishlistToggle = { prod, saved -> viewModel.toggleWishlist(prod, saved) },
                                onQuickAdd = { prod -> cartViewModel.addItem(prod) },
                                onSeedMarketplace = { viewModel.seedDemoMarketplace() },
                                onSeeAllProducts = {
                                    catalogInitialCategory = null
                                    activeTab = CustomerTab.CATEGORIES
                                },
                                onTrackOrderClick = { pushOverlay(CustomerOverlay.TrackingHub) },
                                onSuggestMissingClick = { query ->
                                    pushOverlay(CustomerOverlay.MissingProductFeedback(query))
                                }
                            )
                        }

                        CustomerTab.CATEGORIES -> {
                            CatalogScreen(
                                categories = allCategories,
                                products = allProducts,
                                initialCategoryId = catalogInitialCategory,
                                wishlistProductIds = wishlistIds,
                                onBack = { activeTab = CustomerTab.HOME },
                                onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                                onWishlistToggle = { prod, saved -> viewModel.toggleWishlist(prod, saved) },
                                onQuickAdd = { prod -> cartViewModel.addItem(prod) },
                                onSuggestMissingClick = { query ->
                                    pushOverlay(CustomerOverlay.MissingProductFeedback(query))
                                }
                            )
                        }

                        CustomerTab.WISHLIST -> {
                            WishlistScreen(
                                wishlist = wishlistItems,
                                products = allProducts,
                                onBack = { activeTab = CustomerTab.HOME },
                                onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                                onRemoveWishlist = { prod -> viewModel.toggleWishlist(prod, true) },
                                onMoveToCart = { prod -> cartViewModel.addItem(prod) },
                                onExploreCatalog = { activeTab = CustomerTab.CATEGORIES }
                            )
                        }

                        CustomerTab.CART -> {
                            CartScreen(
                                cartState = cartState,
                                coupons = coupons,
                                onBack = { activeTab = CustomerTab.HOME },
                                onIncrementQuantity = { id -> cartViewModel.incrementQuantity(id) },
                                onDecrementQuantity = { id -> cartViewModel.decrementQuantity(id) },
                                onToggleSelected = { id -> cartViewModel.toggleItemSelected(id) },
                                onToggleSelectAll = { cartViewModel.toggleSelectAll() },
                                onRemoveItem = { id -> cartViewModel.removeItem(id) },
                                onClearCart = { cartViewModel.clearCart() },
                                onApplyCoupon = { code, list -> cartViewModel.applyCoupon(code, list) },
                                onClearCoupon = { cartViewModel.clearCoupon() },
                                onClearCouponError = { cartViewModel.clearCouponError() },
                                onProceedToCheckout = { coupon ->
                                    pushOverlay(CustomerOverlay.Checkout(coupon))
                                },
                                onExploreCatalog = { activeTab = CustomerTab.CATEGORIES }
                            )
                        }

                        CustomerTab.PROFILE -> {
                            ProfileScreen(
                                userProfile = userProfile,
                                myStores = myStores,
                                addresses = addresses,
                                orderCount = allCustomerOrders.size,
                                wishlistCount = wishlistItems.size,
                                unreadNotificationCount = unreadNotificationCount,
                                activeCity = activeCity,
                                onQuickUploadPhoto = { dataUri -> viewModel.updateProfilePhoto(dataUri) },
                                onPhotoError = { msg -> viewModel.emitMessage(msg) },
                                onOpenOrders = { pushOverlay(CustomerOverlay.Orders) },
                                onOpenTrackingHub = { pushOverlay(CustomerOverlay.TrackingHub) },
                                onOpenNotifications = { pushOverlay(CustomerOverlay.Notifications) },
                                onOpenMissingFeedback = { pushOverlay(CustomerOverlay.MissingProductFeedback()) },
                                onOpenEditProfile = { pushOverlay(CustomerOverlay.EditProfile) },
                                onOpenSettings = { pushOverlay(CustomerOverlay.Settings) },
                                onOpenCollectedInfo = { pushOverlay(CustomerOverlay.CollectedInfo) },
                                onOpenStoreBuilder = { pushOverlay(CustomerOverlay.StoreBuilder) },
                                onOpenHelpSupport = { pushOverlay(CustomerOverlay.HelpSupport) },
                                onOpenTerms = { pushOverlay(CustomerOverlay.Terms) },
                                onOpenPrivacy = { pushOverlay(CustomerOverlay.Privacy) },
                                onSignOut = {
                                    signOutFromShopSphere(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCityPicker) {
        val pakistanCities = listOf(
            "Lahore, Punjab",
            "Karachi, Sindh",
            "Islamabad, ICT",
            "Rawalpindi, Punjab",
            "Faisalabad, Punjab",
            "Peshawar, KPK",
            "Multan, Punjab"
        )
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Select Delivery City")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    pakistanCities.forEach { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setActiveCity(city)
                                    showCityPicker = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = activeCity == city,
                                onClick = {
                                    viewModel.setActiveCity(city)
                                    showCityPicker = false
                                }
                            )
                            Text(text = city, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) { Text("Close") }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}
