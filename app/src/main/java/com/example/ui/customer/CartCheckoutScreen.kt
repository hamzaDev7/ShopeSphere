package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Address
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.PaymentMethod
import com.example.data.model.PlatformSetting
import com.example.data.model.formatPkr
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.ProductImage
import com.example.ui.theme.ShopSphereThemeTokens
import com.example.ui.viewmodel.CartUiState

@Composable
fun CartScreen(
    cartState: CartUiState,
    coupons: List<Coupon>,
    onBack: () -> Unit,
    onIncrementQuantity: (String) -> Unit,
    onDecrementQuantity: (String) -> Unit,
    onToggleSelected: (String) -> Unit,
    onToggleSelectAll: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onApplyCoupon: (String, List<Coupon>) -> Unit,
    onClearCoupon: () -> Unit,
    onClearCouponError: () -> Unit,
    onProceedToCheckout: (Coupon?) -> Unit,
    onExploreCatalog: () -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var couponInput by remember { mutableStateOf("") }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val groupedByVendor = cartState.groupedByVendor

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with Back button + Select All / Clear controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("cart_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Go Back"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "My Cart",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (cartState.items.isEmpty()) {
                        "Unified multi-vendor bag"
                    } else {
                        "${cartState.totalItemCount} item${if (cartState.totalItemCount == 1) "" else "s"} across ${groupedByVendor.size} store${if (groupedByVendor.size == 1) "" else "s"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (cartState.items.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onToggleSelectAll,
                        modifier = Modifier.testTag("cart_toggle_select_all")
                    ) {
                        Text(
                            text = if (cartState.allSelected) "Deselect all" else "Select all",
                            color = extended.coralAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = { showClearConfirmDialog = true },
                        modifier = Modifier.testTag("cart_clear_all")
                    ) {
                        Text(
                            text = "Clear",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        when {
            cartState.isLoading -> {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingStateView()
                }
            }

            cartState.errorMessage != null -> {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorStateView(message = cartState.errorMessage)
                }
            }

            cartState.items.isEmpty() -> {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateView(
                        icon = Icons.Rounded.ShoppingCart,
                        title = "Your shopping bag is empty",
                        subtitle = "Add products from multiple verified Pakistani vendors into one unified cart.",
                        ctaLabel = "Browse Marketplace",
                        onCtaClick = onExploreCatalog
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    groupedByVendor.forEach { (vendorName, vendorItems) ->
                        item(key = "vendor_hdr_$vendorName") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = vendorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = "Subtotal ${formatPkr(vendorItems.filter { it.selected }.sumOf { it.lineTotalPkr })}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(vendorItems, key = { it.id }) { item ->
                            val isPending = item.id in cartState.pendingItemIds
                            CartLineItemCard(
                                item = item,
                                isPending = isPending,
                                onToggle = { onToggleSelected(item.id) },
                                onIncrement = { onIncrementQuantity(item.id) },
                                onDecrement = { onDecrementQuantity(item.id) },
                                onRemove = { onRemoveItem(item.id) }
                            )
                        }
                    }

                    // Coupon Application Card
                    item(key = "coupon_card") {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalOffer,
                                        contentDescription = "Coupon",
                                        tint = extended.coralAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Promo Code (try SHOP20 or WELCOME500)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = couponInput,
                                        onValueChange = {
                                            couponInput = it.uppercase()
                                            onClearCouponError()
                                        },
                                        placeholder = { Text("Enter code") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("cart_coupon_input"),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    Button(
                                        onClick = { onApplyCoupon(couponInput, coupons) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("cart_apply_coupon_button")
                                    ) {
                                        Text("Apply")
                                    }
                                }
                                if (cartState.couponError != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = cartState.couponError,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (cartState.appliedCoupon != null) {
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = extended.success.copy(alpha = 0.12f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Applied ${cartState.appliedCoupon.code}: saving ${formatPkr(cartState.discountPkr)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extended.success,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    couponInput = ""
                                                    onClearCoupon()
                                                },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("cart_remove_coupon_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove promo code",
                                                    tint = extended.success,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sticky Orange-Accented Cart Summary Sheet
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 18.dp)
                    ) {
                        SummaryAmountRow("Subtotal", formatPkr(cartState.subtotalPkr), extended.coralAccent)
                        Spacer(Modifier.height(6.dp))
                        SummaryAmountRow(
                            "Delivery (${cartState.selectedVendorCount} vendor shipment${if (cartState.selectedVendorCount == 1) "" else "s"})",
                            formatPkr(cartState.shippingPkr),
                            extended.coralAccent
                        )
                        if (cartState.discountPkr > 0.0) {
                            Spacer(Modifier.height(6.dp))
                            SummaryAmountRow(
                                "Promo Discount",
                                "-${formatPkr(cartState.discountPkr)}",
                                extended.success
                            )
                        }
                        if (cartState.totalSavingsPkr > 0.0) {
                            Spacer(Modifier.height(6.dp))
                            SummaryAmountRow(
                                "Total Savings",
                                formatPkr(cartState.totalSavingsPkr),
                                extended.success
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Payable",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatPkr(cartState.grandTotalPkr),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { onProceedToCheckout(cartState.appliedCoupon) },
                            enabled = cartState.canCheckout,
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = extended.coralAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("cart_checkout_button")
                        ) {
                            Text(
                                text = "Checkout (${cartState.selectedItemCount} item${if (cartState.selectedItemCount == 1) "" else "s"})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear shopping cart?", fontWeight = FontWeight.Bold) },
            text = {
                Text("This will remove all ${cartState.totalItemCount} item(s) currently in your cart.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearCart()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("cart_confirm_clear_button")
                ) {
                    Text("Clear Cart")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun CartLineItemCard(
    item: CartItem,
    isPending: Boolean,
    onToggle: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isPending) 0.72f else 1f)
            .testTag("cart_item_card_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Accessible 48dp touch target wrapping coral selection checkbox
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggle)
                .testTag("cart_select_${item.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (item.selected) extended.coralAccent else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (item.selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected ${item.productName}",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        Card(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProductImage(
                    imageKey = item.imageKey,
                    contentDescription = item.productName,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = item.productName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 4.dp)
                        )
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("cart_remove_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove ${item.productName}",
                                tint = extended.coralAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Text(
                        text = "Size ${item.selectedSize} • ${item.selectedColor}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = formatPkr(item.lineTotalPkr),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (item.originalPricePkr > item.unitPricePkr) {
                                Text(
                                    text = formatPkr(item.originalPricePkr * item.quantity),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            } else if (item.quantity > 1L) {
                                Text(
                                    text = "${formatPkr(item.unitPricePkr)} each",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDecrement)
                                    .testTag("cart_dec_${item.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (item.quantity <= 1L) Icons.Rounded.DeleteOutline else Icons.Rounded.Remove,
                                            contentDescription = if (item.quantity <= 1L) "Remove ${item.productName}" else "Decrease quantity of ${item.productName}",
                                            tint = if (item.quantity <= 1L) extended.coralAccent else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("cart_qty_${item.id}")
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onIncrement)
                                    .testTag("cart_inc_${item.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = extended.success,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Increase quantity of ${item.productName}",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryAmountRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CheckoutScreen(
    selectedItems: List<CartItem>,
    addresses: List<Address>,
    appliedCoupon: Coupon?,
    settings: PlatformSetting,
    busy: Boolean,
    defaultRecipientName: String,
    onBack: () -> Unit,
    onAddAddress: (
        label: String,
        recipient: String,
        phone: String,
        street: String,
        city: String,
        province: String,
        postal: String,
        isDefault: Boolean
    ) -> Unit,
    onConfirmOrder: (
        address: Address,
        expressDelivery: Boolean
    ) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var selectedAddressId by remember(addresses) {
        mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id)
    }
    var expressDelivery by remember { mutableStateOf(false) }
    var showAddAddressDialog by remember { mutableStateOf(false) }

    val selectedAddress = addresses.firstOrNull { it.id == selectedAddressId } ?: addresses.firstOrNull()
    val groupedByVendor = remember(selectedItems) { selectedItems.groupBy { it.vendorName } }
    val subtotal = remember(selectedItems) { selectedItems.sumOf { it.lineTotalPkr } }
    val perVendorShip = if (expressDelivery) settings.expressShippingPkr else settings.standardShippingPkr
    val shippingTotal = groupedByVendor.size * perVendorShip
    val discount = appliedCoupon?.calculateDiscount(subtotal) ?: 0.0
    val grandTotal = (subtotal - discount + shippingTotal).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("checkout_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Cart")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Checkout",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Step 1: Payment Method (Cash on Delivery Only)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = extended.successSoft
                    ) {
                        Text(
                            text = "COD Only",
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.success,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, extended.coralAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_cod")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(extended.coralSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Payments,
                                contentDescription = PaymentMethod.COD.label,
                                tint = extended.coralAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = PaymentMethod.COD.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Pay cash to the courier at your doorstep. Instant receipt & tracking ID generated upon placing order.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RadioButton(
                            selected = true,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(selectedColor = extended.coralAccent)
                        )
                    }
                }
            }

            // Step 2: Delivery Speed
            item {
                Text(
                    text = "Delivery Speed (Per Vendor Shipment)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DeliveryOptionCard(
                        title = "Standard",
                        subtitle = "2–4 days • ${formatPkr(settings.standardShippingPkr)}/store",
                        selected = !expressDelivery,
                        onClick = { expressDelivery = false },
                        modifier = Modifier.weight(1f)
                    )
                    DeliveryOptionCard(
                        title = "Express",
                        subtitle = "Next day • ${formatPkr(settings.expressShippingPkr)}/store",
                        selected = expressDelivery,
                        onClick = { expressDelivery = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Step 3: Shipping Address
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Shipping Address",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { showAddAddressDialog = true },
                        modifier = Modifier.testTag("checkout_add_address_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add New")
                    }
                }

                if (addresses.isEmpty()) {
                    OutlinedButton(
                        onClick = { showAddAddressDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Delivery Address to Continue")
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        addresses.forEach { addr ->
                            val isChosen = addr.id == selectedAddress?.id
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (isChosen) extended.coralAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedAddressId = addr.id }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${addr.label} • ${addr.recipientName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = addr.formattedLine,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = addr.phone,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    RadioButton(
                                        selected = isChosen,
                                        onClick = { selectedAddressId = addr.id },
                                        colors = RadioButtonDefaults.colors(selectedColor = extended.coralAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Step 4: Multi-Vendor Shipment Split Preview
            item {
                Text(
                    text = "Your Order (${groupedByVendor.size} Vendor Shipment${if (groupedByVendor.size == 1) "" else "s"})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    groupedByVendor.forEach { (vendorName, vItems) ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = vendorName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Ship ${formatPkr(perVendorShip)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                vItems.forEach { line ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ProductImage(
                                            imageKey = line.imageKey,
                                            contentDescription = line.productName,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = line.productName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Qty ${line.quantity} • ${line.selectedSize}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = formatPkr(line.lineTotalPkr),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Place Order Bar
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                SummaryAmountRow("Subtotal", formatPkr(subtotal), extended.coralAccent)
                Spacer(Modifier.height(4.dp))
                SummaryAmountRow("Delivery (${groupedByVendor.size} store)", formatPkr(shippingTotal), extended.coralAccent)
                if (discount > 0.0) {
                    Spacer(Modifier.height(4.dp))
                    SummaryAmountRow("Coupon (${appliedCoupon?.code ?: ""})", "-${formatPkr(discount)}", extended.success)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Grand Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(formatPkr(grandTotal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        selectedAddress?.let { onConfirmOrder(it, expressDelivery) }
                    },
                    enabled = !busy && selectedAddress != null && selectedItems.isNotEmpty(),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.coralAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("place_order_button")
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = "Place COD Order • ${formatPkr(grandTotal)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showAddAddressDialog) {
        AddAddressDialog(
            defaultName = defaultRecipientName,
            onDismiss = { showAddAddressDialog = false },
            onSave = { label, name, phone, street, city, province, postal ->
                onAddAddress(label, name, phone, street, city, province, postal, addresses.isEmpty())
                showAddAddressDialog = false
            }
        )
    }
}

@Composable
private fun DeliveryOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = ShopSphereThemeTokens.extended
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.4.dp,
            if (selected) extended.coralAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalShipping,
                    contentDescription = title,
                    tint = if (selected) extended.coralAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AddAddressDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    var label by remember { mutableStateOf("Home") }
    var recipient by remember { mutableStateOf(defaultName) }
    var phone by remember { mutableStateOf("+92 300 ") }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Lahore") }
    var province by remember { mutableStateOf("Punjab") }
    var postal by remember { mutableStateOf("54660") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Delivery Address") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home/Office)") }, singleLine = true)
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+92...)") }, singleLine = true)
                OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / House / Block") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = province, onValueChange = { province = it }, label = { Text("Province") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("Postal Code") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(label, recipient, phone, street, city, province, postal) },
                enabled = label.isNotBlank() && recipient.isNotBlank() && phone.trim().length >= 5 && street.trim().length >= 3
            ) { Text("Save Address") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
