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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.example.data.remote.MarketplaceRepository
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.customer.CartScreen
import com.example.ui.customer.CatalogScreen
import com.example.ui.customer.CheckoutScreen
import com.example.ui.customer.CustomerHomeScreen
import com.example.ui.customer.CustomerOrdersScreen
import com.example.ui.customer.ProductDetailScreen
import com.example.ui.customer.ProfileScreen
import com.example.ui.customer.TrackOrderScreen
import com.example.ui.customer.VendorStorefrontScreen
import com.example.ui.customer.WishlistScreen
import com.example.ui.theme.ShopSphereTheme
import com.example.ui.vendor.VendorPortalScreen
import com.example.ui.viewmodel.ShopSphereViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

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
    data object Orders : CustomerOverlay
    data class TrackOrder(val orderId: String) : CustomerOverlay
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            key(user.uid) {
                val viewModel: ShopSphereViewModel = viewModel(
                    key = user.uid,
                    factory = viewModelFactory {
                        initializer {
                            val databaseId = context.getString(R.string.firestore_database_id)
                            val firestore = FirebaseFirestore.getInstance(databaseId)
                            val repository = MarketplaceRepository(firestore, Firebase.auth)
                            ShopSphereViewModel(
                                repository = repository,
                                themePreferences = themePreferences,
                                currentUserId = user.uid
                            )
                        }
                    }
                )
                AuthenticatedMarketplaceApp(
                    viewModel = viewModel,
                    onSignedOut = { currentUser = null }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceApp(
    viewModel: ShopSphereViewModel,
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

    val workspaceMode by viewModel.workspaceMode.collectAsStateWithLifecycle()
    val busyAction by viewModel.busyAction.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkModeEnabled.collectAsStateWithLifecycle()
    val activeCity by viewModel.activeCity.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdminAuthorized.collectAsStateWithLifecycle()

    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val approvedVendors by viewModel.approvedVendors.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val coupons by viewModel.coupons.collectAsStateWithLifecycle()
    val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
    val selectedProductReviews by viewModel.selectedProductReviews.collectAsStateWithLifecycle()

    val addresses by viewModel.addresses.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val wishlistItems by viewModel.wishlistItems.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val customerVendorOrders by viewModel.customerVendorOrders.collectAsStateWithLifecycle()

    val myVendors by viewModel.myVendors.collectAsStateWithLifecycle()
    val myVendorProducts by viewModel.myVendorProducts.collectAsStateWithLifecycle()
    val myVendorOrders by viewModel.myVendorOrders.collectAsStateWithLifecycle()
    val myVendorLedger by viewModel.myVendorLedger.collectAsStateWithLifecycle()
    val myVendorPayouts by viewModel.myVendorPayouts.collectAsStateWithLifecycle()

    val adminVendors by viewModel.adminVendors.collectAsStateWithLifecycle()
    val adminProducts by viewModel.adminProducts.collectAsStateWithLifecycle()
    val adminOrders by viewModel.adminOrders.collectAsStateWithLifecycle()
    val adminVendorOrders by viewModel.adminVendorOrders.collectAsStateWithLifecycle()
    val adminPayouts by viewModel.adminPayouts.collectAsStateWithLifecycle()
    val adminAuditLogs by viewModel.adminAuditLogs.collectAsStateWithLifecycle()

    val allProducts = remember(productsState) {
        (productsState as? UiState.Success)?.data.orEmpty()
    }
    val allCategories = remember(categoriesState) {
        (categoriesState as? UiState.Success)?.data.orEmpty()
    }
    val allCustomerOrders = remember(customerOrdersState) {
        (customerOrdersState as? UiState.Success)?.data.orEmpty()
    }
    val wishlistIds = remember(wishlistItems) { wishlistItems.map { it.productId }.toSet() }
    val cartBadgeCount = remember(cartItems) { cartItems.sumOf { it.quantity }.toInt() }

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

    // Handle system Back cleanly across workspaces and overlays
    BackHandler(enabled = workspaceMode != WorkspaceMode.CUSTOMER || overlayStack.isNotEmpty() || activeTab != CustomerTab.HOME) {
        when {
            workspaceMode != WorkspaceMode.CUSTOMER -> viewModel.selectWorkspaceMode(WorkspaceMode.CUSTOMER)
            overlayStack.isNotEmpty() -> popOverlay()
            activeTab != CustomerTab.HOME -> activeTab = CustomerTab.HOME
        }
    }

    val showBottomBar = workspaceMode == WorkspaceMode.CUSTOMER && currentOverlay == null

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
        val handlesOwnStatusBar = workspaceMode == WorkspaceMode.ADMIN ||
            (workspaceMode == WorkspaceMode.CUSTOMER &&
                ((currentOverlay == null && activeTab == CustomerTab.HOME) ||
                    currentOverlay is CustomerOverlay.ProductDetail))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(if (handlesOwnStatusBar) Modifier else Modifier.statusBarsPadding())
        ) {
            when (workspaceMode) {
                WorkspaceMode.VENDOR -> {
                    VendorPortalScreen(
                        myVendors = myVendors,
                        myProducts = myVendorProducts,
                        myOrders = myVendorOrders,
                        myLedger = myVendorLedger,
                        myPayouts = myVendorPayouts,
                        categories = allCategories,
                        onBackToShopping = { viewModel.selectWorkspaceMode(WorkspaceMode.CUSTOMER) },
                        onApplyVendor = { store, desc, city, province, cat ->
                            viewModel.applyAsVendor(store, desc, city, province, cat)
                        },
                        onCreateProduct = { vendor, name, brand, desc, material, catId, catName, sku, imageKey, price, origPrice, stock, sizes, colors ->
                            viewModel.addVendorProduct(
                                vendor, name, brand, desc, material, catId, catName, sku, imageKey, price, origPrice, stock, sizes, colors
                            )
                        },
                        onUpdateStockPrice = { prodId, price, origPrice, stock ->
                            viewModel.updateProductStockPrice(prodId, price, origPrice, stock)
                        },
                        onAdvanceOrder = { vo, status, tracking ->
                            viewModel.advanceVendorOrder(vo, status, tracking)
                        },
                        onRequestPayout = { vendor, amount, bank ->
                            viewModel.requestPayout(vendor, amount, bank)
                        }
                    )
                }

                WorkspaceMode.ADMIN -> {
                    AdminDashboardScreen(
                        vendors = adminVendors,
                        products = adminProducts,
                        orders = adminOrders,
                        vendorOrders = adminVendorOrders,
                        payouts = adminPayouts,
                        auditLogs = adminAuditLogs,
                        settings = settings,
                        busy = busyAction,
                        onBackToShopping = { viewModel.selectWorkspaceMode(WorkspaceMode.CUSTOMER) },
                        onSeedDemoMarketplace = { viewModel.seedDemoMarketplace() },
                        onUpdateVendor = { vendor, status, rate, reason ->
                            viewModel.adminUpdateVendor(vendor, status, rate, reason)
                        },
                        onModerateProduct = { prod, status, featured ->
                            viewModel.adminModerateProduct(prod, status, featured)
                        },
                        onUpdateProductStockPrice = { prodId, price, origPrice, stock ->
                            viewModel.updateProductStockPrice(prodId, price, origPrice, stock)
                        },
                        onUpdateOrderStatus = { order, status, payStatus ->
                            viewModel.adminUpdateOrderStatus(order, status, payStatus)
                        },
                        onProcessPayout = { payout, status, ref, reason ->
                            viewModel.adminProcessPayout(payout, status, ref, reason)
                        },
                        onSaveSettings = { rate, stdShip, expShip, cod, jazz, easy ->
                            viewModel.adminSaveSettings(rate, stdShip, expShip, cod, jazz, easy)
                        }
                    )
                }

                WorkspaceMode.CUSTOMER -> {
                    when (val overlay = currentOverlay) {
                        is CustomerOverlay.ProductDetail -> {
                            val product = allProducts.firstOrNull { it.id == overlay.productId }
                            if (product != null) {
                                val vendor = approvedVendors.firstOrNull { it.id == product.vendorId }
                                ProductDetailScreen(
                                    product = product,
                                    vendor = vendor,
                                    reviews = selectedProductReviews,
                                    isWishlisted = wishlistIds.contains(product.id),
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
                                        viewModel.addToCart(product, size, color, 1)
                                    },
                                    onBuyNow = { size, color ->
                                        viewModel.addToCart(product, size, color, 1)
                                        clearOverlays()
                                        activeTab = CustomerTab.CART
                                    },
                                    onSubmitReview = { rating, comment ->
                                        viewModel.submitReview(product.id, rating, comment)
                                    }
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
                                    onQuickAdd = { prod ->
                                        viewModel.addToCart(
                                            prod,
                                            prod.sizes.firstOrNull() ?: "Standard",
                                            prod.colors.firstOrNull() ?: "Original",
                                            1
                                        )
                                    }
                                )
                            } else {
                                LaunchedEffect(overlay.vendorId) { popOverlay() }
                            }
                        }

                        is CustomerOverlay.Checkout -> {
                            val selectedCartItems = cartItems.filter { it.selected }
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
                                onConfirmOrder = { address, paymentMethod, express ->
                                    viewModel.placeOrder(
                                        selectedItems = selectedCartItems,
                                        address = address,
                                        paymentMethod = paymentMethod,
                                        expressDelivery = express,
                                        coupon = overlay.coupon,
                                        onOrderCreated = { orderId ->
                                            overlayStack = listOf(
                                                CustomerOverlay.Orders,
                                                CustomerOverlay.TrackOrder(orderId)
                                            )
                                        }
                                    )
                                }
                            )
                        }

                        is CustomerOverlay.Orders -> {
                            CustomerOrdersScreen(
                                ordersState = customerOrdersState,
                                vendorOrders = customerVendorOrders,
                                onOrderClick = { order -> pushOverlay(CustomerOverlay.TrackOrder(order.id)) },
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
                                    onOrderClick = { o -> pushOverlay(CustomerOverlay.TrackOrder(o.id)) },
                                    onExploreCatalog = {
                                        clearOverlays()
                                        activeTab = CustomerTab.CATEGORIES
                                    }
                                )
                            }
                        }

                        null -> {
                            when (activeTab) {
                                CustomerTab.HOME -> {
                                    CustomerHomeScreen(
                                        userName = userProfile?.displayName?.ifBlank { "Shopper" } ?: "Shopper",
                                        activeCity = activeCity,
                                        cartCount = cartBadgeCount,
                                        categoriesState = categoriesState,
                                        banners = banners,
                                        vendors = approvedVendors,
                                        productsState = productsState,
                                        wishlistProductIds = wishlistIds,
                                        isAdmin = isAdmin,
                                        onCityClick = { showCityPicker = true },
                                        onSearchClick = {
                                            catalogInitialCategory = null
                                            activeTab = CustomerTab.CATEGORIES
                                        },
                                        onCartClick = { activeTab = CustomerTab.CART },
                                        onCategoryClick = { catId ->
                                            catalogInitialCategory = catId
                                            activeTab = CustomerTab.CATEGORIES
                                        },
                                        onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                                        onVendorClick = { vendor -> pushOverlay(CustomerOverlay.VendorStorefront(vendor.id)) },
                                        onWishlistToggle = { prod, saved -> viewModel.toggleWishlist(prod, saved) },
                                        onQuickAdd = { prod ->
                                            viewModel.addToCart(
                                                prod,
                                                prod.sizes.firstOrNull() ?: "Standard",
                                                prod.colors.firstOrNull() ?: "Original",
                                                1
                                            )
                                        },
                                        onSeedMarketplace = { viewModel.seedDemoMarketplace() },
                                        onSeeAllProducts = {
                                            catalogInitialCategory = null
                                            activeTab = CustomerTab.CATEGORIES
                                        }
                                    )
                                }

                                CustomerTab.CATEGORIES -> {
                                    CatalogScreen(
                                        categories = allCategories,
                                        products = allProducts,
                                        initialCategoryId = catalogInitialCategory,
                                        wishlistProductIds = wishlistIds,
                                        onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                                        onWishlistToggle = { prod, saved -> viewModel.toggleWishlist(prod, saved) },
                                        onQuickAdd = { prod ->
                                            viewModel.addToCart(
                                                prod,
                                                prod.sizes.firstOrNull() ?: "Standard",
                                                prod.colors.firstOrNull() ?: "Original",
                                                1
                                            )
                                        }
                                    )
                                }

                                CustomerTab.WISHLIST -> {
                                    WishlistScreen(
                                        wishlist = wishlistItems,
                                        products = allProducts,
                                        onProductClick = { prod -> pushOverlay(CustomerOverlay.ProductDetail(prod.id)) },
                                        onRemoveWishlist = { prod -> viewModel.toggleWishlist(prod, true) },
                                        onMoveToCart = { prod ->
                                            viewModel.addToCart(
                                                prod,
                                                prod.sizes.firstOrNull() ?: "Standard",
                                                prod.colors.firstOrNull() ?: "Original",
                                                1
                                            )
                                        },
                                        onExploreCatalog = { activeTab = CustomerTab.CATEGORIES }
                                    )
                                }

                                CustomerTab.CART -> {
                                    CartScreen(
                                        cartItems = cartItems,
                                        coupons = coupons,
                                        settings = settings,
                                        onUpdateQuantity = { id, qty -> viewModel.updateCartQuantity(id, qty) },
                                        onToggleSelected = { id, sel -> viewModel.toggleCartSelected(id, sel) },
                                        onRemoveItem = { id -> viewModel.removeCartItem(id) },
                                        onProceedToCheckout = { coupon ->
                                            pushOverlay(CustomerOverlay.Checkout(coupon))
                                        },
                                        onExploreCatalog = { activeTab = CustomerTab.CATEGORIES }
                                    )
                                }

                                CustomerTab.PROFILE -> {
                                    ProfileScreen(
                                        userProfile = userProfile,
                                        myVendor = myVendors.firstOrNull(),
                                        addresses = addresses,
                                        orderCount = allCustomerOrders.size,
                                        wishlistCount = wishlistItems.size,
                                        isAdmin = isAdmin,
                                        darkMode = darkMode,
                                        onToggleDarkMode = { viewModel.setDarkMode(it) },
                                        onSwitchWorkspace = { mode -> viewModel.selectWorkspaceMode(mode) },
                                        onOpenOrders = { pushOverlay(CustomerOverlay.Orders) },
                                        onAddAddress = { label, recipient, phone, street, city, province, postal, isDefault ->
                                            viewModel.addAddress(label, recipient, phone, street, city, province, postal, isDefault)
                                        },
                                        onDeleteAddress = { addrId -> viewModel.deleteAddress(addrId) },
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
