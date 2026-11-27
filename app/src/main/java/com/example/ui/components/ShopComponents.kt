package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Hiking
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Category
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.Vendor
import com.example.data.model.formatPkr
import com.example.ui.theme.ShopSphereThemeTokens

private data class StudioProductArt(
    val gradientStart: Color,
    val gradientEnd: Color,
    val accent: Color,
    val icon: ImageVector,
    val label: String
)

private fun studioArtForKey(imageKey: String): StudioProductArt? = when (imageKey.lowercase()) {
    "headphones" -> StudioProductArt(
        gradientStart = Color(0xFF1A2538),
        gradientEnd = Color(0xFF2D4363),
        accent = Color(0xFF7AD9C6),
        icon = Icons.Rounded.Headphones,
        label = "STUDIO AUDIO"
    )
    "earbuds" -> StudioProductArt(
        gradientStart = Color(0xFF0E3E3B),
        gradientEnd = Color(0xFF1B6B63),
        accent = Color(0xFFA7F3D0),
        icon = Icons.Rounded.Headphones,
        label = "ANC WIRELESS"
    )
    "keyboard" -> StudioProductArt(
        gradientStart = Color(0xFF2B2242),
        gradientEnd = Color(0xFF473775),
        accent = Color(0xFFC4B5FD),
        icon = Icons.Rounded.Keyboard,
        label = "MECHANICAL"
    )
    "serum" -> StudioProductArt(
        gradientStart = Color(0xFF5D2A42),
        gradientEnd = Color(0xFF9C4668),
        accent = Color(0xFFFFD6E0),
        icon = Icons.Rounded.Spa,
        label = "GLOW SERUM"
    )
    "skincare" -> StudioProductArt(
        gradientStart = Color(0xFF2B4C4A),
        gradientEnd = Color(0xFF4E807C),
        accent = Color(0xFFDFF6F0),
        icon = Icons.Rounded.Spa,
        label = "BOTANICAL"
    )
    "oud" -> StudioProductArt(
        gradientStart = Color(0xFF3E2723),
        gradientEnd = Color(0xFF795548),
        accent = Color(0xFFFFE0B2),
        icon = Icons.Rounded.AutoAwesome,
        label = "ROYAL OUD"
    )
    "leather_bag" -> StudioProductArt(
        gradientStart = Color(0xFF4A2E1B),
        gradientEnd = Color(0xFF8C5A3C),
        accent = Color(0xFFFDE68A),
        icon = Icons.Rounded.ShoppingBag,
        label = "FULL GRAIN"
    )
    "lamp" -> StudioProductArt(
        gradientStart = Color(0xFF2C3531),
        gradientEnd = Color(0xFF5B6D5B),
        accent = Color(0xFFFEF08A),
        icon = Icons.Rounded.Lightbulb,
        label = "WARM LIVING"
    )
    "coffee" -> StudioProductArt(
        gradientStart = Color(0xFF3A241A),
        gradientEnd = Color(0xFF6F4E37),
        accent = Color(0xFFFED7AA),
        icon = Icons.Rounded.Coffee,
        label = "BARISTA PRO"
    )
    "fitness" -> StudioProductArt(
        gradientStart = Color(0xFF0F4C5C),
        gradientEnd = Color(0xFF1E7E8C),
        accent = Color(0xFF99F6E4),
        icon = Icons.Rounded.FitnessCenter,
        label = "ACTIVE PRO"
    )
    "sunglasses" -> StudioProductArt(
        gradientStart = Color(0xFF263238),
        gradientEnd = Color(0xFF546E7A),
        accent = Color(0xFFFFCCBC),
        icon = Icons.Rounded.Visibility,
        label = "UV400 POLAR"
    )
    "kurta" -> StudioProductArt(
        gradientStart = Color(0xFF1B4332),
        gradientEnd = Color(0xFF2D6A4F),
        accent = Color(0xFFD8F3DC),
        icon = Icons.Rounded.Checkroom,
        label = "CRAFTED LINEN"
    )
    else -> null
}

