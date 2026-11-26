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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.VendorOrder
import com.example.data.model.formatPkr
import com.example.data.model.formatShortDate
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorStateView
import com.example.ui.components.LoadingStateView
import com.example.ui.components.OrderStatusTimeline
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShopSphereThemeTokens
import com.example.ui.viewmodel.UiState

@Composable
fun CustomerOrdersScreen(
    ordersState: UiState<List<Order>>,
    vendorOrders: List<VendorOrder>,
    onOrderClick: (Order) -> Unit,
    onExploreCatalog: () -> Unit
) {
    val extended = ShopSphereThemeTokens.extended

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text(
                text = "My Orders",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Track multi-vendor shipments and order receipts",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        when (ordersState) {
            is UiState.Loading -> LoadingStateView()
            is UiState.Error -> ErrorStateView(ordersState.message)
            is UiState.Success -> {
                val orders = ordersState.data
                if (orders.isEmpty()) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        EmptyStateView(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No orders placed yet",
                            subtitle = "When you purchase from ShopSphere vendors, your live parcel tracking timeline will appear here.",
                            ctaLabel = "Start Shopping",
                            onCtaClick = onExploreCatalog
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(orders, key = { it.id }) { order ->
                            val subOrders = vendorOrders.filter { it.parentOrderId == order.id }
                            val derivedStatus = deriveParentOrderStatus(order, subOrders)
                            val isCancelled = derivedStatus == OrderStatus.CANCELLED || derivedStatus == OrderStatus.REFUNDED

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOrderClick(order) }
                                    .testTag("order_card_${order.id}"),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${order.orderNumber} • ${formatShortDate(order.createdAt)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        StatusPill(
                                            label = derivedStatus.label,
                                            containerColor = if (isCancelled) MaterialTheme.colorScheme.errorContainer else extended.successSoft,
                                            contentColor = if (isCancelled) MaterialTheme.colorScheme.error else extended.success
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ProductImage(
                                            imageKey = order.primaryItemImageKey,
                                            contentDescription = order.primaryItemName,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = order.primaryItemName,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${order.itemCount} item(s) • ${order.vendorCount} vendor shipment(s)",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "${formatPkr(order.grandTotalPkr)} • ${order.parsedPayment.label}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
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
}

@Composable
fun TrackOrderScreen(
    order: Order,
    vendorOrders: List<VendorOrder>,
    onBack: () -> Unit,
    onGoHome: () -> Unit,
    onCancelOrder: () -> Unit,
    onRequestReturn: () -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val subOrders = remember(vendorOrders, order.id) {
        vendorOrders.filter { it.parentOrderId == order.id }
    }
    var selectedShipmentId by remember(subOrders) { mutableStateOf(subOrders.firstOrNull()?.id) }
    val activeShipment = subOrders.firstOrNull { it.id == selectedShipmentId } ?: subOrders.firstOrNull()
    val effectiveStatus = activeShipment?.parsedStatus ?: order.parsedStatus

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header matching Track Order mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Track Order",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onGoHome) {
                Icon(Icons.Rounded.Home, contentDescription = "Home")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Product & Order Hero Card matching mockup
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductImage(
                            imageKey = activeShipment?.primaryItemImageKey ?: order.primaryItemImageKey,
                            contentDescription = order.primaryItemName,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeShipment?.primaryItemName ?: order.primaryItemName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatPkr(activeShipment?.subtotalPkr ?: order.grandTotalPkr),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Qty: ${activeShipment?.itemCount ?: order.itemCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${order.orderNumber} • ${order.parsedPayment.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = extended.success,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (activeShipment != null && activeShipment.trackingNumber.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        tint = extended.coralAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Tracking: ${activeShipment.trackingNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.coralAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Multi-vendor shipment selector pills
            if (subOrders.size > 1) {
                item {
                    Column {
                        Text(
                            text = "Vendor Shipments (${subOrders.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(subOrders, key = { it.id }) { sub ->
                                FilterChip(
                                    selected = sub.id == activeShipment?.id,
                                    onClick = { selectedShipmentId = sub.id },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(sub.vendorName) }
                                )
                            }
                        }
                    }
                }
            }

            // Visual Order Tracking Timeline (matching Track Order mockup!)
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Track Order",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (activeShipment != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Fulfilled by ${activeShipment.vendorName} • ${activeShipment.itemsSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        OrderStatusTimeline(
                            currentStatus = effectiveStatus,
                            orderDateLabel = formatShortDate(activeShipment?.updatedAt ?: order.createdAt)
                        )
                    }
                }
            }

            // Invoice & Delivery Details Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Delivery & Invoice Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${order.shippingLabel}: ${order.shippingAddressLine}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        InvoiceRow("Items Subtotal", formatPkr(order.itemSubtotalPkr))
                        InvoiceRow("Multi-Vendor Shipping", formatPkr(order.shippingTotalPkr))
                        if (order.discountTotalPkr > 0) {
                            InvoiceRow("Discount", "-${formatPkr(order.discountTotalPkr)}")
                        }
                        InvoiceRow("Grand Total", formatPkr(order.grandTotalPkr), bold = true)
                    }
                }
            }

            // Eligible Customer Actions (Cancel or Return)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (order.parsedStatus == OrderStatus.PENDING_CONFIRMATION || order.parsedStatus == OrderStatus.CONFIRMED) {
                        OutlinedButton(
                            onClick = onCancelOrder,
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Cancel Order")
                        }
                    }
                    if (effectiveStatus == OrderStatus.DELIVERED && order.parsedStatus != OrderStatus.RETURN_REQUESTED) {
                        Button(
                            onClick = onRequestReturn,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Request Return")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InvoiceRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun deriveParentOrderStatus(order: Order, subOrders: List<VendorOrder>): OrderStatus {
    if (order.parsedStatus == OrderStatus.CANCELLED || order.parsedStatus == OrderStatus.REFUNDED) {
        return order.parsedStatus
    }
    if (subOrders.isEmpty()) return order.parsedStatus
    val statuses = subOrders.map { it.parsedStatus }
    if (statuses.all { it == OrderStatus.DELIVERED }) return OrderStatus.DELIVERED
    if (statuses.all { it == OrderStatus.CANCELLED }) return OrderStatus.CANCELLED
    return statuses.maxByOrNull { it.stepIndex } ?: order.parsedStatus
}
