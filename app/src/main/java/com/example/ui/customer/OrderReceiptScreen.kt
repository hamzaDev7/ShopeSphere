package com.example.ui.customer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderReceiptSnapshot
import com.example.data.model.VendorOrder
import com.example.data.model.VendorShipmentReceipt
import com.example.data.model.formatDateTime
import com.example.data.model.formatPkr
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ShopSphereThemeTokens
import com.example.util.writeReceiptPdfToUri
import kotlinx.coroutines.launch

fun buildOrderReceiptFromOrder(
    order: Order,
    vendorOrders: List<VendorOrder>
): OrderReceiptSnapshot {
    val subOrders = vendorOrders.filter { it.parentOrderId == order.id }
    val shipments = subOrders.mapIndexed { idx, sub ->
        VendorShipmentReceipt(
            vendorOrderId = sub.id,
            vendorName = sub.vendorName,
            trackingNumber = sub.trackingNumber.ifBlank { "${order.effectiveTrackingNumber}-V${idx + 1}" },
            itemsSummary = sub.itemsSummary,
            itemCount = sub.itemCount.toInt(),
            subtotalPkr = sub.subtotalPkr,
            shippingFeePkr = sub.shippingFeePkr
        )
    }
    return OrderReceiptSnapshot(
        orderId = order.id,
        orderNumber = order.orderNumber,
        receiptNumber = order.effectiveReceiptNumber,
        trackingNumber = order.effectiveTrackingNumber,
        recipientName = order.effectiveRecipientName,
        recipientPhone = order.recipientPhone,
        shippingLabel = order.shippingLabel,
        shippingAddressLine = order.shippingAddressLine,
        shippingCity = order.shippingCity,
        paymentMethodLabel = order.parsedPayment.label,
        itemSubtotalPkr = order.itemSubtotalPkr,
        discountTotalPkr = order.discountTotalPkr,
        shippingTotalPkr = order.shippingTotalPkr,
        grandTotalPkr = order.grandTotalPkr,
        couponCode = order.couponCode,
        itemCount = order.itemCount.toInt(),
        placedAtLabel = formatDateTime(order.createdAt),
        shipments = shipments
    )
}