@Composable
fun ProductImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val studioArt = studioArtForKey(imageKey)
    if (studioArt != null) {
        BoxWithConstraints(
            modifier = modifier.background(
                Brush.linearGradient(
                    colors = listOf(studioArt.gradientStart, studioArt.gradientEnd)
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            val isCompact = maxWidth < 100.dp || maxHeight < 100.dp
            Box(
                modifier = Modifier
                    .size(if (isCompact) 40.dp else 88.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = studioArt.icon,
                    contentDescription = contentDescription,
                    tint = studioArt.accent,
                    modifier = Modifier.size(if (isCompact) 22.dp else 44.dp)
                )
            }
            if (!isCompact) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.30f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = studioArt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = studioArt.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        return
    }

    val model: Any = when {
        imageKey.equals("denim", true) || imageKey.equals("apparel", true) || imageKey.equals("jacket", true) ->
            R.drawable.img_product_denim_1795710589486
        imageKey.equals("sneaker", true) || imageKey.equals("shoes", true) || imageKey.equals("footwear", true) ->
            R.drawable.img_product_sneaker_1795710589791
        imageKey.equals("watch", true) || imageKey.equals("chronograph", true) || imageKey.equals("tech", true) ->
            R.drawable.img_product_watch_1795710593341
        imageKey.equals("hero", true) || imageKey.equals("banner", true) || imageKey.equals("gift", true) ->
            R.drawable.img_hero_marketplace_1795710587887
        imageKey.startsWith("http://") || imageKey.startsWith("https://") || imageKey.startsWith("content://") ->
            imageKey
        else -> R.drawable.img_product_denim_1795710589486
    }

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier
    )
}

fun categoryIconForKey(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "fashion", "apparel" -> Icons.Rounded.Checkroom
    "shoes", "footwear" -> Icons.Rounded.Hiking
    "watch", "watches" -> Icons.Rounded.Watch
    "bags" -> Icons.Rounded.ShoppingBag
    "tech", "electronics" -> Icons.Rounded.Devices
    "beauty", "skincare" -> Icons.Rounded.Spa
    "home", "living" -> Icons.Rounded.Weekend
    "fragrance", "fragrances", "oud" -> Icons.Rounded.AutoAwesome
    "sports", "fitness" -> Icons.Rounded.FitnessCenter
    "eyewear", "sunglasses" -> Icons.Rounded.Visibility
    else -> Icons.Rounded.Inventory2
}

@Composable
fun DiscountBadge(percent: Int, modifier: Modifier = Modifier) {
    if (percent <= 0) return
    val extended = ShopSphereThemeTokens.extended
    Surface(
        modifier = modifier,
        color = extended.coralAccent,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = "-$percent%",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(50.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(contentColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    isWishlisted: Boolean,
    onProductClick: () -> Unit,
    onWishlistClick: () -> Unit,
    onQuickAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    Card(
        modifier = modifier
            .clickable(onClick = onProductClick)
            .testTag("product_card_${product.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.08f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                ProductImage(
                    imageKey = product.imageKey,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize()
                )
                if (product.discountPercent > 0) {
                    DiscountBadge(
                        percent = product.discountPercent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(36.dp)
                ) {
                    IconButton(
                        onClick = onWishlistClick,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                            tint = if (isWishlisted) extended.coralAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (product.stock <= 0L) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.68f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Out of Stock",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = product.vendorName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Rating",
                        tint = extended.warning,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = String.format("%.1f", product.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = " (${product.reviewCount})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = formatPkr(product.pricePkr),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        if (product.originalPricePkr > product.pricePkr) {
                            Text(
                                text = formatPkr(product.originalPricePkr),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    Surface(
                        color = if (product.stock > 0L) extended.coralAccent else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable(enabled = product.stock > 0L, onClick = onQuickAddClick)
                            .testTag("quick_add_${product.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AddShoppingCart,
                                contentDescription = "Add to cart",
                                tint = if (product.stock > 0L) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryCard(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    val container = if (selected) MaterialTheme.colorScheme.primary else extended.mintSurface
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .width(84.dp)
            .clickable(onClick = onClick)
            .testTag("category_card_${category.id}"),
        shape = RoundedCornerShape(18.dp),
        color = container,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = categoryIconForKey(category.iconKey),
                contentDescription = category.name,
                tint = content,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = category.name,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VendorCard(
    vendor: Vendor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    Card(
        modifier = modifier
            .width(220.dp)
            .clickable(onClick = onClick)
            .testTag("vendor_card_${vendor.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extended.mintSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = vendor.storeName,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = vendor.storeName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified Seller",
                        tint = extended.success,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "${vendor.city} • ${vendor.businessCategory}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Store rating",
                        tint = extended.warning,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = String.format("%.1f Rating", vendor.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun OrderStatusTimeline(
    currentStatus: OrderStatus,
    orderDateLabel: String,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    val steps = OrderStatus.trackingSteps
    val currentStepIndex = currentStatus.stepIndex

    Column(modifier = modifier.fillMaxWidth()) {
        if (currentStepIndex < 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = "${currentStatus.label}: ${currentStatus.description}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        steps.forEachIndexed { idx, step ->
            val reached = currentStepIndex >= step.stepIndex
            val isLast = idx == steps.lastIndex
            val nextReached = !isLast && currentStepIndex >= steps[idx + 1].stepIndex

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                if (reached) extended.success else MaterialTheme.colorScheme.surface
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (reached) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = step.label,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxSize()
                            ) {}
                        }
                    }
                    if (!isLast) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .height(42.dp)
                                .background(
                                    if (nextReached) extended.success else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                )
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.padding(bottom = if (isLast) 0.dp else 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (reached) extended.success else MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        if (reached) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = orderDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = step.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    accentSoft: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(extended.mintSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (ctaLabel != null && onCtaClick != null) {
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = onCtaClick,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(ctaLabel)
            }
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = "Error",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun LoadingStateView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(48.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}
