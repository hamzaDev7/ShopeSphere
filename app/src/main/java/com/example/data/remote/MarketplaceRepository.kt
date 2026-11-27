package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.Address
import com.example.data.model.AuditLog
import com.example.data.model.Banner
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.LedgerEntry
import com.example.data.model.Order
import com.example.data.model.OrderReceiptSnapshot
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PayoutRequest
import com.example.data.model.PendingSignUpData
import com.example.data.model.PlatformSetting
import com.example.data.model.Product
import com.example.data.model.ProductRequest
import com.example.data.model.Review
import com.example.data.model.ShopNotification
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.data.model.Vendor
import com.example.data.model.VendorOrder
import com.example.data.model.VendorShipmentReceipt
import com.example.data.model.WishlistItem
import com.example.data.model.formatDateTime
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.roundToInt

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : CartRepository {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "hamzazahooryts@gmail.com"
        const val SETTINGS_DOC_ID = "global_config"
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun isBootstrapAdmin(user: FirebaseUser?): Boolean =
        user != null &&
            user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) &&
            user.isEmailVerified

    private inline fun <reified T> observeQuery(
        query: Query,
        path: String,
        expectedUid: String
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // =========================================================================
    // USER PROFILE & SESSION BOOTSTRAP
    // =========================================================================

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        signUpData: PendingSignUpData? = null
    ): Result<UserProfile> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(uid = uid, displayName = user.displayName ?: "Shopper", email = user.email ?: "")
                if (signUpData != null) {
                    val mergeUpdates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp(),
                        "acceptedTerms" to signUpData.acceptedTerms
                    )
                    val cleanName = signUpData.displayName.trim().take(100)
                    if (cleanName.isNotEmpty()) mergeUpdates["displayName"] = cleanName
                    val cleanPhone = signUpData.phone.trim().take(30)
                    if (cleanPhone.isNotEmpty()) mergeUpdates["phone"] = cleanPhone
                    val cleanCity = signUpData.city.trim().take(80)
                    if (cleanCity.isNotEmpty()) mergeUpdates["city"] = cleanCity
                    val cleanProvince = signUpData.province.trim().take(80)
                    if (cleanProvince.isNotEmpty()) mergeUpdates["province"] = cleanProvince
                    docRef.update(mergeUpdates).await()
                }
                Result.success(existing)
            } else {
                val initialRole = if (isBootstrapAdmin(user)) "ADMIN" else "CUSTOMER"
                val chosenName = signUpData?.displayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: user.displayName?.takeIf { it.isNotBlank() }
                    ?: "ShopSphere User"
                val displayName = chosenName.take(100)
                val email = (user.email?.takeIf { it.isNotBlank() } ?: "$uid@shopsphere.pk").take(160)
                val payload = mapOf<String, Any?>(
                    "uid" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "phone" to signUpData?.phone?.trim()?.takeIf { it.isNotBlank() }?.take(30),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "city" to signUpData?.city?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "province" to signUpData?.province?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    "acceptedTerms" to (signUpData?.acceptedTerms ?: true),
                    "role" to initialRole,
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                val created = docRef.get().await().toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(uid = uid, displayName = displayName, email = email, role = initialRole)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        city: String = "",
        province: String = "",
        bio: String = "",
        gender: String = "",
        dateOfBirth: String = "",
        photoUrl: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Full name cannot be empty" }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "phone" to phone.trim().take(30),
                "city" to city.trim().take(80),
                "province" to province.trim().take(80),
                "bio" to bio.trim().take(240),
                "gender" to gender.trim().take(30),
                "dateOfBirth" to dateOfBirth.trim().take(24),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl != null) {
                require(photoUrl.length <= 120000) { "Profile photo is too large" }
                updates["photoUrl"] = photoUrl
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserPhoto(photoDataUri: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(photoDataUri.length <= 120000) { "Selected photo is too large" }
            db.collection("users").document(uid).update(
                mapOf(
                    "photoUrl" to photoDataUri,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeSupportTickets(uid: String): Flow<List<SupportTicket>> =
        observeQuery<SupportTicket>(
            query = db.collection("users").document(uid).collection("supportTickets"),
            path = "users/$uid/supportTickets",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    suspend fun submitSupportTicket(
        category: String,
        subject: String,
        message: String
    ): Result<Unit> {
        val uid = requireUserId()
        val email = (auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: "$uid@shopsphere.pk").take(160)
        val ticketId = "tkt_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/supportTickets/$ticketId"
        return try {
            val cleanCat = category.trim().take(60)
            val cleanSubject = subject.trim().take(140)
            val cleanMsg = message.trim().take(1500)
            require(cleanSubject.length >= 3) { "Subject must be at least 3 characters" }
            require(cleanMsg.length >= 5) { "Please describe your issue (at least 5 characters)" }
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to email,
                "category" to cleanCat,
                "subject" to cleanSubject,
                "message" to cleanMsg,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("supportTickets").document(ticketId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeProductRequests(uid: String): Flow<List<ProductRequest>> =
        observeQuery<ProductRequest>(
            query = db.collection("users").document(uid).collection("productRequests"),
            path = "users/$uid/productRequests",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    suspend fun submitProductRequest(
        requestType: String,
        missingCategory: String,
        missingProductName: String,
        preferredPriceRange: String,
        details: String
    ): Result<Unit> {
        val uid = requireUserId()
        val userName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "ShopSphere Shopper").take(100)
        val requestId = "preq_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/productRequests/$requestId"
        return try {
            val cleanType = requestType.takeIf { it in listOf("CATEGORY", "PRODUCT", "BOTH") } ?: "PRODUCT"
            val cleanCat = missingCategory.trim().take(80)
            val cleanProd = missingProductName.trim().take(140)
            val cleanBudget = preferredPriceRange.trim().take(60)
            val cleanDetails = details.trim().take(600)
            require(cleanCat.isNotEmpty() || cleanProd.isNotEmpty()) {
                "Please enter a missing category or product name"
            }
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "userName" to userName,
                "requestType" to cleanType,
                "missingCategory" to cleanCat.takeIf { it.isNotEmpty() },
                "missingProductName" to cleanProd.takeIf { it.isNotEmpty() },
                "preferredPriceRange" to cleanBudget.takeIf { it.isNotEmpty() },
                "details" to cleanDetails.takeIf { it.isNotEmpty() },
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("productRequests").document(requestId)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProductRequest(requestId: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/productRequests/$requestId"
        return try {
            db.collection("users").document(uid).collection("productRequests").document(requestId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // MARKETPLACE PUBLIC CATALOG STREAMS (AUTHENTICATED)
    // =========================================================================

    fun observeCategories(uid: String): Flow<List<Category>> =
        observeQuery<Category>(
            query = db.collection("categories").whereEqualTo("active", true),
            path = "categories",
            expectedUid = uid
        ).map { list -> list.sortedBy { it.sortOrder } }

    fun observeBanners(uid: String): Flow<List<Banner>> =
        observeQuery<Banner>(
            query = db.collection("banners").whereEqualTo("active", true),
            path = "banners",
            expectedUid = uid
        ).map { list -> list.sortedBy { it.sortOrder } }

    fun observeApprovedVendors(uid: String): Flow<List<Vendor>> =
        observeQuery<Vendor>(
            query = db.collection("vendors").whereEqualTo("active", true),
            path = "vendors",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.rating } }

    fun observeApprovedProducts(uid: String): Flow<List<Product>> =
        observeQuery<Product>(
            query = db.collection("products")
                .whereEqualTo("active", true)
                .whereEqualTo("moderationStatus", "APPROVED"),
            path = "products",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeActiveCoupons(uid: String): Flow<List<Coupon>> =
        observeQuery<Coupon>(
            query = db.collection("coupons").whereEqualTo("active", true),
            path = "coupons",
            expectedUid = uid
        )

    fun observePlatformSettings(uid: String): Flow<PlatformSetting> = flow {
        val path = "platformSettings/$SETTINGS_DOC_ID"
        emitAll(
            db.collection("platformSettings").document(SETTINGS_DOC_ID).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlatformSetting::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: PlatformSetting()
                    } else PlatformSetting()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProductReviews(productId: String, uid: String): Flow<List<Review>> =
        observeQuery<Review>(
            query = db.collection("reviews")
                .whereEqualTo("productId", productId)
                .whereEqualTo("visible", true),
            path = "reviews",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    // =========================================================================
    // CUSTOMER SCOPED STREAMS & ACTIONS
    // =========================================================================

    fun observeAddresses(uid: String): Flow<List<Address>> =
        observeQuery<Address>(
            query = db.collection("users").document(uid).collection("addresses"),
            path = "users/$uid/addresses",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.defaultAddress } }

    override fun observeCart(uid: String): Flow<List<CartItem>> =
        observeQuery<CartItem>(
            query = db.collection("users").document(uid).collection("cartItems"),
            path = "users/$uid/cartItems",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeWishlist(uid: String): Flow<List<WishlistItem>> =
        observeQuery<WishlistItem>(
            query = db.collection("users").document(uid).collection("wishlistItems"),
            path = "users/$uid/wishlistItems",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeCustomerOrders(uid: String): Flow<List<Order>> =
        observeQuery<Order>(
            query = db.collection("orders").whereEqualTo("customerId", uid),
            path = "orders",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeCustomerVendorOrders(uid: String): Flow<List<VendorOrder>> =
        observeQuery<VendorOrder>(
            query = db.collection("vendorOrders").whereEqualTo("customerId", uid),
            path = "vendorOrders",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeNotifications(uid: String): Flow<List<ShopNotification>> =
        observeQuery<ShopNotification>(
            query = db.collection("users").document(uid).collection("notifications"),
            path = "users/$uid/notifications",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    suspend fun createNotification(
        type: String,
        title: String,
        message: String,
        relatedId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val notifId = "ntf_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/notifications/$notifId"
        return try {
            val safeType = if (type in listOf("ORDER", "PROMO", "REVIEW", "STORE", "SYSTEM")) type else "SYSTEM"
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "type" to safeType,
                "title" to title.trim().take(120).ifBlank { "ShopSphere Update" },
                "message" to message.trim().take(500).ifBlank { "You have a new ShopSphere alert." },
                "read" to false,
                "relatedId" to relatedId.trim().takeIf { it.isNotEmpty() }?.take(128),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("notifications").document(notifId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/notifications"
        return try {
            if (notificationIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            notificationIds.forEach { id ->
                batch.update(
                    db.collection("users").document(uid).collection("notifications").document(id),
                    "read",
                    true
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAddress(
        label: String,
        recipientName: String,
        phone: String,
        streetAddress: String,
        city: String,
        province: String,
        postalCode: String,
        makeDefault: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val docId = "addr_${UUID.randomUUID().toString().take(8)}"
        val path = "users/$uid/addresses/$docId"
        return try {
            require(label.trim().length in 1..40) { "Label is required" }
            require(recipientName.trim().length in 1..100) { "Recipient name is required" }
            require(phone.trim().length in 5..30) { "Valid phone number is required" }
            require(streetAddress.trim().length in 3..240) { "Street address is required" }
            val payload = mapOf<String, Any?>(
                "label" to label.trim().take(40),
                "recipientName" to recipientName.trim().take(100),
                "phone" to phone.trim().take(30),
                "streetAddress" to streetAddress.trim().take(240),
                "city" to city.trim().take(80),
                "province" to province.trim().take(80),
                "postalCode" to postalCode.trim().takeIf { it.isNotEmpty() }?.take(20),
                "defaultAddress" to makeDefault,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("addresses").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/addresses/$addressId"
        return try {
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun addToCart(
        product: Product,
        selectedSize: String,
        selectedColor: String,
        quantity: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val safeKey = "${product.id}_${selectedSize}_${selectedColor}"
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(100)
        val path = "users/$uid/cartItems/$safeKey"
        return try {
            require(product.stock >= quantity && quantity >= 1) { "Requested quantity exceeds available stock" }
            val docRef = db.collection("users").document(uid).collection("cartItems").document(safeKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val currentQty = (snap.getLong("quantity") ?: 1L).toInt()
                val nextQty = (currentQty + quantity).coerceAtMost(product.stock.toInt().coerceAtMost(99))
                docRef.update(
                    mapOf(
                        "quantity" to nextQty,
                        "selected" to true,
                        "unitPricePkr" to product.pricePkr,
                        "originalPricePkr" to maxOf(product.originalPricePkr, product.pricePkr),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "productId" to product.id,
                    "vendorId" to product.vendorId,
                    "vendorOwnerUid" to product.vendorOwnerUid,
                    "vendorName" to product.vendorName.take(100),
                    "productName" to product.name.take(160),
                    "imageKey" to product.imageKey.take(500),
                    "unitPricePkr" to product.pricePkr,
                    "originalPricePkr" to maxOf(product.originalPricePkr, product.pricePkr),
                    "quantity" to quantity.coerceIn(1, 99),
                    "selectedSize" to selectedSize.take(30),
                    "selectedColor" to selectedColor.take(40),
                    "selected" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateCartItemQuantity(itemId: String, newQuantity: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/cartItems/$itemId"
        return try {
            val docRef = db.collection("users").document(uid).collection("cartItems").document(itemId)
            if (newQuantity <= 0) {
                docRef.delete().await()
            } else {
                docRef.update(
                    mapOf(
                        "quantity" to newQuantity.coerceIn(1, 99),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleCartItemSelected(itemId: String, selected: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/cartItems/$itemId"
        return try {
            db.collection("users").document(uid).collection("cartItems").document(itemId)
                .update(
                    mapOf(
                        "selected" to selected,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun setAllCartItemsSelected(itemIds: List<String>, selected: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/cartItems"
        if (itemIds.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("cartItems")
            itemIds.forEach { id ->
                batch.update(
                    col.document(id),
                    mapOf("selected" to selected, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeCartItem(itemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/cartItems/$itemId"
        return try {
            db.collection("users").document(uid).collection("cartItems").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeCartItems(itemIds: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/cartItems"
        if (itemIds.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            val col = db.collection("users").document(uid).collection("cartItems")
            itemIds.forEach { id -> batch.delete(col.document(id)) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun restoreCartItem(item: CartItem): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val safeKey = item.id.ifBlank {
            "${item.productId}_${item.selectedSize}_${item.selectedColor}"
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .take(100)
        }
        val path = "users/$uid/cartItems/$safeKey"
        return try {
            val payload = mapOf(
                "productId" to item.productId,
                "vendorId" to item.vendorId,
                "vendorOwnerUid" to item.vendorOwnerUid,
                "vendorName" to item.vendorName.take(100),
                "productName" to item.productName.take(160),
                "imageKey" to item.imageKey.take(500),
                "unitPricePkr" to item.unitPricePkr,
                "originalPricePkr" to maxOf(item.originalPricePkr, item.unitPricePkr),
                "quantity" to item.quantity.toInt().coerceIn(1, 99),
                "selectedSize" to item.selectedSize.take(30),
                "selectedColor" to item.selectedColor.take(40),
                "selected" to item.selected,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("cartItems").document(safeKey)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWishlist(product: Product, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val path = "users/$uid/wishlistItems/${product.id}"
        return try {
            val docRef = db.collection("users").document(uid).collection("wishlistItems").document(product.id)
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "productId" to product.id,
                    "vendorId" to product.vendorId,
                    "vendorName" to product.vendorName.take(100),
                    "productName" to product.name.take(160),
                    "imageKey" to product.imageKey.take(500),
                    "pricePkr" to product.pricePkr,
                    "originalPricePkr" to maxOf(product.originalPricePkr, product.pricePkr),
                    "rating" to product.rating.coerceIn(0.0, 5.0),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        productId: String,
        productName: String,
        rating: Int,
        comment: String,
        photoDataUri: String = "",
        verifiedPurchase: Boolean = false,
        honestRatingTag: String = "",
        qualityScore: Int = rating,
        deliveryScore: Int = rating
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val customerName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Verified Buyer").take(100)
        val reviewId = "rev_${UUID.randomUUID().toString().take(8)}"
        val path = "reviews/$reviewId"
        return try {
            val cleanComment = comment.trim().take(600)
            require(cleanComment.length >= 2) { "Please write a brief honest review comment" }
            val safePhoto = photoDataUri.trim().takeIf { it.isNotEmpty() && it.length <= 120000 }
            val payload = mapOf<String, Any?>(
                "productId" to productId,
                "productName" to productName.trim().takeIf { it.isNotEmpty() }?.take(160),
                "customerId" to uid,
                "customerName" to customerName,
                "rating" to rating.coerceIn(1, 5),
                "comment" to cleanComment,
                "photoDataUri" to safePhoto,
                "verifiedPurchase" to verifiedPurchase,
                "honestRatingTag" to honestRatingTag.trim().takeIf { it.isNotEmpty() }?.take(60),
                "qualityScore" to qualityScore.coerceIn(1, 5),
                "deliveryScore" to deliveryScore.coerceIn(1, 5),
                "visible" to true,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("reviews").document(reviewId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // ATOMIC MULTI-VENDOR CHECKOUT ENGINE (PARENT + VENDOR SUB-ORDERS + LEDGER)
    // =========================================================================

    suspend fun placeMultiVendorOrder(
        selectedItems: List<CartItem>,
        address: Address,
        expressDelivery: Boolean,
        appliedCoupon: Coupon?,
        settings: PlatformSetting
    ): Result<OrderReceiptSnapshot> {
        val uid = requireUserId()
        val customerName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: address.recipientName).take(100)
        val recipientName = address.recipientName.trim().ifBlank { customerName }.take(100)
        val recipientPhone = address.phone.trim().take(30)
        val orderId = "ord_${UUID.randomUUID().toString().take(10)}"
        val numericCode = (100000..999999).random()
        val orderNumber = "SS-$numericCode"
        val receiptNumber = "RCP-$numericCode"
        val masterTrackingNumber = "TRK-PK-$numericCode"
        val path = "orders/$orderId"

        return try {
            require(selectedItems.isNotEmpty()) { "Select at least one cart item to checkout" }
            val groupedByVendor = selectedItems.groupBy { it.vendorId }
            val perVendorShipping = if (expressDelivery) settings.expressShippingPkr else settings.standardShippingPkr
            var generatedReceipt: OrderReceiptSnapshot? = null

            db.runTransaction { tx ->
                // 1. Read & verify live product stock + prices
                val liveProducts = mutableMapOf<String, DocumentSnapshot>()
                for (item in selectedItems) {
                    val prodRef = db.collection("products").document(item.productId)
                    val prodSnap = tx.get(prodRef)
                    if (!prodSnap.exists()) {
                        throw IllegalStateException("Product '${item.productName}' is no longer available.")
                    }
                    val active = prodSnap.getBoolean("active") ?: false
                    val modStatus = prodSnap.getString("moderationStatus") ?: ""
                    val liveStock = prodSnap.getLong("stock") ?: 0L
                    if (!active || modStatus != "APPROVED") {
                        throw IllegalStateException("'${item.productName}' is currently unavailable.")
                    }
                    if (liveStock < item.quantity) {
                        throw IllegalStateException("Only $liveStock units left for '${item.productName}'.")
                    }
                    liveProducts[item.productId] = prodSnap
                }

                // 2. Read live vendor commission rates
                val vendorRates = mutableMapOf<String, Double>()
                for (vendorId in groupedByVendor.keys) {
                    val vSnap = tx.get(db.collection("vendors").document(vendorId))
                    val rate = vSnap.getDouble("commissionRate") ?: settings.defaultCommissionRate
                    vendorRates[vendorId] = rate.coerceIn(0.0, 50.0)
                }

                // 3. Authoritative totals calculation (COD only)
                val subtotalByItem = selectedItems.associate { item ->
                    val livePrice = liveProducts[item.productId]?.getDouble("pricePkr") ?: item.unitPricePkr
                    item.id to (livePrice * item.quantity)
                }
                val itemSubtotal = subtotalByItem.values.sum()
                val totalDiscount = appliedCoupon?.calculateDiscount(itemSubtotal) ?: 0.0
                val totalShipping = perVendorShipping * groupedByVendor.size
                val grandTotal = (itemSubtotal - totalDiscount + totalShipping).coerceAtLeast(0.0)
                val paymentMethod = PaymentMethod.COD
                val paymentStatus = "PENDING_COD"

                // 4. Decrement live product stock atomically
                val qtyByProduct = selectedItems.groupBy { it.productId }
                    .mapValues { entry -> entry.value.sumOf { it.quantity } }
                for ((productId, totalQty) in qtyByProduct) {
                    val prodSnap = liveProducts.getValue(productId)
                    val currentStock = prodSnap.getLong("stock") ?: 0L
                    val updatedStock = (currentStock - totalQty).coerceAtLeast(0L)
                    tx.update(
                        db.collection("products").document(productId),
                        mapOf(
                            "stock" to updatedStock,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // 5. Create Parent Order with Receipt & Tracking ID
                val firstItem = selectedItems.first()
                val totalItemCount = selectedItems.sumOf { it.quantity }.toInt()
                val parentPayload = mapOf<String, Any?>(
                    "orderNumber" to orderNumber,
                    "receiptNumber" to receiptNumber,
                    "trackingNumber" to masterTrackingNumber,
                    "customerId" to uid,
                    "customerName" to customerName,
                    "recipientName" to recipientName,
                    "recipientPhone" to recipientPhone.takeIf { it.length >= 5 },
                    "itemSubtotalPkr" to itemSubtotal,
                    "discountTotalPkr" to totalDiscount,
                    "shippingTotalPkr" to totalShipping,
                    "grandTotalPkr" to grandTotal,
                    "currency" to "PKR",
                    "couponCode" to appliedCoupon?.code?.takeIf { it.isNotBlank() },
                    "shippingLabel" to address.label.take(40),
                    "shippingAddressLine" to address.formattedLine.take(260),
                    "shippingCity" to address.city.take(80),
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to paymentStatus,
                    "orderStatus" to OrderStatus.PENDING_CONFIRMATION.name,
                    "vendorCount" to groupedByVendor.size,
                    "itemCount" to totalItemCount,
                    "primaryItemName" to firstItem.productName.take(160),
                    "primaryItemImageKey" to firstItem.imageKey.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                tx.set(db.collection("orders").document(orderId), parentPayload)

                // 6. Split into independent Child Vendor Orders + Immutable Ledger Entries
                var vendorIdx = 0
                val shipmentReceipts = mutableListOf<VendorShipmentReceipt>()
                for ((vendorId, vendorItems) in groupedByVendor) {
                    vendorIdx += 1
                    val vendorOrderId = "${orderId}_v$vendorIdx"
                    val ledgerId = "led_${vendorOrderId}"
                    val subTrackingNumber = "$masterTrackingNumber-V$vendorIdx"
                    val vSubtotal = vendorItems.sumOf { subtotalByItem[it.id] ?: it.lineTotalPkr }
                    val vDiscount = if (itemSubtotal > 0.0) {
                        ((vSubtotal / itemSubtotal) * totalDiscount).roundToInt().toDouble()
                    } else 0.0
                    val commissionable = (vSubtotal - vDiscount).coerceAtLeast(0.0)
                    val rate = vendorRates[vendorId] ?: settings.defaultCommissionRate
                    val commission = ((commissionable * rate) / 100.0).roundToInt().toDouble()
                    val vendorNet = (commissionable - commission).coerceAtLeast(0.0)
                    val lead = vendorItems.first()
                    val vItemCount = vendorItems.sumOf { it.quantity }.toInt()
                    val summary = vendorItems.joinToString(", ") {
                        "${it.quantity}x ${it.productName} (${it.selectedSize})"
                    }.take(400)

                    val childPayload = mapOf(
                        "parentOrderId" to orderId,
                        "orderNumber" to orderNumber,
                        "customerId" to uid,
                        "customerName" to customerName,
                        "vendorId" to vendorId,
                        "vendorOwnerUid" to lead.vendorOwnerUid,
                        "vendorName" to lead.vendorName.take(80),
                        "itemsSummary" to summary,
                        "itemCount" to vItemCount,
                        "primaryItemName" to lead.productName.take(160),
                        "primaryItemImageKey" to lead.imageKey.take(500),
                        "subtotalPkr" to vSubtotal,
                        "discountPkr" to vDiscount,
                        "shippingFeePkr" to perVendorShipping,
                        "commissionRate" to rate,
                        "commissionPkr" to commission,
                        "vendorNetPkr" to vendorNet,
                        "fulfillmentStatus" to OrderStatus.PENDING_CONFIRMATION.name,
                        "trackingNumber" to subTrackingNumber,
                        "shippingCity" to address.city.take(80),
                        "paymentMethod" to paymentMethod.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(db.collection("vendorOrders").document(vendorOrderId), childPayload)

                    val ledgerPayload = mapOf(
                        "vendorId" to vendorId,
                        "vendorOwnerUid" to lead.vendorOwnerUid,
                        "parentOrderId" to orderId,
                        "vendorOrderId" to vendorOrderId,
                        "entryType" to "SALE_CREDIT",
                        "grossAmountPkr" to commissionable,
                        "commissionPkr" to commission,
                        "netAmountPkr" to vendorNet,
                        "note" to "Order $orderNumber (${lead.vendorName}) - ${rate.toInt()}% commission".take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    tx.set(db.collection("ledgerEntries").document(ledgerId), ledgerPayload)

                    shipmentReceipts += VendorShipmentReceipt(
                        vendorOrderId = vendorOrderId,
                        vendorName = lead.vendorName,
                        trackingNumber = subTrackingNumber,
                        itemsSummary = summary,
                        itemCount = vItemCount,
                        subtotalPkr = vSubtotal,
                        shippingFeePkr = perVendorShipping
                    )
                }

                // 7. Remove purchased items from user cart
                for (item in selectedItems) {
                    tx.delete(db.collection("users").document(uid).collection("cartItems").document(item.id))
                }

                generatedReceipt = OrderReceiptSnapshot(
                    orderId = orderId,
                    orderNumber = orderNumber,
                    receiptNumber = receiptNumber,
                    trackingNumber = masterTrackingNumber,
                    recipientName = recipientName,
                    recipientPhone = recipientPhone,
                    shippingLabel = address.label,
                    shippingAddressLine = address.formattedLine,
                    shippingCity = address.city,
                    paymentMethodLabel = PaymentMethod.COD.label,
                    itemSubtotalPkr = itemSubtotal,
                    discountTotalPkr = totalDiscount,
                    shippingTotalPkr = totalShipping,
                    grandTotalPkr = grandTotal,
                    couponCode = appliedCoupon?.code.orEmpty(),
                    itemCount = totalItemCount,
                    placedAtLabel = formatDateTime(null),
                    shipments = shipmentReceipts
                )
            }.await()

            val receipt = generatedReceipt
                ?: return Result.failure(IllegalStateException("Order receipt could not be generated"))
            Result.success(receipt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelCustomerOrder(orderId: String, vendorOrderIds: List<String>): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(orderId),
                mapOf(
                    "orderStatus" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            vendorOrderIds.forEach { voId ->
                batch.update(
                    db.collection("vendorOrders").document(voId),
                    mapOf(
                        "fulfillmentStatus" to OrderStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestOrderReturn(orderId: String, vendorOrderIds: List<String>): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("orders").document(orderId),
                mapOf(
                    "orderStatus" to OrderStatus.RETURN_REQUESTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            vendorOrderIds.forEach { voId ->
                batch.update(
                    db.collection("vendorOrders").document(voId),
                    mapOf(
                        "fulfillmentStatus" to OrderStatus.RETURN_REQUESTED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // VENDOR MODULE STREAMS & ACTIONS
    // =========================================================================

    fun observeMyVendors(uid: String): Flow<List<Vendor>> =
        observeQuery<Vendor>(
            query = db.collection("vendors").whereEqualTo("ownerUid", uid),
            path = "vendors",
            expectedUid = uid
        )

    fun observeVendorProducts(uid: String): Flow<List<Product>> =
        observeQuery<Product>(
            query = db.collection("products").whereEqualTo("vendorOwnerUid", uid),
            path = "products",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeVendorOrdersForSeller(uid: String): Flow<List<VendorOrder>> =
        observeQuery<VendorOrder>(
            query = db.collection("vendorOrders").whereEqualTo("vendorOwnerUid", uid),
            path = "vendorOrders",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeVendorLedger(uid: String): Flow<List<LedgerEntry>> =
        observeQuery<LedgerEntry>(
            query = db.collection("ledgerEntries").whereEqualTo("vendorOwnerUid", uid),
            path = "ledgerEntries",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeVendorPayouts(uid: String): Flow<List<PayoutRequest>> =
        observeQuery<PayoutRequest>(
            query = db.collection("payoutRequests").whereEqualTo("vendorOwnerUid", uid),
            path = "payoutRequests",
            expectedUid = uid
        ).map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    suspend fun submitVendorApplication(
        storeName: String,
        description: String,
        city: String,
        province: String,
        businessCategory: String,
        supportPhone: String = "",
        logoData: String = ""
    ): Result<Unit> {
        val uid = requireUserId()
        val ownerName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Seller").take(100)
        val vendorId = "vend_${UUID.randomUUID().toString().take(8)}"
        val path = "vendors/$vendorId"
        return try {
            val cleanStore = storeName.trim().take(80)
            val cleanDesc = description.trim().take(600)
            require(cleanStore.length >= 2) { "Store name must be at least 2 characters" }
            require(cleanDesc.length >= 5) { "Store description must be at least 5 characters" }
            val slug = cleanStore.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifEmpty { vendorId }
            val payload = mapOf<String, Any?>(
                "ownerUid" to uid,
                "ownerName" to ownerName,
                "storeName" to cleanStore,
                "slug" to slug.take(100),
                "description" to cleanDesc,
                "city" to city.trim().take(80),
                "province" to province.trim().take(80),
                "businessCategory" to businessCategory.trim().take(80),
                "supportPhone" to supportPhone.trim().takeIf { it.isNotBlank() }?.take(30),
                "logoData" to logoData.takeIf { it.isNotBlank() && it.length <= 120000 },
                "applicationStatus" to "SUBMITTED",
                "active" to false,
                "featured" to false,
                "commissionRate" to 10.0,
                "rating" to 5.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("vendors").document(vendorId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createVendorProduct(
        vendor: Vendor,
        name: String,
        brand: String,
        description: String,
        material: String,
        categoryId: String,
        categoryName: String,
        sku: String,
        imageKey: String,
        pricePkr: Double,
        originalPricePkr: Double,
        stock: Int,
        sizes: List<String>,
        colors: List<String>,
        asAdmin: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val productId = "prod_${UUID.randomUUID().toString().take(8)}"
        val path = "products/$productId"
        return try {
            require(name.trim().length >= 2) { "Product title is too short" }
            require(description.trim().length >= 5) { "Description must be at least 5 characters" }
            require(pricePkr > 0.0) { "Price must be greater than Rs 0" }
            val safeOriginal = maxOf(originalPricePkr, pricePkr)
            val payload = mapOf(
                "vendorId" to vendor.id,
                "vendorOwnerUid" to if (asAdmin) vendor.ownerUid else uid,
                "vendorName" to vendor.storeName.take(80),
                "name" to name.trim().take(140),
                "brand" to brand.trim().ifEmpty { vendor.storeName }.take(60),
                "description" to description.trim().take(1200),
                "material" to material.trim().ifEmpty { "Quality Crafted" }.take(120),
                "categoryId" to categoryId,
                "categoryName" to categoryName.take(60),
                "sku" to sku.trim().ifEmpty { "SS-${(1000..9999).random()}" }.take(40),
                "imageKey" to imageKey.ifBlank { "denim" }.take(500),
                "pricePkr" to pricePkr,
                "originalPricePkr" to safeOriginal,
                "stock" to stock.coerceIn(0, 100000),
                "incomingStock" to 0,
                "sizes" to sizes.take(10),
                "colors" to colors.take(10),
                "rating" to 4.8,
                "reviewCount" to 0,
                "moderationStatus" to if (asAdmin) "APPROVED" else "PENDING",
                "featured" to false,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("products").document(productId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProductInventoryAndPrice(
        productId: String,
        newPricePkr: Double,
        newOriginalPricePkr: Double,
        newStock: Int
    ): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            require(newPricePkr > 0.0) { "Price must be positive" }
            db.collection("products").document(productId).update(
                mapOf(
                    "pricePkr" to newPricePkr,
                    "originalPricePkr" to maxOf(newOriginalPricePkr, newPricePkr),
                    "stock" to newStock.coerceIn(0, 100000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVendorOrderFulfillment(
        vendorOrder: VendorOrder,
        nextStatus: OrderStatus,
        trackingNumber: String?
    ): Result<Unit> {
        val path = "vendorOrders/${vendorOrder.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "fulfillmentStatus" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!trackingNumber.isNullOrBlank()) {
                updates["trackingNumber"] = trackingNumber.trim().take(60)
            }
            db.collection("vendorOrders").document(vendorOrder.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestVendorPayout(
        vendor: Vendor,
        amountPkr: Double,
        bankAccountLabel: String
    ): Result<Unit> {
        val uid = requireUserId()
        val payoutId = "pay_${UUID.randomUUID().toString().take(8)}"
        val path = "payoutRequests/$payoutId"
        return try {
            require(amountPkr >= 500.0) { "Minimum payout withdrawal is Rs 500" }
            require(bankAccountLabel.trim().length >= 4) { "Enter a valid bank or wallet label" }
            val payload = mapOf(
                "vendorId" to vendor.id,
                "vendorOwnerUid" to uid,
                "vendorName" to vendor.storeName.take(80),
                "amountPkr" to amountPkr,
                "bankAccountLabel" to bankAccountLabel.trim().take(120),
                "status" to "REQUESTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("payoutRequests").document(payoutId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // =========================================================================
    // ADMIN MODULE STREAMS, MODERATION & SEEDING
    // =========================================================================

    fun observeAllVendorsAdmin(uid: String): Flow<List<Vendor>> =
        observeQuery<Vendor>(db.collection("vendors"), "vendors", uid)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeAllProductsAdmin(uid: String): Flow<List<Product>> =
        observeQuery<Product>(db.collection("products"), "products", uid)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeAllOrdersAdmin(uid: String): Flow<List<Order>> =
        observeQuery<Order>(db.collection("orders"), "orders", uid)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeAllVendorOrdersAdmin(uid: String): Flow<List<VendorOrder>> =
        observeQuery<VendorOrder>(db.collection("vendorOrders"), "vendorOrders", uid)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeAllPayoutsAdmin(uid: String): Flow<List<PayoutRequest>> =
        observeQuery<PayoutRequest>(db.collection("payoutRequests"), "payoutRequests", uid)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    fun observeAuditLogsAdmin(uid: String): Flow<List<AuditLog>> =
        observeQuery<AuditLog>(db.collection("auditLogs"), "auditLogs", uid)
            .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }

    private suspend fun writeAuditLog(action: String, target: String, summary: String) {
        val user = auth.currentUser ?: return
        val logId = "log_${UUID.randomUUID().toString().take(8)}"
        val payload = mapOf(
            "adminUid" to user.uid,
            "adminEmail" to (user.email ?: "admin@shopsphere.pk").take(160),
            "action" to action.take(80),
            "targetResource" to target.take(160),
            "summary" to summary.take(300),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("auditLogs").document(logId).set(payload).await()
    }

    suspend fun adminUpdateVendorStatus(
        vendor: Vendor,
        status: String,
        active: Boolean,
        commissionRate: Double,
        rejectionReason: String? = null
    ): Result<Unit> {
        val path = "vendors/${vendor.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "applicationStatus" to status,
                "active" to active,
                "commissionRate" to commissionRate.coerceIn(0.0, 50.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!rejectionReason.isNullOrBlank()) {
                updates["rejectionReason"] = rejectionReason.trim().take(300)
            }
            db.collection("vendors").document(vendor.id).update(updates).await()
            writeAuditLog("VENDOR_$status", path, "${vendor.storeName} -> $status (${commissionRate.toInt()}% commission)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminModerateProduct(
        product: Product,
        moderationStatus: String,
        featured: Boolean
    ): Result<Unit> {
        val path = "products/${product.id}"
        return try {
            requireUserId()
            db.collection("products").document(product.id).update(
                mapOf(
                    "moderationStatus" to moderationStatus,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("PRODUCT_$moderationStatus", path, "${product.name} moderated as $moderationStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSyncOrderStatus(order: Order, nextStatus: OrderStatus, paymentStatus: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireUserId()
            db.collection("orders").document(order.id).update(
                mapOf(
                    "orderStatus" to nextStatus.name,
                    "paymentStatus" to paymentStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog("ORDER_UPDATE", path, "${order.orderNumber} -> ${nextStatus.label} ($paymentStatus)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessPayout(
        payout: PayoutRequest,
        nextStatus: String,
        referenceCode: String?,
        rejectionReason: String?
    ): Result<Unit> {
        val path = "payoutRequests/${payout.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!referenceCode.isNullOrBlank()) updates["referenceCode"] = referenceCode.trim().take(60)
            if (!rejectionReason.isNullOrBlank()) updates["rejectionReason"] = rejectionReason.trim().take(240)
            batch.update(db.collection("payoutRequests").document(payout.id), updates)

            if (nextStatus == "COMPLETED") {
                val ledId = "led_pay_${payout.id}"
                batch.set(
                    db.collection("ledgerEntries").document(ledId),
                    mapOf(
                        "vendorId" to payout.vendorId,
                        "vendorOwnerUid" to payout.vendorOwnerUid,
                        "parentOrderId" to "",
                        "vendorOrderId" to payout.id,
                        "entryType" to "PAYOUT_DEBIT",
                        "grossAmountPkr" to -payout.amountPkr,
                        "commissionPkr" to 0.0,
                        "netAmountPkr" to -payout.amountPkr,
                        "note" to "Payout completed Ref: ${referenceCode ?: payout.id}".take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            writeAuditLog("PAYOUT_$nextStatus", path, "${payout.vendorName} Rs ${payout.amountPkr.toInt()} -> $nextStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSavePlatformSettings(
        defaultCommissionRate: Double,
        standardShippingPkr: Double,
        expressShippingPkr: Double,
        codEnabled: Boolean,
        jazzCashEnabled: Boolean,
        easypaisaEnabled: Boolean
    ): Result<Unit> {
        val path = "platformSettings/$SETTINGS_DOC_ID"
        return try {
            requireUserId()
            db.collection("platformSettings").document(SETTINGS_DOC_ID).set(
                mapOf(
                    "storeName" to "ShopSphere",
                    "currencyCode" to "PKR",
                    "currencySymbol" to "Rs",
                    "defaultCommissionRate" to defaultCommissionRate.coerceIn(0.0, 50.0),
                    "standardShippingPkr" to standardShippingPkr.coerceIn(0.0, 10000.0),
                    "expressShippingPkr" to expressShippingPkr.coerceIn(0.0, 25000.0),
                    "codEnabled" to codEnabled,
                    "jazzCashEnabled" to jazzCashEnabled,
                    "easypaisaEnabled" to easypaisaEnabled,
                    "supportEmail" to "support@shopsphere.pk",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            writeAuditLog(
                "SETTINGS_UPDATED",
                path,
                "Commission ${defaultCommissionRate.toInt()}%, Std Rs ${standardShippingPkr.toInt()}, Exp Rs ${expressShippingPkr.toInt()}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedMarketplaceCatalog(): Result<Unit> {
        val uid = requireUserId()
        val ownerName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "ShopSphere Partner").take(100)
        return try {
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            // Platform Settings
            batch.set(
                db.collection("platformSettings").document(SETTINGS_DOC_ID),
                mapOf(
                    "storeName" to "ShopSphere",
                    "currencyCode" to "PKR",
                    "currencySymbol" to "Rs",
                    "defaultCommissionRate" to 10.0,
                    "standardShippingPkr" to 250.0,
                    "expressShippingPkr" to 550.0,
                    "codEnabled" to true,
                    "jazzCashEnabled" to true,
                    "easypaisaEnabled" to true,
                    "supportEmail" to "support@shopsphere.pk",
                    "updatedAt" to now
                )
            )

            // Categories (10 diverse marketplace departments)
            val categories = listOf(
                Triple("cat_fashion", "Apparel", Triple("fashion", "#DFF6F0", 1)),
                Triple("cat_shoes", "Footwear", Triple("shoes", "#FFE9E2", 2)),
                Triple("cat_watches", "Watches", Triple("watch", "#EAEBFF", 3)),
                Triple("cat_bags", "Bags", Triple("bags", "#FEF3DC", 4)),
                Triple("cat_electronics", "Electronics", Triple("tech", "#E4F1FE", 5)),
                Triple("cat_beauty", "Beauty", Triple("beauty", "#FCE8F3", 6)),
                Triple("cat_home", "Home", Triple("home", "#E8F5E9", 7)),
                Triple("cat_fragrance", "Fragrances", Triple("fragrance", "#FFF3E0", 8)),
                Triple("cat_sports", "Sports", Triple("sports", "#E0F2F1", 9)),
                Triple("cat_eyewear", "Eyewear", Triple("eyewear", "#EDE7F6", 10))
            )
            categories.forEach { (id, name, meta) ->
                batch.set(
                    db.collection("categories").document(id),
                    mapOf(
                        "name" to name,
                        "slug" to name.lowercase(),
                        "iconKey" to meta.first,
                        "tintHex" to meta.second,
                        "productCount" to 12,
                        "active" to true,
                        "sortOrder" to meta.third,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // Promotional Banners
            batch.set(
                db.collection("banners").document("banner_summer"),
                mapOf(
                    "title" to "SUMMER SALE",
                    "subtitle" to "Up to 50% Off Verified Pakistani Brands",
                    "badgeText" to "End of Season",
                    "ctaText" to "Shop Now",
                    "promoCode" to "SHOP20",
                    "imageKey" to "hero",
                    "active" to true,
                    "sortOrder" to 1,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // Coupons
            batch.set(
                db.collection("coupons").document("SHOP20"),
                mapOf(
                    "code" to "SHOP20",
                    "description" to "Flat 20% OFF on orders above Rs 3,000 (up to Rs 2,500)",
                    "discountType" to "PERCENTAGE",
                    "discountValue" to 20.0,
                    "minPurchasePkr" to 3000.0,
                    "maxDiscountPkr" to 2500.0,
                    "active" to true,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                db.collection("coupons").document("WELCOME500"),
                mapOf(
                    "code" to "WELCOME500",
                    "description" to "Flat Rs 500 OFF on orders above Rs 2,000",
                    "discountType" to "FIXED",
                    "discountValue" to 500.0,
                    "minPurchasePkr" to 2000.0,
                    "maxDiscountPkr" to 500.0,
                    "active" to true,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // Approved Multi-Vendor Storefronts (6 verified Pakistani partner stores)
            batch.set(
                db.collection("vendors").document("vend_indus_atelier"),
                mapOf(
                    "ownerUid" to uid,
                    "ownerName" to ownerName,
                    "storeName" to "Indus Atelier",
                    "slug" to "indus-atelier",
                    "description" to "Lahore-based luxury streetwear and tailored outerwear crafted from premium Pakistani combed cotton.",
                    "city" to "Lahore",
                    "province" to "Punjab",
                    "businessCategory" to "Apparel",
                    "applicationStatus" to "APPROVED",
                    "active" to true,
                    "featured" to true,
                    "commissionRate" to 10.0,
                    "rating" to 4.9,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                db.collection("vendors").document("vend_karachi_kicks"),
                mapOf(
                    "ownerUid" to "partner_karachi_kicks",
                    "ownerName" to "Zainab Footwear Co.",
                    "storeName" to "Karachi Kicks Lab",
                    "slug" to "karachi-kicks-lab",
                    "description" to "Performance sneakers and everyday athletic footwear shipped nationwide from Karachi.",
                    "city" to "Karachi",
                    "province" to "Sindh",
                    "businessCategory" to "Footwear",
                    "applicationStatus" to "APPROVED",
                    "active" to true,
                    "featured" to true,
                    "commissionRate" to 12.0,
                    "rating" to 4.8,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                db.collection("vendors").document("vend_margalla_horology"),
                mapOf(
                    "ownerUid" to "partner_margalla_horology",
                    "ownerName" to "Saad Timepieces",
                    "storeName" to "Margalla Horology",
                    "slug" to "margalla-horology",
                    "description" to "Precision matte-black chronographs, polarized eyewear, and leather accessories curated in Islamabad.",
                    "city" to "Islamabad",
                    "province" to "ICT",
                    "businessCategory" to "Watches",
                    "applicationStatus" to "APPROVED",
                    "active" to true,
                    "featured" to true,
                    "commissionRate" to 8.0,
                    "rating" to 4.9,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                db.collection("vendors").document("vend_lahore_tech_hub"),
                mapOf(
                    "ownerUid" to "partner_lahore_tech",
                    "ownerName" to "Bilal Tech Studio",
                    "storeName" to "Lahore Audio & Tech",
                    "slug" to "lahore-audio-tech",
                    "description" to "Studio-grade ANC headphones, wireless earbuds, and tactile mechanical keyboards with 1-year local warranty.",
                    "city" to "Lahore",
                    "province" to "Punjab",
                    "businessCategory" to "Electronics",
                    "applicationStatus" to "APPROVED",
                    "active" to true,
                    "featured" to true,
                    "commissionRate" to 9.0,
                    "rating" to 4.8,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                db.collection("vendors").document("vend_hunza_botanicals"),
                mapOf(
                    "ownerUid" to "partner_hunza_botanicals",
                    "ownerName" to "Amina Wellness Lab",
                    "storeName" to "Hunza Botanicals",
                    "slug" to "hunza-botanicals",
                    "description" to "Cold-pressed northern botanical skincare serums, Himalayan clay masks, and small-batch oud fragrances.",
                    "city" to "Islamabad",
                    "province" to "ICT",
                    "businessCategory" to "Beauty",
                    "applicationStatus" to "APPROVED",
                    "active" to true,
                    "featured" to true,
                    "commissionRate" to 11.0,
                    "rating" to 4.9,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )
            batch.set(
                db.collection("vendors").document("vend_multan_craft_home"),
                mapOf(
                    "ownerUid" to "partner_multan_craft",
                    "ownerName" to "Sialkot & Multan Artisans",
                    "storeName" to "Multan Craft & Living",
                    "slug" to "multan-craft-living",
                    "description" to "Hand-glazed Multan ceramics, Sialkot full-grain leather bags, and eco-cork fitness essentials.",
                    "city" to "Multan",
                    "province" to "Punjab",
                    "businessCategory" to "Home",
                    "applicationStatus" to "APPROVED",
                    "active" to true,
                    "featured" to true,
                    "commissionRate" to 10.0,
                    "rating" to 4.8,
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // 19 Curated Multi-Vendor Products Across All 10 Categories
            val seedProducts = listOf(
                mapOf(
                    "docId" to "prod_urban_denim",
                    "vendorId" to "vend_indus_atelier",
                    "vendorOwnerUid" to uid,
                    "vendorName" to "Indus Atelier",
                    "name" to "Urban Selvedge Denim Jacket",
                    "brand" to "Indus Atelier",
                    "description" to "Structured heavyweight indigo denim jacket with brushed copper hardware, twin chest pockets, and relaxed contemporary tailoring built for year-round layering.",
                    "material" to "100% Premium Combed Pakistani Cotton (14oz)",
                    "categoryId" to "cat_fashion",
                    "categoryName" to "Apparel",
                    "sku" to "IND-DNM-104",
                    "imageKey" to "denim",
                    "pricePkr" to 7500.0,
                    "originalPricePkr" to 9800.0,
                    "stock" to 32,
                    "incomingStock" to 20,
                    "sizes" to listOf("S", "M", "L", "XL"),
                    "colors" to listOf("Deep Indigo", "Washed Slate", "Obsidian"),
                    "rating" to 4.9,
                    "reviewCount" to 48,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_aero_sneaker",
                    "vendorId" to "vend_karachi_kicks",
                    "vendorOwnerUid" to "partner_karachi_kicks",
                    "vendorName" to "Karachi Kicks Lab",
                    "name" to "AeroStride Runner Sneakers",
                    "brand" to "Kicks Lab",
                    "description" to "Ultra-light breathable knit running shoes with responsive dual-density midsole cushioning and terracotta traction pods engineered for city streets.",
                    "material" to "Engineered Mesh + EVA Cloud Foam",
                    "categoryId" to "cat_shoes",
                    "categoryName" to "Footwear",
                    "sku" to "KKL-SNK-209",
                    "imageKey" to "sneaker",
                    "pricePkr" to 8950.0,
                    "originalPricePkr" to 11500.0,
                    "stock" to 18,
                    "incomingStock" to 45,
                    "sizes" to listOf("40", "41", "42", "43", "44"),
                    "colors" to listOf("Ivory Terracotta", "Graphite", "Sand"),
                    "rating" to 4.8,
                    "reviewCount" to 74,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_noir_chronograph",
                    "vendorId" to "vend_margalla_horology",
                    "vendorOwnerUid" to "partner_margalla_horology",
                    "vendorName" to "Margalla Horology",
                    "name" to "Obsidian Chrono Leather Watch",
                    "brand" to "Margalla",
                    "description" to "Matte-black 42mm stainless steel chronograph with sapphire mineral crystal, luminous indices, 5ATM water resistance, and hand-stitched espresso leather strap.",
                    "material" to "316L Brushed Steel & Full-Grain Leather",
                    "categoryId" to "cat_watches",
                    "categoryName" to "Watches",
                    "sku" to "MRG-WTC-305",
                    "imageKey" to "watch",
                    "pricePkr" to 12400.0,
                    "originalPricePkr" to 15900.0,
                    "stock" to 14,
                    "incomingStock" to 15,
                    "sizes" to listOf("40mm", "42mm"),
                    "colors" to listOf("Matte Black", "Espresso Bronze"),
                    "rating" to 4.9,
                    "reviewCount" to 36,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_anc_headphones",
                    "vendorId" to "vend_lahore_tech_hub",
                    "vendorOwnerUid" to "partner_lahore_tech",
                    "vendorName" to "Lahore Audio & Tech",
                    "name" to "Studio ANC Wireless Headphones",
                    "brand" to "SoundCraft PK",
                    "description" to "Hybrid 42dB active noise cancelling over-ear headphones with 55-hour battery life, plush memory-foam earcups, multipoint Bluetooth 5.3, and USB-C fast charging.",
                    "material" to "Anodized Aluminum & Protein Leather",
                    "categoryId" to "cat_electronics",
                    "categoryName" to "Electronics",
                    "sku" to "LAT-AUD-501",
                    "imageKey" to "headphones",
                    "pricePkr" to 11800.0,
                    "originalPricePkr" to 14900.0,
                    "stock" to 22,
                    "incomingStock" to 30,
                    "sizes" to listOf("Standard"),
                    "colors" to listOf("Midnight Matte", "Warm Silver", "Forest Green"),
                    "rating" to 4.9,
                    "reviewCount" to 63,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_pulse_earbuds",
                    "vendorId" to "vend_lahore_tech_hub",
                    "vendorOwnerUid" to "partner_lahore_tech",
                    "vendorName" to "Lahore Audio & Tech",
                    "name" to "Pulse Pro True Wireless Earbuds",
                    "brand" to "SoundCraft PK",
                    "description" to "Pocket-sized IPX5 sweatproof wireless earbuds with dual-mic ENC crystal call clarity, 32-hour charging case, and low-latency gaming mode.",
                    "material" to "Acoustic Polymer & Silicone Tips",
                    "categoryId" to "cat_electronics",
                    "categoryName" to "Electronics",
                    "sku" to "LAT-EBD-514",
                    "imageKey" to "earbuds",
                    "pricePkr" to 4650.0,
                    "originalPricePkr" to 5999.0,
                    "stock" to 40,
                    "incomingStock" to 50,
                    "sizes" to listOf("Standard"),
                    "colors" to listOf("Pearl White", "Obsidian"),
                    "rating" to 4.7,
                    "reviewCount" to 92,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_mech_keyboard",
                    "vendorId" to "vend_lahore_tech_hub",
                    "vendorOwnerUid" to "partner_lahore_tech",
                    "vendorName" to "Lahore Audio & Tech",
                    "name" to "MechLite 75% Wireless Keyboard",
                    "brand" to "KeyForge",
                    "description" to "Compact hot-swappable 75% mechanical keyboard with gasket mount, PBT double-shot keycaps, rotary aluminum volume knob, and tri-mode wireless connectivity.",
                    "material" to "CNC Aluminum Frame & PBT Keycaps",
                    "categoryId" to "cat_electronics",
                    "categoryName" to "Electronics",
                    "sku" to "LAT-KBD-528",
                    "imageKey" to "keyboard",
                    "pricePkr" to 9400.0,
                    "originalPricePkr" to 11800.0,
                    "stock" to 16,
                    "incomingStock" to 20,
                    "sizes" to listOf("75% Layout"),
                    "colors" to listOf("Graphite Mint", "Retro Cream"),
                    "rating" to 4.9,
                    "reviewCount" to 41,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_hunza_glow_serum",
                    "vendorId" to "vend_hunza_botanicals",
                    "vendorOwnerUid" to "partner_hunza_botanicals",
                    "vendorName" to "Hunza Botanicals",
                    "name" to "Hunza Apricot & Vitamin C Serum",
                    "brand" to "Hunza Botanicals",
                    "description" to "Dermatologist-tested brightening facial serum combining cold-pressed Hunza apricot kernel oil with 15% stabilized Vitamin C and hyaluronic acid for luminous hydration.",
                    "material" to "Cold-Pressed Botanical Extract (30ml Glass)",
                    "categoryId" to "cat_beauty",
                    "categoryName" to "Beauty",
                    "sku" to "HNZ-SRM-601",
                    "imageKey" to "serum",
                    "pricePkr" to 2850.0,
                    "originalPricePkr" to 3600.0,
                    "stock" to 50,
                    "incomingStock" to 60,
                    "sizes" to listOf("30ml", "50ml"),
                    "colors" to listOf("Golden Amber"),
                    "rating" to 4.9,
                    "reviewCount" to 112,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_rose_skincare_kit",
                    "vendorId" to "vend_hunza_botanicals",
                    "vendorOwnerUid" to "partner_hunza_botanicals",
                    "vendorName" to "Hunza Botanicals",
                    "name" to "Himalayan Rose Clay Ritual Kit",
                    "brand" to "Hunza Botanicals",
                    "description" to "Three-step detoxifying skincare box featuring pink Himalayan clay mask, organic rosewater toning mist, and gentle oat barrier moisturizer.",
                    "material" to "100% Paraben-Free Natural Minerals",
                    "categoryId" to "cat_beauty",
                    "categoryName" to "Beauty",
                    "sku" to "HNZ-KIT-612",
                    "imageKey" to "skincare",
                    "pricePkr" to 4200.0,
                    "originalPricePkr" to 5400.0,
                    "stock" to 28,
                    "incomingStock" to 25,
                    "sizes" to listOf("3-Piece Set"),
                    "colors" to listOf("Rose Quartz"),
                    "rating" to 4.8,
                    "reviewCount" to 57,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_royal_oud_parfum",
                    "vendorId" to "vend_hunza_botanicals",
                    "vendorOwnerUid" to "partner_hunza_botanicals",
                    "vendorName" to "Hunza Botanicals",
                    "name" to "Royal Amber & Oud Eau de Parfum",
                    "brand" to "Hunza Maison",
                    "description" to "Long-lasting 12-hour luxury unisex extrait blending smoky agarwood, saffron, warm golden amber, and cedarwood notes in a weighted magnetic-cap flacon.",
                    "material" to "Extrait de Parfum 100ml (25% Oil Concentration)",
                    "categoryId" to "cat_fragrance",
                    "categoryName" to "Fragrances",
                    "sku" to "HNZ-OUD-701",
                    "imageKey" to "oud",
                    "pricePkr" to 6400.0,
                    "originalPricePkr" to 8200.0,
                    "stock" to 25,
                    "incomingStock" to 30,
                    "sizes" to listOf("50ml", "100ml"),
                    "colors" to listOf("Amber Gold", "Velvet Noir"),
                    "rating" to 5.0,
                    "reviewCount" to 84,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_sialkot_leather_bag",
                    "vendorId" to "vend_multan_craft_home",
                    "vendorOwnerUid" to "partner_multan_craft",
                    "vendorName" to "Multan Craft & Living",
                    "name" to "Sialkot Full-Grain Laptop Messenger",
                    "brand" to "Craft & Co.",
                    "description" to "Hand-stitched vegetable-tanned Sialkot leather messenger fitting up to 16-inch laptops, with brass buckles, padded divider, and detachable shoulder strap.",
                    "material" to "100% Full-Grain Saddle Leather & Brass",
                    "categoryId" to "cat_bags",
                    "categoryName" to "Bags",
                    "sku" to "MCL-BAG-801",
                    "imageKey" to "leather_bag",
                    "pricePkr" to 10500.0,
                    "originalPricePkr" to 13500.0,
                    "stock" to 15,
                    "incomingStock" to 20,
                    "sizes" to listOf("14 inch", "16 inch"),
                    "colors" to listOf("Cognac Tan", "Dark Espresso"),
                    "rating" to 4.9,
                    "reviewCount" to 47,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_multan_ceramic_lamp",
                    "vendorId" to "vend_multan_craft_home",
                    "vendorOwnerUid" to "partner_multan_craft",
                    "vendorName" to "Multan Craft & Living",
                    "name" to "Multan Blue-Glaze Ceramic Table Lamp",
                    "brand" to "Multan Artisans",
                    "description" to "Hand-painted Kashigari cobalt ceramic bedside lamp paired with a warm linen drum shade and dimmable LED warm-white bulb included.",
                    "material" to "Hand-Glazed Stoneware & Natural Linen",
                    "categoryId" to "cat_home",
                    "categoryName" to "Home",
                    "sku" to "MCL-LMP-814",
                    "imageKey" to "lamp",
                    "pricePkr" to 5800.0,
                    "originalPricePkr" to 7200.0,
                    "stock" to 19,
                    "incomingStock" to 15,
                    "sizes" to listOf("Medium 42cm"),
                    "colors" to listOf("Cobalt Ivory", "Emerald Glaze"),
                    "rating" to 4.8,
                    "reviewCount" to 33,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_artisan_espresso_set",
                    "vendorId" to "vend_multan_craft_home",
                    "vendorOwnerUid" to "partner_multan_craft",
                    "vendorName" to "Multan Craft & Living",
                    "name" to "Artisan Pour-Over Coffee Carafe Set",
                    "brand" to "Multan Artisans",
                    "description" to "Borosilicate glass pour-over coffee brewer with walnut collar, reusable stainless mesh filter, and two matching double-wall tasting mugs.",
                    "material" to "Borosilicate Glass & Oiled Walnut Wood",
                    "categoryId" to "cat_home",
                    "categoryName" to "Home",
                    "sku" to "MCL-COF-829",
                    "imageKey" to "coffee",
                    "pricePkr" to 4950.0,
                    "originalPricePkr" to 6200.0,
                    "stock" to 26,
                    "incomingStock" to 20,
                    "sizes" to listOf("600ml Set"),
                    "colors" to listOf("Walnut Clear", "Smoked Charcoal"),
                    "rating" to 4.9,
                    "reviewCount" to 38,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_progrip_fitness_mat",
                    "vendorId" to "vend_multan_craft_home",
                    "vendorOwnerUid" to "partner_multan_craft",
                    "vendorName" to "Multan Craft & Living",
                    "name" to "ProGrip Eco-Cork Yoga & Training Mat",
                    "brand" to "ActivePK",
                    "description" to "Extra-wide 6mm antimicrobial natural cork surface with high-density non-slip rubber base and cotton carry strap for studio yoga and home HIIT workouts.",
                    "material" to "Natural Portuguese Cork & Tree Rubber",
                    "categoryId" to "cat_sports",
                    "categoryName" to "Sports",
                    "sku" to "MCL-SPT-901",
                    "imageKey" to "fitness",
                    "pricePkr" to 3900.0,
                    "originalPricePkr" to 4900.0,
                    "stock" to 34,
                    "incomingStock" to 40,
                    "sizes" to listOf("183 x 66 cm"),
                    "colors" to listOf("Natural Cork", "Charcoal Trim"),
                    "rating" to 4.8,
                    "reviewCount" to 45,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_carbon_sunglasses",
                    "vendorId" to "vend_margalla_horology",
                    "vendorOwnerUid" to "partner_margalla_horology",
                    "vendorName" to "Margalla Horology",
                    "name" to "Polarized Carbon Aviator Sunglasses",
                    "brand" to "Margalla Optics",
                    "description" to "Featherweight UV400 polarized TAC lens aviators with brushed titanium bridge, spring hinges, and hard microfiber travel case.",
                    "material" to "Brushed Titanium Alloy & Polarized TAC",
                    "categoryId" to "cat_eyewear",
                    "categoryName" to "Eyewear",
                    "sku" to "MRG-EYE-950",
                    "imageKey" to "sunglasses",
                    "pricePkr" to 3450.0,
                    "originalPricePkr" to 4500.0,
                    "stock" to 30,
                    "incomingStock" to 25,
                    "sizes" to listOf("58mm Standard"),
                    "colors" to listOf("Matte Gunmetal", "Gold Green"),
                    "rating" to 4.8,
                    "reviewCount" to 52,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_linen_mandarin_kurta",
                    "vendorId" to "vend_indus_atelier",
                    "vendorOwnerUid" to uid,
                    "vendorName" to "Indus Atelier",
                    "name" to "Breathable Linen Mandarin Kurta",
                    "brand" to "Indus Atelier",
                    "description" to "Tailored summer-ready Egyptian cotton-linen blend kurta with clean concealed placket, crisp mandarin collar, and reinforced side pockets.",
                    "material" to "70% Linen & 30% Long-Staple Cotton",
                    "categoryId" to "cat_fashion",
                    "categoryName" to "Apparel",
                    "sku" to "IND-KRT-142",
                    "imageKey" to "kurta",
                    "pricePkr" to 4400.0,
                    "originalPricePkr" to 5600.0,
                    "stock" to 42,
                    "incomingStock" to 30,
                    "sizes" to listOf("S", "M", "L", "XL"),
                    "colors" to listOf("Sage Mint", "Ivory Cream", "Charcoal"),
                    "rating" to 4.9,
                    "reviewCount" to 61,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_heritage_overshirt",
                    "vendorId" to "vend_indus_atelier",
                    "vendorOwnerUid" to uid,
                    "vendorName" to "Indus Atelier",
                    "name" to "Heritage Indigo Work Overshirt",
                    "brand" to "Indus Atelier",
                    "description" to "Minimalist smart-casual shacket tailored in breathable rinsed indigo twill with tonal stitching and reinforced cuff plackets.",
                    "material" to "Organic Brushed Cotton Twill",
                    "categoryId" to "cat_fashion",
                    "categoryName" to "Apparel",
                    "sku" to "IND-OVR-118",
                    "imageKey" to "denim",
                    "pricePkr" to 5200.0,
                    "originalPricePkr" to 6800.0,
                    "stock" to 24,
                    "incomingStock" to 10,
                    "sizes" to listOf("S", "M", "L", "XL"),
                    "colors" to listOf("Midnight Indigo", "Stone"),
                    "rating" to 4.7,
                    "reviewCount" to 19,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_velocity_trainer",
                    "vendorId" to "vend_karachi_kicks",
                    "vendorOwnerUid" to "partner_karachi_kicks",
                    "vendorName" to "Karachi Kicks Lab",
                    "name" to "Velocity Street Trainer",
                    "brand" to "Kicks Lab",
                    "description" to "Sculpted lifestyle sneaker pairing tonal charcoal overlays with cushioned heel support for all-day comfort.",
                    "material" to "Recycled Knit & Gum Rubber Outsole",
                    "categoryId" to "cat_shoes",
                    "categoryName" to "Footwear",
                    "sku" to "KKL-TRN-221",
                    "imageKey" to "sneaker",
                    "pricePkr" to 6900.0,
                    "originalPricePkr" to 8500.0,
                    "stock" to 16,
                    "incomingStock" to 30,
                    "sizes" to listOf("40", "41", "42", "43"),
                    "colors" to listOf("Alabaster", "Carbon"),
                    "rating" to 4.6,
                    "reviewCount" to 29,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_titanium_dive_watch",
                    "vendorId" to "vend_margalla_horology",
                    "vendorOwnerUid" to "partner_margalla_horology",
                    "vendorName" to "Margalla Horology",
                    "name" to "Margalla Titanium Dive Watch",
                    "brand" to "Margalla",
                    "description" to "10ATM water-resistant unidirectional ceramic bezel diver with Japanese quartz movement, anti-reflective glass, and quick-fit steel bracelet.",
                    "material" to "Grade-2 Titanium & Ceramic Bezel",
                    "categoryId" to "cat_watches",
                    "categoryName" to "Watches",
                    "sku" to "MRG-DIV-318",
                    "imageKey" to "watch",
                    "pricePkr" to 15900.0,
                    "originalPricePkr" to 19500.0,
                    "stock" to 11,
                    "incomingStock" to 12,
                    "sizes" to listOf("41mm", "43mm"),
                    "colors" to listOf("Deep Emerald", "Ocean Navy"),
                    "rating" to 4.9,
                    "reviewCount" to 27,
                    "moderationStatus" to "APPROVED",
                    "featured" to false,
                    "active" to true
                ),
                mapOf(
                    "docId" to "prod_studio_edition_pack",
                    "vendorId" to "vend_margalla_horology",
                    "vendorOwnerUid" to "partner_margalla_horology",
                    "vendorName" to "Margalla Horology",
                    "name" to "Executive Collector Gift Set",
                    "brand" to "Margalla",
                    "description" to "Limited gift edition pairing our signature minimalist matte timepiece with a quick-release spare strap and travel pouch.",
                    "material" to "Anodized Alloy & Pebbled Leather",
                    "categoryId" to "cat_bags",
                    "categoryName" to "Bags",
                    "sku" to "MRG-GFT-401",
                    "imageKey" to "hero",
                    "pricePkr" to 14800.0,
                    "originalPricePkr" to 18500.0,
                    "stock" to 14,
                    "incomingStock" to 12,
                    "sizes" to listOf("One Size"),
                    "colors" to listOf("Mint & Obsidian", "Sand & Gold"),
                    "rating" to 5.0,
                    "reviewCount" to 15,
                    "moderationStatus" to "APPROVED",
                    "featured" to true,
                    "active" to true
                )
            )

            seedProducts.forEach { raw ->
                val docId = raw["docId"] as String
                val data = raw.filterKeys { it != "docId" } + mapOf("createdAt" to now, "updatedAt" to now)
                batch.set(db.collection("products").document(docId), data)
            }

            batch.commit().await()
            writeAuditLog("SEED_MARKETPLACE", "marketplace", "Seeded 10 categories, 6 approved vendors, 19 products, 2 coupons")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "marketplace/seed")
            Result.failure(e)
        }
    }
}