@Composable
fun OrderReceiptScreen(
    receipt: OrderReceiptSnapshot,
    onBack: () -> Unit,
    onTrackOrder: () -> Unit,
    onContinueShopping: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val extended = ShopSphereThemeTokens.extended
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingPdf by remember { mutableStateOf(false) }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                exportingPdf = true
                val res = writeReceiptPdfToUri(context, uri, receipt)
                exportingPdf = false
                res.fold(
                    onSuccess = {
                        onCopiedMessage("PDF receipt (${receipt.receiptNumber}.pdf) downloaded successfully!")
                    },
                    onFailure = { err ->
                        onCopiedMessage(err.localizedMessage ?: "Failed to save PDF receipt")
                    }
                )
            }
        }
    }

    fun copyText(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        onCopiedMessage("$label copied to clipboard")
    }

    fun formatFullReceiptText(): String = buildString {
        appendLine("SHOPSPHERE OFFICIAL ORDER RECEIPT")
        appendLine("Receipt No: ${receipt.receiptNumber}")
        appendLine("Order No: ${receipt.orderNumber}")
        appendLine("Tracking ID: ${receipt.trackingNumber}")
        appendLine("Placed At: ${receipt.placedAtLabel}")
        appendLine("Payment: ${receipt.paymentMethodLabel}")
        appendLine("Recipient: ${receipt.recipientName}")
        if (receipt.recipientPhone.isNotBlank()) appendLine("Phone: ${receipt.recipientPhone}")
        appendLine("Address (${receipt.shippingLabel}): ${receipt.shippingAddressLine}")
        appendLine("---")
        receipt.shipments.forEach { s ->
            appendLine("${s.vendorName} [${s.trackingNumber}]: ${s.itemsSummary} — ${formatPkr(s.subtotalPkr)}")
        }
        appendLine("---")
        appendLine("Subtotal: ${formatPkr(receipt.itemSubtotalPkr)}")
        appendLine("Shipping: ${formatPkr(receipt.shippingTotalPkr)}")
        if (receipt.discountTotalPkr > 0.0) {
            appendLine("Discount: -${formatPkr(receipt.discountTotalPkr)}")
        }
        appendLine("Total Payable on Delivery: ${formatPkr(receipt.grandTotalPkr)}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top App Bar with Back & Home buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("receipt_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Go Back"
                )
            }
            Text(
                text = "Order Receipt",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = onContinueShopping,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("receipt_home_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = "Back to Home"
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Order Confirmation Banner
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(EmeraldDeep, Color(0xFF146C5E))
                                )
                            )
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Order Confirmed",
                                tint = extended.mintHighlight,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Order Confirmed!",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Your official receipt & tracking ID have been generated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = receipt.receiptNumber,
                                containerColor = Color.White.copy(alpha = 0.16f),
                                contentColor = Color.White
                            )
                            StatusPill(
                                label = "Cash on Delivery",
                                containerColor = extended.coralAccent,
                                contentColor = Color.White
                            )
                        }
                    }
                }
            }

            // Prominent Tracking ID Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, extended.coralAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("receipt_tracking_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(extended.coralSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalShipping,
                                        contentDescription = "Tracking ID",
                                        tint = extended.coralAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "PARCEL TRACKING ID",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = receipt.trackingNumber,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = extended.coralAccent,
                                        modifier = Modifier.testTag("receipt_tracking_id_text")
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extended.mintSurface
                            ) {
                                IconButton(
                                    onClick = { copyText("Tracking ID", receipt.trackingNumber) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("receipt_copy_tracking_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Tracking ID",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Use this tracking ID to monitor live pickup, dispatch, and rider delivery updates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Recipient & Delivery Details Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recipient & Delivery",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = receipt.placedAtLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        ReceiptDetailRow(
                            icon = Icons.Rounded.Person,
                            label = "Recipient",
                            value = receipt.recipientName
                        )
                        if (receipt.recipientPhone.isNotBlank()) {
                            ReceiptDetailRow(
                                icon = Icons.Rounded.Phone,
                                label = "Contact Phone",
                                value = receipt.recipientPhone
                            )
                        }
                        ReceiptDetailRow(
                            icon = Icons.Rounded.LocationOn,
                            label = "Delivery (${receipt.shippingLabel})",
                            value = receipt.shippingAddressLine
                        )
                        ReceiptDetailRow(
                            icon = Icons.Rounded.Payments,
                            label = "Payment Method",
                            value = "${receipt.paymentMethodLabel} (Pay cash upon delivery)"
                        )
                    }
                }
            }

            // Shipment & Item Breakdown Card
            if (receipt.shipments.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Shipment Breakdown (${receipt.shipments.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            receipt.shipments.forEachIndexed { idx, shipment ->
                                if (idx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Storefront,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = shipment.vendorName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = formatPkr(shipment.subtotalPkr),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = shipment.itemsSummary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Parcel Tracking: ${shipment.trackingNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = extended.coralAccent,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Ship ${formatPkr(shipment.shippingFeePkr)}",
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

            // Official Financial Receipt Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Payment Receipt",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = { copyText("Order Receipt", formatFullReceiptText()) },
                                modifier = Modifier.testTag("receipt_copy_full_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Copy Receipt")
                            }
                        }
                        ReceiptAmountRow("Order Number", receipt.orderNumber)
                        ReceiptAmountRow("Receipt Number", receipt.receiptNumber)
                        ReceiptAmountRow("Items (${receipt.itemCount})", formatPkr(receipt.itemSubtotalPkr))
                        ReceiptAmountRow("Delivery Charges", formatPkr(receipt.shippingTotalPkr))
                        if (receipt.discountTotalPkr > 0.0) {
                            ReceiptAmountRow(
                                label = if (receipt.couponCode.isNotBlank()) "Promo (${receipt.couponCode})" else "Discount",
                                value = "-${formatPkr(receipt.discountTotalPkr)}",
                                valueColor = extended.success
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Total Cash Due (COD)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Payable to courier at doorstep",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatPkr(receipt.grandTotalPkr),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                val safeName = receipt.receiptNumber.replace(Regex("[^A-Za-z0-9_\\-]"), "_")
                                createPdfLauncher.launch("ShopSphere_Receipt_${safeName}.pdf")
                            },
                            enabled = !exportingPdf,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("receipt_download_pdf_button")
                        ) {
                            if (exportingPdf) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Generating PDF...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = "Download PDF Receipt",
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Download Receipt as PDF", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Sticky Bottom Action Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onContinueShopping,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("receipt_continue_shopping_button")
                ) {
                    Text("Back to Shop", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onTrackOrder,
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extended.coralAccent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("receipt_track_order_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Track Order", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ReceiptAmountRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
