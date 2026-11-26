package com.example.ui.vendor

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.LedgerEntry
import com.example.data.model.OrderStatus
import com.example.data.model.PayoutRequest
import com.example.data.model.Product
import com.example.data.model.Vendor
import com.example.data.model.VendorApplicationStatus
import com.example.data.model.VendorOrder
import com.example.data.model.formatPkr
import com.example.data.model.formatShortDate
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.ShopSphereThemeTokens

@Composable
fun VendorPortalScreen(
    myVendors: List<Vendor>,
    myProducts: List<Product>,
    myOrders: List<VendorOrder>,
    myLedger: List<LedgerEntry>,
    myPayouts: List<PayoutRequest>,
    categories: List<Category>,
    onBackToShopping: () -> Unit,
    onApplyVendor: (storeName: String, desc: String, city: String, province: String, cat: String) -> Unit,
    onCreateProduct: (
        vendor: Vendor,
        name: String,
        brand: String,
        desc: String,
        material: String,
        categoryId: String,
        categoryName: String,
        sku: String,
        imageKey: String,
        price: Double,
        origPrice: Double,
        stock: Int,
        sizes: List<String>,
        colors: List<String>
    ) -> Unit,
    onUpdateStockPrice: (productId: String, price: Double, origPrice: Double, stock: Int) -> Unit,
    onAdvanceOrder: (VendorOrder, OrderStatus, String?) -> Unit,
    onRequestPayout: (Vendor, Double, String) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val activeVendor = myVendors.firstOrNull { it.parsedStatus == VendorApplicationStatus.APPROVED } ?: myVendors.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Seller Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Seller Center",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = activeVendor?.storeName ?: "Launch your ShopSphere store",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onBackToShopping,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Shop Mode")
            }
        }

        if (activeVendor == null) {
            VendorRegistrationForm(onApplyVendor = onApplyVendor)
            return
        }

        if (activeVendor.parsedStatus != VendorApplicationStatus.APPROVED) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    icon = Icons.Rounded.Storefront,
                    title = "Application ${activeVendor.parsedStatus.label}",
                    subtitle = buildString {
                        append("Store '${activeVendor.storeName}' (${activeVendor.city}) is currently ${activeVendor.parsedStatus.label}. ")
                        if (activeVendor.rejectionReason.isNotBlank()) {
                            append("Note: ${activeVendor.rejectionReason}")
                        } else {
                            append("Selling tools unlock automatically once an administrator approves your store.")
                        }
                    },
                    ctaLabel = "Return to Marketplace",
                    onCtaClick = onBackToShopping
                )
            }
            return
        }

        var selectedTab by remember { mutableIntStateOf(0) }
        val tabs = listOf("Overview", "Products (${myProducts.size})", "Orders (${myOrders.size})", "Finance")
        var showAddProduct by remember { mutableStateOf(false) }
        var showPayoutDialog by remember { mutableStateOf(false) }
        var editingProduct by remember { mutableStateOf<Product?>(null) }
        var shippingOrder by remember { mutableStateOf<VendorOrder?>(null) }

        // Authoritative ledger-derived financial metrics
        val grossSales = remember(myLedger) { myLedger.filter { it.entryType == "SALE_CREDIT" }.sumOf { it.grossAmountPkr } }
        val commissionTotal = remember(myLedger) { myLedger.filter { it.entryType == "SALE_CREDIT" }.sumOf { it.commissionPkr } }
        val ledgerNetBalance = remember(myLedger) { myLedger.sumOf { it.netAmountPkr }.coerceAtLeast(0.0) }
        val pendingPayouts = remember(myPayouts) {
            myPayouts.filter { it.status in listOf("REQUESTED", "UNDER_REVIEW", "APPROVED") }.sumOf { it.amountPkr }
        }
        val availableBalance = (ledgerNetBalance - pendingPayouts).coerceAtLeast(0.0)

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                // Vendor Overview
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DashboardMetricCard(
                                title = "Gross Sales",
                                value = formatPkr(grossSales),
                                subtitle = "${myOrders.size} sub-orders",
                                icon = Icons.Rounded.TrendingUp,
                                accentColor = extended.success,
                                accentSoft = extended.successSoft,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetricCard(
                                title = "Available Balance",
                                value = formatPkr(availableBalance),
                                subtitle = "Ledger verified",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                accentColor = MaterialTheme.colorScheme.primary,
                                accentSoft = extended.mintSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            DashboardMetricCard(
                                title = "Commission (${activeVendor.commissionRate.toInt()}%)",
                                value = formatPkr(commissionTotal),
                                subtitle = "Platform deduction",
                                icon = Icons.Rounded.Payments,
                                accentColor = extended.coralAccent,
                                accentSoft = extended.coralSoft,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetricCard(
                                title = "Low Stock Alerts",
                                value = myProducts.count { it.stock <= 10L }.toString(),
                                subtitle = "of ${myProducts.size} listings",
                                icon = Icons.Rounded.Inventory2,
                                accentColor = extended.warning,
                                accentSoft = extended.warningSoft,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showAddProduct = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("vendor_add_product_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Product")
                            }
                            OutlinedButton(
                                onClick = { showPayoutDialog = true },
                                shape = RoundedCornerShape(16.dp),
                                enabled = availableBalance >= 500.0,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Request Payout")
                            }
                        }
                    }
                }
            }

            1 -> {
                // Vendor Products & Inventory
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showAddProduct = true },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Create New Listing")
                        }
                    }
                    if (myProducts.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.ShoppingBag,
                                title = "No products yet",
                                subtitle = "Add your first product with sizes, PKR pricing, and live inventory."
                            )
                        }
                    } else {
                        items(myProducts, key = { it.id }) { prod ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ProductImage(
                                        imageKey = prod.imageKey,
                                        contentDescription = prod.name,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${formatPkr(prod.pricePkr)} • Stock: ${prod.stock} • SKU ${prod.sku}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        StatusPill(
                                            label = prod.parsedModeration.label,
                                            containerColor = if (prod.moderationStatus == "APPROVED") extended.successSoft else extended.warningSoft,
                                            contentColor = if (prod.moderationStatus == "APPROVED") extended.success else extended.warning
                                        )
                                    }
                                    TextButton(onClick = { editingProduct = prod }) {
                                        Text("Edit")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Vendor Order Fulfillment Queue
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (myOrders.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "No seller orders yet",
                                subtitle = "Customer orders containing your products will automatically split into your fulfillment queue."
                            )
                        }
                    } else {
                        items(myOrders, key = { it.id }) { vo ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${vo.orderNumber} • ${vo.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        StatusPill(
                                            label = vo.parsedStatus.label,
                                            containerColor = extended.mintSurface,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(vo.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "Net Payable: ${formatPkr(vo.vendorNetPkr)} (Commission ${formatPkr(vo.commissionPkr)}) • ${vo.shippingCity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extended.success,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (vo.trackingNumber.isNotBlank()) {
                                        Text("Tracking: ${vo.trackingNumber}", style = MaterialTheme.typography.labelSmall, color = extended.coralAccent)
                                    }
                                    val nextStep = nextFulfillmentStatus(vo.parsedStatus)
                                    if (nextStep != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    if (nextStep == OrderStatus.SHIPPED) {
                                                        shippingOrder = vo
                                                    } else {
                                                        onAdvanceOrder(vo, nextStep, null)
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Mark ${nextStep.label}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Immutable Financial Ledger & Payouts
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text("Payable Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f))
                                Text(formatPkr(availableBalance), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Pending Payouts: ${formatPkr(pendingPayouts)} • Derived from ${myLedger.size} immutable ledger entries",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = { showPayoutDialog = true },
                                    enabled = availableBalance >= 500.0,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text("Request Bank / IBFT Payout", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (myPayouts.isNotEmpty()) {
                        item {
                            Text("Payout Requests", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        items(myPayouts, key = { it.id }) { pay ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(formatPkr(pay.amountPkr), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(pay.bankAccountLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (pay.referenceCode.isNotBlank()) {
                                            Text("Ref: ${pay.referenceCode}", style = MaterialTheme.typography.labelSmall, color = extended.success)
                                        }
                                    }
                                    StatusPill(
                                        label = pay.parsedStatus.label,
                                        containerColor = if (pay.status == "COMPLETED") extended.successSoft else extended.warningSoft,
                                        contentColor = if (pay.status == "COMPLETED") extended.success else extended.warning
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Text("Immutable Financial Ledger", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(myLedger, key = { it.id }) { entry ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.note, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(formatShortDate(entry.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = "${if (entry.netAmountPkr >= 0) "+" else ""}${formatPkr(entry.netAmountPkr)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (entry.netAmountPkr >= 0) extended.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showAddProduct) {
            AddProductDialog(
                categories = categories,
                onDismiss = { showAddProduct = false },
                onCreate = { name, brand, desc, material, catId, catName, sku, imageKey, price, origPrice, stock ->
                    onCreateProduct(
                        activeVendor, name, brand, desc, material, catId, catName, sku, imageKey,
                        price, origPrice, stock, listOf("S", "M", "L", "XL"), listOf("Signature", "Midnight")
                    )
                    showAddProduct = false
                }
            )
        }

        if (editingProduct != null) {
            val target = editingProduct!!
            var priceStr by remember(target.id) { mutableStateOf(target.pricePkr.toInt().toString()) }
            var stockStr by remember(target.id) { mutableStateOf(target.stock.toString()) }
            AlertDialog(
                onDismissRequest = { editingProduct = null },
                title = { Text("Update ${target.name}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = priceStr, onValueChange = { priceStr = it.filter(Char::isDigit) }, label = { Text("Selling Price (PKR)") })
                        OutlinedTextField(value = stockStr, onValueChange = { stockStr = it.filter(Char::isDigit) }, label = { Text("Available Stock") })
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val p = priceStr.toDoubleOrNull() ?: target.pricePkr
                        val s = stockStr.toIntOrNull() ?: target.stock.toInt()
                        onUpdateStockPrice(target.id, p, maxOf(target.originalPricePkr, p), s)
                        editingProduct = null
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { editingProduct = null }) { Text("Cancel") } }
            )
        }

        if (shippingOrder != null) {
            val target = shippingOrder!!
            var tracking by remember { mutableStateOf("TCS-PK-${(10000..99999).random()}") }
            AlertDialog(
                onDismissRequest = { shippingOrder = null },
                title = { Text("Dispatch Shipment ${target.orderNumber}") },
                text = {
                    OutlinedTextField(
                        value = tracking,
                        onValueChange = { tracking = it },
                        label = { Text("Courier Tracking Number") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        onAdvanceOrder(target, OrderStatus.SHIPPED, tracking)
                        shippingOrder = null
                    }) { Text("Confirm Shipped") }
                },
                dismissButton = { TextButton(onClick = { shippingOrder = null }) { Text("Cancel") } }
            )
        }

        if (showPayoutDialog) {
            var amountStr by remember { mutableStateOf(availableBalance.toInt().toString()) }
            var bankLabel by remember { mutableStateOf("Meezan Bank IBFT ****4821") }
            AlertDialog(
                onDismissRequest = { showPayoutDialog = false },
                title = { Text("Request Vendor Payout") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Eligible Balance: ${formatPkr(availableBalance)}", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = amountStr, onValueChange = { amountStr = it.filter(Char::isDigit) }, label = { Text("Amount (Min Rs 500)") })
                        OutlinedTextField(value = bankLabel, onValueChange = { bankLabel = it }, label = { Text("Bank / Wallet Account Label") })
                    }
                },
                confirmButton = {
                    val amt = amountStr.toDoubleOrNull() ?: 0.0
                    Button(
                        onClick = {
                            onRequestPayout(activeVendor, amt, bankLabel)
                            showPayoutDialog = false
                        },
                        enabled = amt in 500.0..availableBalance && bankLabel.trim().length >= 4
                    ) { Text("Submit Request") }
                },
                dismissButton = { TextButton(onClick = { showPayoutDialog = false }) { Text("Cancel") } }
            )
        }
    }
}

private fun nextFulfillmentStatus(current: OrderStatus): OrderStatus? = when (current) {
    OrderStatus.PENDING_CONFIRMATION -> OrderStatus.CONFIRMED
    OrderStatus.CONFIRMED -> OrderStatus.PROCESSING
    OrderStatus.PROCESSING -> OrderStatus.PACKED
    OrderStatus.PACKED -> OrderStatus.SHIPPED
    OrderStatus.SHIPPED -> OrderStatus.OUT_FOR_DELIVERY
    OrderStatus.OUT_FOR_DELIVERY -> OrderStatus.DELIVERED
    else -> null
}

@Composable
private fun VendorRegistrationForm(
    onApplyVendor: (String, String, String, String, String) -> Unit
) {
    var storeName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Lahore") }
    var province by remember { mutableStateOf("Punjab") }
    var category by remember { mutableStateOf("Apparel") }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Register Your ShopSphere Store", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Submit your business profile for admin approval. Selling permissions unlock once verified.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("Store Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Store Description & Policies") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = province, onValueChange = { province = it }, label = { Text("Province") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Primary Category") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { onApplyVendor(storeName, description, city, province, category) },
                        enabled = storeName.trim().length >= 2 && description.trim().length >= 5,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Submit Vendor Application", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddProductDialog(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String, String, String, String, Double, Double, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var material by remember { mutableStateOf("Premium Combed Cotton") }
    var sku by remember { mutableStateOf("SS-${(1000..9999).random()}") }
    var priceStr by remember { mutableStateOf("4500") }
    var origStr by remember { mutableStateOf("5800") }
    var stockStr by remember { mutableStateOf("25") }
    var imageKey by remember { mutableStateOf("denim") }
    val defaultCat = categories.firstOrNull()

    // Zero-permission Android Photo Picker (Google Play compliant!)
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            imageKey = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Marketplace Product") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = priceStr, onValueChange = { priceStr = it.filter(Char::isDigit) }, label = { Text("Price (PKR)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = origStr, onValueChange = { origStr = it.filter(Char::isDigit) }, label = { Text("MRP (PKR)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = stockStr, onValueChange = { stockStr = it.filter(Char::isDigit) }, label = { Text("Stock Qty") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (imageKey.startsWith("content://")) "Photo Selected" else "Pick Product Photo (Optional)")
                    }
                }
            }
        },
        confirmButton = {
            val price = priceStr.toDoubleOrNull() ?: 0.0
            val orig = origStr.toDoubleOrNull() ?: price
            val stock = stockStr.toIntOrNull() ?: 0
            Button(
                onClick = {
                    onCreate(
                        name, brand, description, material,
                        defaultCat?.id ?: "cat_fashion", defaultCat?.name ?: "Apparel",
                        sku, imageKey, price, orig, stock
                    )
                },
                enabled = name.trim().length >= 2 && description.trim().length >= 5 && price > 0.0
            ) { Text("Publish") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
