package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Banner
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.Vendor
import com.example.ui.components.CategoryCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.VendorCard
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ShopSphereThemeTokens
import com.example.ui.viewmodel.UiState

@Composable
fun CustomerHomeScreen(
    userName: String,
    activeCity: String,
    cartCount: Int,
    unreadNotificationCount: Int,
    categoriesState: UiState<List<Category>>,
    banners: List<Banner>,
    vendors: List<Vendor>,
    productsState: UiState<List<Product>>,
    wishlistProductIds: Set<String>,
    isAdmin: Boolean,
    onCityClick: () -> Unit,
    onSearchClick: () -> Unit,
    onCartClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onVendorClick: (Vendor) -> Unit,
    onWishlistToggle: (Product, Boolean) -> Unit,
    onQuickAdd: (Product) -> Unit,
    onSeedMarketplace: () -> Unit,
    onSeeAllProducts: () -> Unit,
    onTrackOrderClick: () -> Unit,
    onSuggestMissingClick: (String) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val heroBanner = banners.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        // Curved Mint-Teal Hero Header inspired by the Home Mockup
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                extended.mintHighlight,
                                extended.mintSurface
                            )
                        )
                    )
                    .padding(bottom = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top Greeting & Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onCityClick)
                        ) {
                            Text(
                                text = "Discover, ${userName.substringBefore(" ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldDeep.copy(alpha = 0.78f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Best Deals",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "Delivery location",
                                    tint = extended.coralAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = activeCity.substringBefore(","),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = onNotificationsClick,
                                    modifier = Modifier.testTag("home_notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadNotificationCount > 0) {
                                                Badge(containerColor = extended.coralAccent) {
                                                    Text(
                                                        text = unreadNotificationCount.coerceAtMost(99).toString(),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notifications,
                                            contentDescription = "Notifications and alerts",
                                            tint = EmeraldDeep
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = onSearchClick,
                                    modifier = Modifier.testTag("home_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search products",
                                        tint = EmeraldDeep
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = onCartClick,
                                    modifier = Modifier.testTag("home_cart_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (cartCount > 0) {
                                                Badge(containerColor = extended.coralAccent) {
                                                    Text(
                                                        text = cartCount.toString(),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ShoppingBag,
                                            contentDescription = "Shopping bag",
                                            tint = EmeraldDeep
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Editorial Hero Banner Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .height(186.dp),
                        shape = RoundedCornerShape(24.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = R.drawable.img_hero_marketplace_1795710587887,
                                contentDescription = "Seasonal Sale Banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                extended.mintHighlight.copy(alpha = 0.94f),
                                                extended.mintHighlight.copy(alpha = 0.72f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = heroBanner?.badgeText ?: "End of Season",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = heroBanner?.title ?: "SUMMER SALE",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = EmeraldDeep,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = heroBanner?.subtitle ?: "Up to 50% Off Verified Brands",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldDeep.copy(alpha = 0.85f)
                                    )
                                }
                                Button(
                                    onClick = onSeeAllProducts,
                                    shape = RoundedCornerShape(50.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldDeep,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("hero_shop_now_button")
                                ) {
                                    Text(
                                        text = heroBanner?.ctaText ?: "Shop Now",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Quick Action Strip: Order Tracking & Missing Product Feedback
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable(onClick = onTrackOrderClick)
                                .testTag("home_quick_track_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = EmeraldDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Track Order",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { onSuggestMissingClick("") }
                                .testTag("home_quick_suggest_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = extended.coralAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Suggest Item",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Categories Section
        item {
            SectionHeader(
                title = "Shop by Category",
                actionLabel = "See all",
                onAction = onSeeAllProducts
            )
            when (categoriesState) {
                is UiState.Loading -> LoadingStateView()
                is UiState.Error -> ErrorStateView(categoriesState.message)
                is UiState.Success -> {
                    if (categoriesState.data.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(categoriesState.data, key = { it.id }) { category ->
                                CategoryCard(
                                    category = category,
                                    selected = false,
                                    onClick = { onCategoryClick(category.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Picks / Products Section
        item {
            Spacer(Modifier.height(10.dp))
            SectionHeader(
                title = "Top Picks For You",
                actionLabel = "See all",
                onAction = onSeeAllProducts
            )
        }

        when (productsState) {
            is UiState.Loading -> item { LoadingStateView() }
            is UiState.Error -> item { ErrorStateView(productsState.message) }
            is UiState.Success -> {
                val products = productsState.data
                if (products.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Marketplace Ready to Launch",
                            subtitle = if (isAdmin) {
                                "Your Firestore database is connected! Seed authentic Pakistani multi-vendor stores, products, categories, and coupons with one tap."
                            } else {
                                "Approved vendor listings will appear here as soon as sellers publish products."
                            },
                            ctaLabel = if (isAdmin) "Seed Marketplace Catalog" else null,
                            onCtaClick = if (isAdmin) onSeedMarketplace else null
                        )
                    }
                } else {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(products.take(6), key = { it.id }) { product ->
                                ProductCard(
                                    product = product,
                                    isWishlisted = product.id in wishlistProductIds,
                                    onProductClick = { onProductClick(product) },
                                    onWishlistClick = {
                                        onWishlistToggle(product, product.id in wishlistProductIds)
                                    },
                                    onQuickAddClick = { onQuickAdd(product) },
                                    modifier = Modifier.width(176.dp)
                                )
                            }
                        }
                    }

                    // Promo Code Banner inspired by the Home Mockup
                    item {
                        Spacer(Modifier.height(20.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldDeep)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Flat 20% OFF",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "On orders above Rs 3,000 across all vendors",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Surface(
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            text = "Use Code:  SHOP20",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = extended.mintHighlight,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(extended.mintHighlight.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = "Promo offer",
                                        tint = extended.mintHighlight,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Featured Vendors Section
                    if (vendors.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(12.dp))
                            SectionHeader(
                                title = "Verified Partner Stores",
                                actionLabel = "${vendors.size} Live",
                                onAction = onSeeAllProducts
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(vendors, key = { it.id }) { vendor ->
                                    VendorCard(
                                        vendor = vendor,
                                        onClick = { onVendorClick(vendor) }
                                    )
                                }
                            }
                        }
                    }

                    // All Arrivals Grid (2-column pairs)
                    item {
                        Spacer(Modifier.height(12.dp))
                        SectionHeader(
                            title = "Explore Marketplace",
                            actionLabel = "Filter",
                            onAction = onSeeAllProducts
                        )
                    }
                    val pairs = products.chunked(2)
                    items(pairs) { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { product ->
                                ProductCard(
                                    product = product,
                                    isWishlisted = product.id in wishlistProductIds,
                                    onProductClick = { onProductClick(product) },
                                    onWishlistClick = {
                                        onWishlistToggle(product, product.id in wishlistProductIds)
                                    },
                                    onQuickAddClick = { onQuickAdd(product) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    // Store Improvement Feedback Banner asking what category or product is missing
                    item {
                        Spacer(Modifier.height(16.dp))
                        MissingItemPromptCard(
                            onSuggestClick = { onSuggestMissingClick("") },
                            buttonTag = "home_suggest_missing_button",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingItemPromptCard(
    onSuggestClick: () -> Unit,
    buttonTag: String,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(extended.mintSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = "Suggest missing product",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "What's Missing From Our Store?",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Tell us which product category or specific item you want us to add next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onSuggestClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = extended.coralAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTag)
            ) {
                Text(
                    text = "Suggest Missing Category or Product",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onAction) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

enum class CatalogSort(val label: String) {
    NEWEST("Newest"),
    PRICE_LOW("Price: Low"),
    PRICE_HIGH("Price: High"),
    TOP_RATED("Top Rated")
}

@Composable
fun CatalogScreen(
    categories: List<Category>,
    products: List<Product>,
    initialCategoryId: String?,
    wishlistProductIds: Set<String>,
    onBack: () -> Unit,
    onProductClick: (Product) -> Unit,
    onWishlistToggle: (Product, Boolean) -> Unit,
    onQuickAdd: (Product) -> Unit,
    onSuggestMissingClick: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember(initialCategoryId) { mutableStateOf(initialCategoryId) }
    var selectedSort by remember { mutableStateOf(CatalogSort.NEWEST) }
    var discountedOnly by remember { mutableStateOf(false) }

    val filteredProducts = remember(products, searchQuery, selectedCategoryId, selectedSort, discountedOnly) {
        val q = searchQuery.trim().lowercase()
        val list = products.filter { p ->
            val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.brand.lowercase().contains(q) ||
                p.vendorName.lowercase().contains(q) ||
                p.categoryName.lowercase().contains(q)
            val matchesCategory = selectedCategoryId == null || p.categoryId == selectedCategoryId
            val matchesDiscount = !discountedOnly || p.discountPercent > 0
            matchesQuery && matchesCategory && matchesDiscount
        }
        when (selectedSort) {
            CatalogSort.NEWEST -> list
            CatalogSort.PRICE_LOW -> list.sortedBy { it.pricePkr }
            CatalogSort.PRICE_HIGH -> list.sortedByDescending { it.pricePkr }
            CatalogSort.TOP_RATED -> list.sortedByDescending { it.rating }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("catalog_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Home",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Categories & Search",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search products, brands, or stores...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                    trailingIcon = {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = "Filters",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_search_input")
                )
            }
        }

        // Category pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text("All") }
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = {
                            selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                        },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        // Sort & Deal filters
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = discountedOnly,
                        onClick = { discountedOnly = !discountedOnly },
                        label = { Text("On Sale") }
                    )
                }
                items(CatalogSort.entries) { sort ->
                    FilterChip(
                        selected = selectedSort == sort,
                        onClick = { selectedSort = sort },
                        label = { Text(sort.label) }
                    )
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                val trimmed = searchQuery.trim()
                EmptyStateView(
                    icon = Icons.Rounded.Search,
                    title = "No matching products",
                    subtitle = "Couldn't find what you're looking for? Tell us which category or product is missing so we can add it.",
                    ctaLabel = if (trimmed.isNotEmpty()) "Suggest \"$trimmed\" to Store" else "Suggest Missing Item",
                    onCtaClick = { onSuggestMissingClick(trimmed) }
                )
            }
        } else {
            val pairs = filteredProducts.chunked(2)
            items(pairs) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.id in wishlistProductIds,
                            onProductClick = { onProductClick(product) },
                            onWishlistClick = {
                                onWishlistToggle(product, product.id in wishlistProductIds)
                            },
                            onQuickAddClick = { onQuickAdd(product) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item {
                Spacer(Modifier.height(14.dp))
                MissingItemPromptCard(
                    onSuggestClick = { onSuggestMissingClick(searchQuery.trim()) },
                    buttonTag = "catalog_suggest_missing_button",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
fun VendorStorefrontScreen(
    vendor: Vendor,
    products: List<Product>,
    wishlistProductIds: Set<String>,
    onBack: () -> Unit,
    onProductClick: (Product) -> Unit,
    onWishlistToggle: (Product, Boolean) -> Unit,
    onQuickAdd: (Product) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val storeProducts = remember(products, vendor.id) {
        products.filter { it.vendorId == vendor.id }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(EmeraldDeep, MaterialTheme.colorScheme.background)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Spacer(Modifier.height(54.dp))
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(extended.mintSurface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = vendor.storeName,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = vendor.storeName,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Verified Vendor",
                                            tint = extended.success,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "${vendor.city}, ${vendor.province} • ${vendor.businessCategory}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = extended.warning,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${String.format("%.1f", vendor.rating)} • ${storeProducts.size} Products",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = vendor.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (storeProducts.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Storefront,
                    title = "No active listings yet",
                    subtitle = "This store hasn't published approved products yet."
                )
            }
        } else {
            val pairs = storeProducts.chunked(2)
            items(pairs) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.id in wishlistProductIds,
                            onProductClick = { onProductClick(product) },
                            onWishlistClick = {
                                onWishlistToggle(product, product.id in wishlistProductIds)
                            },
                            onQuickAddClick = { onQuickAdd(product) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        }

        // Pinned Floating Back Button (always visible while browsing store products)
        Surface(
            shape = CircleShape,
            color = EmeraldDeep.copy(alpha = 0.85f),
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .size(48.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("vendor_storefront_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Go Back",
                    tint = Color.White
                )
            }
        }
    }
}
