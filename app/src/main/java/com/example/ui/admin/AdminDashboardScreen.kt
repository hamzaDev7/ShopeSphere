package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AuditLog
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PayoutRequest
import com.example.data.model.PayoutStatus
import com.example.data.model.PlatformSetting
import com.example.data.model.Product
import com.example.data.model.ProductModerationStatus
import com.example.data.model.Vendor
import com.example.data.model.VendorApplicationStatus
import com.example.data.model.VendorOrder
import com.example.data.model.formatDateTime
import com.example.data.model.formatPkr
import com.example.data.model.formatShortDate
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShopSphereThemeTokens

@Composable
fun AdminDashboardScreen(
    vendors: List<Vendor>,
    products: List<Product>,
    orders: List<Order>,
    vendorOrders: List<VendorOrder>,
    payouts: List<PayoutRequest>,
    auditLogs: List<AuditLog>,
    settings: PlatformSetting,
    busy: Boolean,
    onBackToShopping: () -> Unit,
    onSeedDemoMarketplace: () -> Unit,
    onUpdateVendor: (Vendor, VendorApplicationStatus, Double, String?) -> Unit,
    onModerateProduct: (Product, String, Boolean) -> Unit,
    onUpdateProductStockPrice: (String, Double, Double, Int) -> Unit,
    onUpdateOrderStatus: (Order, OrderStatus, String) -> Unit,
    onProcessPayout: (PayoutRequest, String, String?, String?) -> Unit,
    onSaveSettings: (Double, Double, Double, Boolean, Boolean, Boolean) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Vendors", "Inventory", "Orders & Payouts", "Settings")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Ecomic-inspired Admin Top Command Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToShopping,
                            modifier = Modifier.testTag("admin_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Storefront"
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(extended.adminIndigoSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Admin Command Center",
                                tint = extended.adminIndigo,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Admin Command Center",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ShopSphere Marketplace Operations • PKR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = extended.adminIndigo
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            modifier = Modifier.testTag("admin_tab_$index"),
                            text = {
                                Text(
                                    text = title,
                                    fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> AdminOverviewTab(
                vendors = vendors,
                products = products,
                orders = orders,
                vendorOrders = vendorOrders,
                payouts = payouts,
                auditLogs = auditLogs,
                busy = busy,
                onSeedDemoMarketplace = onSeedDemoMarketplace,
                onJumpToTab = { selectedTab = it }
            )
            1 -> AdminVendorsTab(
                vendors = vendors,
                onUpdateVendor = onUpdateVendor
            )
            2 -> AdminInventoryTab(
                products = products,
                onModerateProduct = onModerateProduct,
                onUpdateProductStockPrice = onUpdateProductStockPrice
            )
            3 -> AdminOrdersAndPayoutsTab(
                orders = orders,
                payouts = payouts,
                onUpdateOrderStatus = onUpdateOrderStatus,
                onProcessPayout = onProcessPayout
            )
            4 -> AdminSettingsTab(
                settings = settings,
                busy = busy,
                onSaveSettings = onSaveSettings
            )
        }
    }
}

@Composable
private fun AdminOverviewTab(
    vendors: List<Vendor>,
    products: List<Product>,
    orders: List<Order>,
    vendorOrders: List<VendorOrder>,
    payouts: List<PayoutRequest>,
    auditLogs: List<AuditLog>,
    busy: Boolean,
    onSeedDemoMarketplace: () -> Unit,
    onJumpToTab: (Int) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val totalGmv = remember(orders) {
        orders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.grandTotalPkr }
    }
    val platformCommission = remember(vendorOrders) {
        vendorOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.commissionPkr }
    }
    val pendingVendors = remember(vendors) {
        vendors.count {
            it.parsedStatus == VendorApplicationStatus.SUBMITTED ||
                it.parsedStatus == VendorApplicationStatus.UNDER_REVIEW
        }
    }
    val pendingProducts = remember(products) {
        products.count { it.parsedModeration == ProductModerationStatus.PENDING }
    }
    val pendingPayouts = remember(payouts) {
        payouts.count { it.parsedStatus == PayoutStatus.REQUESTED || it.parsedStatus == PayoutStatus.UNDER_REVIEW }
    }

    val chartPoints = remember(orders) {
        val recent = orders.take(7).reversed().map { it.grandTotalPkr.toFloat() }
        if (recent.size >= 2) recent else listOf(18500f, 24200f, 21800f, 34900f, 31200f, 42600f, maxOf(48500f, totalGmv.toFloat()))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Quick Seed Marketplace Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = extended.adminIndigo),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Marketplace Demo Bootstrap",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${vendors.size} stores • ${products.size} products • ${orders.size} orders live in Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onSeedDemoMarketplace,
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = extended.adminIndigo
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_seed_catalog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Seed Marketplace",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Seed", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2x2 KPI Metric Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardMetricCard(
                    title = "Total GMV",
                    value = formatPkr(totalGmv),
                    subtitle = "${orders.size} total orders",
                    icon = Icons.Rounded.TrendingUp,
                    accentColor = extended.adminIndigo,
                    accentSoft = extended.adminIndigoSoft,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Commission",
                    value = formatPkr(platformCommission),
                    subtitle = "Platform revenue",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    accentColor = extended.success,
                    accentSoft = extended.successSoft,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DashboardMetricCard(
                    title = "Seller Queue",
                    value = "$pendingVendors pending",
                    subtitle = "${vendors.count { it.active }} active stores",
                    icon = Icons.Rounded.Storefront,
                    accentColor = extended.coralAccent,
                    accentSoft = extended.coralSoft,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToTab(1) }
                )
                DashboardMetricCard(
                    title = "Moderation",
                    value = "$pendingProducts items",
                    subtitle = "$pendingPayouts payouts waiting",
                    icon = Icons.Rounded.Inventory2,
                    accentColor = extended.warning,
                    accentSoft = extended.warningSoft,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToTab(2) }
                )
            }
        }

        // Ecomic-style Sales Trend Line/Area Canvas Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Sales Overview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Recent multi-vendor GMV trajectory (PKR)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = "Live Ledger",
                            containerColor = extended.successSoft,
                            contentColor = extended.success
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    SalesTrendChart(
                        points = chartPoints,
                        lineColor = extended.adminIndigo,
                        gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val delivered = orders.count { it.parsedStatus == OrderStatus.DELIVERED }
                        val active = orders.count {
                            it.parsedStatus != OrderStatus.DELIVERED && it.parsedStatus != OrderStatus.CANCELLED
                        }
                        val cancelled = orders.count { it.parsedStatus == OrderStatus.CANCELLED }
                        StatusPill("Active: $active", extended.adminIndigoSoft, extended.adminIndigo)
                        StatusPill("Delivered: $delivered", extended.successSoft, extended.success)
                        StatusPill("Cancelled: $cancelled", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // Recent Audit Trail
        item {
            Text(
                text = "Recent Admin Audit Trail",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (auditLogs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No audit events recorded yet. Approvals, moderation, and payout settlements are logged immutably here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(auditLogs.take(12), key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(extended.adminIndigoSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GppGood,
                                contentDescription = "Audit Event",
                                tint = extended.adminIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.action.replace('_', ' '),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = log.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${log.adminEmail} • ${formatDateTime(log.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesTrendChart(
    points: List<Float>,
    lineColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val padX = 14f
        val padY = 16f
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        // Subtle horizontal grid lines
        for (i in 0..3) {
            val y = padY + (usableH / 3f) * i
            drawLine(
                color = gridColor,
                start = Offset(padX, y),
                end = Offset(w - padX, y),
                strokeWidth = 1.5f
            )
        }

        val maxVal = (points.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val minVal = (points.minOrNull() ?: 0f).coerceAtMost(maxVal * 0.6f)
        val span = (maxVal - minVal).coerceAtLeast(1f)

        val coords = points.mapIndexed { idx, value ->
            val x = padX + (usableW * idx / (points.size - 1).coerceAtLeast(1))
            val normalized = ((value - minVal) / span).coerceIn(0f, 1f)
            val y = padY + usableH * (1f - normalized)
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 1 until coords.size) {
                val prev = coords[i - 1]
                val curr = coords[i]
                val ctrlX = (prev.x + curr.x) / 2f
                cubicTo(ctrlX, prev.y, ctrlX, curr.y, curr.x, curr.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(coords.last().x, h - padY)
            lineTo(coords.first().x, h - padY)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
                startY = padY,
                endY = h - padY
            )
        )

        drawPath(
            path = strokePath,
            color = lineColor,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )

        coords.forEach { pt ->
            drawCircle(color = Color.White, radius = 8f, center = pt)
            drawCircle(color = lineColor, radius = 5f, center = pt)
        }
    }
}

@Composable
private fun AdminVendorsTab(
    vendors: List<Vendor>,
    onUpdateVendor: (Vendor, VendorApplicationStatus, Double, String?) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var editingVendor by remember { mutableStateOf<Vendor?>(null) }
    var rejectingVendor by remember { mutableStateOf<Vendor?>(null) }

    if (vendors.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyStateView(
                icon = Icons.Rounded.Storefront,
                title = "No seller stores yet",
                subtitle = "Seed the demo marketplace from Overview or wait for vendor onboarding applications."
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(vendors, key = { it.id }) { vendor ->
            val status = vendor.parsedStatus
            val (bg, fg) = when (status) {
                VendorApplicationStatus.APPROVED -> extended.successSoft to extended.success
                VendorApplicationStatus.REJECTED, VendorApplicationStatus.SUSPENDED ->
                    MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                else -> extended.warningSoft to extended.warning
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_vendor_card_${vendor.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = vendor.storeName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${vendor.ownerName} • ${vendor.city}, ${vendor.province}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(status.label, bg, fg)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = vendor.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Commission: ${vendor.commissionRate}% • ${vendor.businessCategory}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { editingVendor = vendor },
                            modifier = Modifier.testTag("edit_commission_${vendor.id}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit commission", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Commission")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (status != VendorApplicationStatus.APPROVED) {
                            Button(
                                onClick = {
                                    onUpdateVendor(vendor, VendorApplicationStatus.APPROVED, vendor.commissionRate, null)
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = extended.success),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("approve_vendor_${vendor.id}")
                            ) {
                                Text("Approve", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (status == VendorApplicationStatus.APPROVED) {
                            OutlinedButton(
                                onClick = {
                                    onUpdateVendor(vendor, VendorApplicationStatus.SUSPENDED, vendor.commissionRate, "Suspended by Admin")
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("suspend_vendor_${vendor.id}")
                            ) {
                                Text("Suspend", color = MaterialTheme.colorScheme.error)
                            }
                        } else if (status != VendorApplicationStatus.REJECTED) {
                            OutlinedButton(
                                onClick = { rejectingVendor = vendor },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("reject_vendor_${vendor.id}")
                            ) {
                                Text("Reject", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    editingVendor?.let { vendor ->
        var rateInput by remember(vendor.id) { mutableStateOf(vendor.commissionRate.toString()) }
        AlertDialog(
            onDismissRequest = { editingVendor = null },
            title = { Text("Commission Rate • ${vendor.storeName}") },
            text = {
                OutlinedTextField(
                    value = rateInput,
                    onValueChange = { rateInput = it },
                    label = { Text("Platform Commission (%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = rateInput.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: vendor.commissionRate
                    onUpdateVendor(vendor, vendor.parsedStatus, parsed, vendor.rejectionReason.ifBlank { null })
                    editingVendor = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingVendor = null }) { Text("Cancel") }
            }
        )
    }

    rejectingVendor?.let { vendor ->
        var reason by remember(vendor.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectingVendor = null },
            title = { Text("Reject ${vendor.storeName}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection reason") },
                    placeholder = { Text("Incomplete business verification details") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateVendor(
                            vendor,
                            VendorApplicationStatus.REJECTED,
                            vendor.commissionRate,
                            reason.trim().ifBlank { "Does not meet seller verification policy" }
                        )
                        rejectingVendor = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Confirm Reject") }
            },
            dismissButton = {
                TextButton(onClick = { rejectingVendor = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminInventoryTab(
    products: List<Product>,
    onModerateProduct: (Product, String, Boolean) -> Unit,
    onUpdateProductStockPrice: (String, Double, Double, Int) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") } // ALL, PENDING, LOW, OUT
    var restockTarget by remember { mutableStateOf<Product?>(null) }

    val totalAssetValue = remember(products) { products.sumOf { it.pricePkr * it.stock.coerceAtLeast(0L) } }
    val inStockCount = remember(products) { products.count { it.stock > 10L } }
    val lowStockCount = remember(products) { products.count { it.stock in 1L..10L } }
    val outStockCount = remember(products) { products.count { it.stock <= 0L } }
    val totalCount = products.size.coerceAtLeast(1)

    val filtered = remember(products, search, filter) {
        val q = search.trim().lowercase()
        products.filter { p ->
            val matchQ = q.isEmpty() || p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) || p.vendorName.lowercase().contains(q)
            val matchF = when (filter) {
                "PENDING" -> p.parsedModeration == ProductModerationStatus.PENDING
                "LOW" -> p.stock in 1L..10L
                "OUT" -> p.stock <= 0L
                else -> true
            }
            matchQ && matchF
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fixoria-inspired Inventory Health Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "TOTAL ASSET VALUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatPkr(totalAssetValue),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${products.size} SKUs tracked",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "In stock: $inStockCount • Low: $lowStockCount • Out: $outStockCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // Segmented stock health bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (inStockCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(inStockCount.toFloat() / totalCount)
                                    .fillMaxHeight()
                                    .background(extended.success)
                            )
                        }
                        if (lowStockCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(lowStockCount.toFloat() / totalCount)
                                    .fillMaxHeight()
                                    .background(extended.warning)
                            )
                        }
                        if (outStockCount > 0) {
                            Box(
                                modifier = Modifier
                                    .weight(outStockCount.toFloat() / totalCount)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.error)
                            )
                        }
                    }
                }
            }
        }

        // Search + Filter Chips
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search SKU, product, or store...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search inventory") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_inventory_search")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "ALL" to "All (${products.size})",
                    "PENDING" to "Pending (${products.count { it.parsedModeration == ProductModerationStatus.PENDING }})",
                    "LOW" to "Low Stock ($lowStockCount)",
                    "OUT" to "Out of Stock ($outStockCount)"
                ).forEach { (key, label) ->
                    item {
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Inventory2,
                    title = "No matching inventory items",
                    subtitle = "Try clearing the filter or seeding the marketplace catalog."
                )
            }
        } else {
            items(filtered, key = { it.id }) { product ->
                val stockColors = when {
                    product.stock <= 0L -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                    product.stock <= 10L -> extended.warningSoft to extended.warning
                    else -> extended.successSoft to extended.success
                }
                val modColors = when (product.parsedModeration) {
                    ProductModerationStatus.APPROVED -> extended.successSoft to extended.success
                    ProductModerationStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                    ProductModerationStatus.PENDING -> extended.adminIndigoSoft to extended.adminIndigo
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProductImage(
                                imageKey = product.imageKey,
                                contentDescription = product.name,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${product.vendorName} • SKU ${product.sku.ifBlank { "N/A" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${formatPkr(product.pricePkr)} • ${product.stock} left",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusPill(product.stockStatusLabel, stockColors.first, stockColors.second)
                            StatusPill(product.parsedModeration.label, modColors.first, modColors.second)
                            if (product.featured) {
                                StatusPill("Featured", extended.coralSoft, extended.coralAccent)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (product.parsedModeration != ProductModerationStatus.APPROVED) {
                                Button(
                                    onClick = { onModerateProduct(product, "APPROVED", product.featured) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = extended.success),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Text("Approve", color = Color.White)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onModerateProduct(product, "APPROVED", !product.featured) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (product.featured) "Unfeature" else "Feature")
                                }
                            }
                            OutlinedButton(
                                onClick = { restockTarget = product },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Text("Restock")
                            }
                        }
                    }
                }
            }
        }
    }

    restockTarget?.let { p ->
        var priceText by remember(p.id) { mutableStateOf(p.pricePkr.toLong().toString()) }
        var stockText by remember(p.id) { mutableStateOf(p.stock.toString()) }
        AlertDialog(
            onDismissRequest = { restockTarget = null },
            title = { Text("Adjust Stock • ${p.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price (PKR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it },
                        label = { Text("Stock Quantity") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val newPrice = priceText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: p.pricePkr
                    val newStock = stockText.toIntOrNull()?.coerceAtLeast(0) ?: p.stock.toInt()
                    onUpdateProductStockPrice(p.id, newPrice, maxOf(p.originalPricePkr, newPrice), newStock)
                    restockTarget = null
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { restockTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminOrdersAndPayoutsTab(
    orders: List<Order>,
    payouts: List<PayoutRequest>,
    onUpdateOrderStatus: (Order, OrderStatus, String) -> Unit,
    onProcessPayout: (PayoutRequest, String, String?, String?) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    var settlingPayout by remember { mutableStateOf<PayoutRequest?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Vendor Payout Requests (${payouts.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (payouts.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No seller payout requests queued.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(payouts, key = { it.id }) { payout ->
                val st = payout.parsedStatus
                val (bg, fg) = when (st) {
                    PayoutStatus.COMPLETED -> extended.successSoft to extended.success
                    PayoutStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                    else -> extended.warningSoft to extended.warning
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = payout.vendorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = payout.bankAccountLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(st.label, bg, fg)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = formatPkr(payout.amountPkr),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (payout.referenceCode.isNotBlank()) {
                            Text(
                                text = "IBFT Ref: ${payout.referenceCode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.success
                            )
                        }
                        if (st != PayoutStatus.COMPLETED && st != PayoutStatus.REJECTED) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { settlingPayout = payout },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = extended.success),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Text("Settle Payout", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = { onProcessPayout(payout, "REJECTED", null, "Bank details mismatch") },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                ) {
                                    Text("Reject", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Platform Orders (${orders.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (orders.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No marketplace orders yet",
                    subtitle = "Orders placed by customers will appear here for oversight and payment verification."
                )
            }
        } else {
            items(orders, key = { it.id }) { order ->
                val status = order.parsedStatus
                val nextStatus = when (status) {
                    OrderStatus.PENDING_CONFIRMATION -> OrderStatus.CONFIRMED
                    OrderStatus.CONFIRMED -> OrderStatus.PROCESSING
                    OrderStatus.PROCESSING -> OrderStatus.PACKED
                    OrderStatus.PACKED -> OrderStatus.OUT_FOR_DELIVERY
                    OrderStatus.OUT_FOR_DELIVERY -> OrderStatus.DELIVERED
                    else -> null
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${order.orderNumber} • ${order.customerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${order.vendorCount} vendor(s) • ${order.paymentMethod} (${order.paymentStatus})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = status.label,
                                containerColor = if (status == OrderStatus.DELIVERED) extended.successSoft else extended.adminIndigoSoft,
                                contentColor = if (status == OrderStatus.DELIVERED) extended.success else extended.adminIndigo
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatPkr(order.grandTotalPkr),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = formatShortDate(order.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (nextStatus != null) {
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val payStatus = if (nextStatus == OrderStatus.DELIVERED) "PAID" else order.paymentStatus
                                    onUpdateOrderStatus(order, nextStatus, payStatus)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Advance to ${nextStatus.label}")
                            }
                        }
                    }
                }
            }
        }
    }

    settlingPayout?.let { payout ->
        var refCode by remember(payout.id) { mutableStateOf("IBFT-${System.currentTimeMillis() % 100000}") }
        AlertDialog(
            onDismissRequest = { settlingPayout = null },
            title = { Text("Complete Payout • ${payout.vendorName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Amount: ${formatPkr(payout.amountPkr)} to ${payout.bankAccountLabel}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = refCode,
                        onValueChange = { refCode = it },
                        label = { Text("Bank / IBFT Reference Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onProcessPayout(payout, "COMPLETED", refCode.trim(), null)
                    settlingPayout = null
                }) { Text("Mark Completed") }
            },
            dismissButton = {
                TextButton(onClick = { settlingPayout = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminSettingsTab(
    settings: PlatformSetting,
    busy: Boolean,
    onSaveSettings: (Double, Double, Double, Boolean, Boolean, Boolean) -> Unit
) {
    var commissionText by remember(settings.defaultCommissionRate) {
        mutableStateOf(settings.defaultCommissionRate.toString())
    }
    var stdShipText by remember(settings.standardShippingPkr) {
        mutableStateOf(settings.standardShippingPkr.toLong().toString())
    }
    var expShipText by remember(settings.expressShippingPkr) {
        mutableStateOf(settings.expressShippingPkr.toLong().toString())
    }
    var codEnabled by remember(settings.codEnabled) { mutableStateOf(settings.codEnabled) }
    var jazzCashEnabled by remember(settings.jazzCashEnabled) { mutableStateOf(settings.jazzCashEnabled) }
    var easypaisaEnabled by remember(settings.easypaisaEnabled) { mutableStateOf(settings.easypaisaEnabled) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Platform Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Commission & Shipping Rules (PKR)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = commissionText,
                        onValueChange = { commissionText = it },
                        label = { Text("Default Vendor Commission (%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = stdShipText,
                        onValueChange = { stdShipText = it },
                        label = { Text("Standard Shipping Fee per Vendor (PKR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expShipText,
                        onValueChange = { expShipText = it },
                        label = { Text("Express Shipping Fee per Vendor (PKR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = "Payment Gateways",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Pakistan Payment Channels",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    SettingToggleRow("Cash on Delivery (COD)", "Immediate order confirmation", codEnabled) {
                        codEnabled = it
                    }
                    SettingToggleRow("JazzCash Mobile Wallet", "Server-verified webhook channel", jazzCashEnabled) {
                        jazzCashEnabled = it
                    }
                    SettingToggleRow("Easypaisa Digital Wallet", "Server-verified webhook channel", easypaisaEnabled) {
                        easypaisaEnabled = it
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                commissionText.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: settings.defaultCommissionRate,
                                stdShipText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: settings.standardShippingPkr,
                                expShipText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: settings.expressShippingPkr,
                                codEnabled,
                                jazzCashEnabled,
                                easypaisaEnabled
                            )
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_settings_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Save Platform Configuration", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
