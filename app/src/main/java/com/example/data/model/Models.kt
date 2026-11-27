package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UserRole {
    CUSTOMER, VENDOR, ADMIN;
    companion object {
        fun fromRaw(raw: String?): UserRole = entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class VendorApplicationStatus(val label: String) {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    SUSPENDED("Suspended");

    companion object {
        fun fromRaw(raw: String?): VendorApplicationStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class ProductModerationStatus(val label: String) {
    PENDING("Pending Review"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): ProductModerationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    COD("Cash on Delivery", "Pay in cash upon doorstep delivery"),
    JAZZCASH("JazzCash Mobile Wallet", "Server-verified mobile account payment"),
    EASYPAISA("Easypaisa Digital Wallet", "Server-verified Telenor wallet payment");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

enum class OrderStatus(val label: String, val description: String, val stepIndex: Int) {
    PENDING_CONFIRMATION("Order Placed", "We have received your order", 0),
    CONFIRMED("Order Confirmed", "Seller has confirmed your order", 1),
    PROCESSING("Order Processed", "Your items are being prepared", 2),
    PACKED("Ready To Ship", "Packed and awaiting courier pickup", 3),
    SHIPPED("Shipped", "Handed over to courier partner", 4),
    OUT_FOR_DELIVERY("Out For Delivery", "Rider is on the way to your address", 5),
    DELIVERED("Delivered", "Package delivered successfully", 6),
    CANCELLED("Cancelled", "Order was cancelled", -1),
    RETURN_REQUESTED("Return Requested", "Return review in progress", -2),
    REFUNDED("Refunded", "Refund processed to ledger", -3);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_CONFIRMATION

        val trackingSteps: List<OrderStatus> = listOf(
            PENDING_CONFIRMATION,
            CONFIRMED,
            PROCESSING,
            PACKED,
            OUT_FOR_DELIVERY,
            DELIVERED
        )
    }
}

enum class PayoutStatus(val label: String) {
    REQUESTED("Requested"),
    UNDER_REVIEW("Under Review"),
    APPROVED("Approved"),
    COMPLETED("Completed"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): PayoutStatus =
            entries.firstOrNull { it.name == raw } ?: REQUESTED
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val city: String = "",
    val province: String = "",
    val bio: String = "",
    val gender: String = "",
    val dateOfBirth: String = "",
    val acceptedTerms: Boolean = true,
    val role: String = "CUSTOMER",
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

data class PendingSignUpData(
    val displayName: String = "",
    val phone: String = "",
    val city: String = "",
    val province: String = "",
    val acceptedTerms: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val category: String = "General",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val requestType: String = "PRODUCT",
    val missingCategory: String = "",
    val missingProductName: String = "",
    val preferredPriceRange: String = "",
    val details: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShopNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val relatedId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Address(
    @DocumentId val id: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phone: String = "",
    val streetAddress: String = "",
    val city: String = "Lahore",
    val province: String = "Punjab",
    val postalCode: String = "",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val formattedLine: String
        get() = listOf(streetAddress, city, province, postalCode)
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val iconKey: String = "fashion",
    val tintHex: String = "#E3F6F1",
    val productCount: Long = 0L,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val ctaText: String = "Shop Now",
    val promoCode: String = "",
    val imageKey: String = "hero",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Vendor(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val storeName: String = "",
    val slug: String = "",
    val description: String = "",
    val city: String = "Lahore",
    val province: String = "Punjab",
    val businessCategory: String = "Fashion",
    val applicationStatus: String = "SUBMITTED",
    val active: Boolean = false,
    val featured: Boolean = false,
    val commissionRate: Double = 10.0,
    val rating: Double = 4.8,
    val supportPhone: String = "",
    val logoData: String = "",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: VendorApplicationStatus get() = VendorApplicationStatus.fromRaw(applicationStatus)
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val vendorId: String = "",
    val vendorOwnerUid: String = "",
    val vendorName: String = "",
    val name: String = "",
    val brand: String = "",
    val description: String = "",
    val material: String = "Premium Crafted Finish",
    val categoryId: String = "",
    val categoryName: String = "",
    val sku: String = "",
    val imageKey: String = "denim",
    val pricePkr: Double = 0.0,
    val originalPricePkr: Double = 0.0,
    val stock: Long = 0L,
    val incomingStock: Long = 0L,
    val sizes: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val rating: Double = 4.7,
    val reviewCount: Long = 0L,
    val moderationStatus: String = "PENDING",
    val featured: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (originalPricePkr > pricePkr && originalPricePkr > 0) {
            (((originalPricePkr - pricePkr) / originalPricePkr) * 100.0).toInt().coerceIn(1, 90)
        } else 0

    val parsedModeration: ProductModerationStatus get() = ProductModerationStatus.fromRaw(moderationStatus)

    val stockStatusLabel: String
        get() = when {
            stock <= 0L -> "Out of stock"
            stock <= 10L -> "Low stock"
            else -> "In stock"
        }
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val vendorId: String = "",
    val vendorOwnerUid: String = "",
    val vendorName: String = "",
    val productName: String = "",
    val imageKey: String = "denim",
    val unitPricePkr: Double = 0.0,
    val originalPricePkr: Double = 0.0,
    val quantity: Long = 1L,
    val selectedSize: String = "M",
    val selectedColor: String = "Default",
    val selected: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lineTotalPkr: Double get() = unitPricePkr * quantity
}

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val productName: String = "",
    val imageKey: String = "denim",
    val pricePkr: Double = 0.0,
    val originalPricePkr: Double = 0.0,
    val rating: Double = 4.7,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val receiptNumber: String = "",
    val trackingNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val itemSubtotalPkr: Double = 0.0,
    val discountTotalPkr: Double = 0.0,
    val shippingTotalPkr: Double = 0.0,
    val grandTotalPkr: Double = 0.0,
    val currency: String = "PKR",
    val couponCode: String = "",
    val shippingLabel: String = "",
    val shippingAddressLine: String = "",
    val shippingCity: String = "",
    val paymentMethod: String = "COD",
    val paymentStatus: String = "PENDING_COD",
    val orderStatus: String = "PENDING_CONFIRMATION",
    val vendorCount: Long = 1L,
    val itemCount: Long = 1L,
    val primaryItemName: String = "",
    val primaryItemImageKey: String = "denim",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(orderStatus)
    val parsedPayment: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val effectiveReceiptNumber: String get() = receiptNumber.ifBlank { "RCP-${orderNumber.removePrefix("SS-")}" }
    val effectiveTrackingNumber: String get() = trackingNumber.ifBlank { "TRK-PK-${orderNumber.removePrefix("SS-")}" }
    val effectiveRecipientName: String get() = recipientName.ifBlank { customerName }
}

data class VendorShipmentReceipt(
    val vendorOrderId: String,
    val vendorName: String,
    val trackingNumber: String,
    val itemsSummary: String,
    val itemCount: Int,
    val subtotalPkr: Double,
    val shippingFeePkr: Double
)

data class OrderReceiptSnapshot(
    val orderId: String,
    val orderNumber: String,
    val receiptNumber: String,
    val trackingNumber: String,
    val recipientName: String,
    val recipientPhone: String,
    val shippingLabel: String,
    val shippingAddressLine: String,
    val shippingCity: String,
    val paymentMethodLabel: String,
    val itemSubtotalPkr: Double,
    val discountTotalPkr: Double,
    val shippingTotalPkr: Double,
    val grandTotalPkr: Double,
    val couponCode: String,
    val itemCount: Int,
    val placedAtLabel: String,
    val shipments: List<VendorShipmentReceipt>
)

@Keep
@IgnoreExtraProperties
data class VendorOrder(
    @DocumentId val id: String = "",
    val parentOrderId: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val vendorId: String = "",
    val vendorOwnerUid: String = "",
    val vendorName: String = "",
    val itemsSummary: String = "",
    val itemCount: Long = 1L,
    val primaryItemName: String = "",
    val primaryItemImageKey: String = "denim",
    val subtotalPkr: Double = 0.0,
    val discountPkr: Double = 0.0,
    val shippingFeePkr: Double = 0.0,
    val commissionRate: Double = 10.0,
    val commissionPkr: Double = 0.0,
    val vendorNetPkr: Double = 0.0,
    val fulfillmentStatus: String = "PENDING_CONFIRMATION",
    val trackingNumber: String = "",
    val shippingCity: String = "",
    val paymentMethod: String = "COD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(fulfillmentStatus)
}

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val vendorId: String = "",
    val vendorOwnerUid: String = "",
    val parentOrderId: String = "",
    val vendorOrderId: String = "",
    val entryType: String = "SALE_CREDIT",
    val grossAmountPkr: Double = 0.0,
    val commissionPkr: Double = 0.0,
    val netAmountPkr: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PayoutRequest(
    @DocumentId val id: String = "",
    val vendorId: String = "",
    val vendorOwnerUid: String = "",
    val vendorName: String = "",
    val amountPkr: Double = 0.0,
    val bankAccountLabel: String = "",
    val status: String = "REQUESTED",
    val referenceCode: String = "",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: PayoutStatus get() = PayoutStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val description: String = "",
    val discountType: String = "PERCENTAGE",
    val discountValue: Double = 10.0,
    val minPurchasePkr: Double = 0.0,
    val maxDiscountPkr: Double = 2000.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculateDiscount(subtotalPkr: Double): Double {
        if (!active || subtotalPkr < minPurchasePkr) return 0.0
        val raw = if (discountType == "PERCENTAGE") {
            subtotalPkr * (discountValue / 100.0)
        } else {
            discountValue
        }
        val capped = if (maxDiscountPkr > 0.0) minOf(raw, maxDiscountPkr) else raw
        return minOf(capped, subtotalPkr).coerceAtLeast(0.0)
    }
}

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val photoDataUri: String = "",
    val verifiedPurchase: Boolean = false,
    val honestRatingTag: String = "",
    val qualityScore: Long = 5L,
    val deliveryScore: Long = 5L,
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSetting(
    @DocumentId val id: String = "",
    val storeName: String = "ShopSphere",
    val currencyCode: String = "PKR",
    val currencySymbol: String = "Rs",
    val defaultCommissionRate: Double = 10.0,
    val standardShippingPkr: Double = 250.0,
    val expressShippingPkr: Double = 550.0,
    val codEnabled: Boolean = true,
    val jazzCashEnabled: Boolean = true,
    val easypaisaEnabled: Boolean = true,
    val supportEmail: String = "support@shopsphere.pk",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val targetResource: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

fun formatPkr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    return "Rs ${formatter.format(amount.toLong())}"
}

fun formatShortDate(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("dd MMM yyyy", Locale.US).format(date)
}

fun formatDateTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(date)
}
