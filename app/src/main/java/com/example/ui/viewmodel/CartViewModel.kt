package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Product
import com.example.data.model.formatPkr
import com.example.data.remote.CartRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CartUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val items: List<CartItem> = emptyList(),
    val pendingItemIds: Set<String> = emptySet(),
    val appliedCoupon: Coupon? = null,
    val couponError: String? = null,
    val shippingPerVendorPkr: Double = 250.0,
    val lastRemovedItem: CartItem? = null
) {
    val groupedByVendor: Map<String, List<CartItem>>
        get() = items.groupBy { it.vendorName }

    val selectedItems: List<CartItem>
        get() = items.filter { it.selected }

    val totalItemCount: Int
        get() = items.sumOf { it.quantity }.toInt()

    val selectedItemCount: Int
        get() = selectedItems.sumOf { it.quantity }.toInt()

    val selectedVendorCount: Int
        get() = selectedItems.map { it.vendorId }.distinct().size

    val allSelected: Boolean
        get() = items.isNotEmpty() && items.all { it.selected }

    val subtotalPkr: Double
        get() = selectedItems.sumOf { it.lineTotalPkr }

    val productSavingsPkr: Double
        get() = selectedItems.sumOf {
            (it.originalPricePkr - it.unitPricePkr).coerceAtLeast(0.0) * it.quantity
        }

    val shippingPkr: Double
        get() = selectedVendorCount * shippingPerVendorPkr

    val discountPkr: Double
        get() = appliedCoupon?.calculateDiscount(subtotalPkr) ?: 0.0

    val totalSavingsPkr: Double
        get() = productSavingsPkr + discountPkr

    val grandTotalPkr: Double
        get() = (subtotalPkr - discountPkr + shippingPkr).coerceAtLeast(0.0)

    val canCheckout: Boolean
        get() = selectedItems.isNotEmpty() && pendingItemIds.isEmpty()
}

sealed interface CartEvent {
    data class ShowSnackbar(val message: String, val allowUndo: Boolean = false) : CartEvent
}

private data class CartOverlayState(
    val optimisticQuantities: Map<String, Long> = emptyMap(),
    val optimisticSelections: Map<String, Boolean> = emptyMap(),
    val optimisticRemovedIds: Set<String> = emptySet(),
    val pendingItemIds: Set<String> = emptySet(),
    val appliedCoupon: Coupon? = null,
    val couponError: String? = null,
    val shippingPerVendorPkr: Double = 250.0,
    val lastRemovedItem: CartItem? = null
)

class CartViewModel(
    private val cartRepository: CartRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "CartViewModel"
        const val STOP_TIMEOUT_MS = 5000L
        const val MAX_ITEM_QUANTITY = 99
    }

    private val _events = MutableSharedFlow<CartEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<CartEvent> = _events.asSharedFlow()

    private val _overlay = MutableStateFlow(CartOverlayState())

    private val remoteCartState: StateFlow<UiState<List<CartItem>>> =
        cartRepository.observeCart(currentUserId)
            .map<List<CartItem>, UiState<List<CartItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                runCatching { Log.w(TAG, "Error observing cart stream", root) }
                emit(UiState.Error(root.localizedMessage ?: "Failed to load shopping cart"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val uiState: StateFlow<CartUiState> = combine(remoteCartState, _overlay) { remote, overlay ->
        when (remote) {
            is UiState.Loading -> CartUiState(
                isLoading = true,
                shippingPerVendorPkr = overlay.shippingPerVendorPkr
            )
            is UiState.Error -> CartUiState(
                isLoading = false,
                errorMessage = remote.message,
                shippingPerVendorPkr = overlay.shippingPerVendorPkr
            )
            is UiState.Success -> {
                val mergedItems = remote.data
                    .filterNot { it.id in overlay.optimisticRemovedIds }
                    .map { item ->
                        val qty = overlay.optimisticQuantities[item.id] ?: item.quantity
                        val sel = overlay.optimisticSelections[item.id] ?: item.selected
                        if (qty != item.quantity || sel != item.selected) {
                            item.copy(quantity = qty, selected = sel)
                        } else {
                            item
                        }
                    }

                // Automatically revalidate coupon if cart subtotal drops below minimum spend
                val selectedSubtotal = mergedItems.filter { it.selected }.sumOf { it.lineTotalPkr }
                val activeCoupon = overlay.appliedCoupon?.takeIf {
                    it.active && selectedSubtotal >= it.minPurchasePkr
                }

                CartUiState(
                    isLoading = false,
                    errorMessage = null,
                    items = mergedItems,
                    pendingItemIds = overlay.pendingItemIds,
                    appliedCoupon = activeCoupon,
                    couponError = overlay.couponError,
                    shippingPerVendorPkr = overlay.shippingPerVendorPkr,
                    lastRemovedItem = overlay.lastRemovedItem
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = CartUiState(isLoading = true)
    )

    fun syncShippingRate(standardShippingPkr: Double) {
        if (standardShippingPkr >= 0.0 && _overlay.value.shippingPerVendorPkr != standardShippingPkr) {
            _overlay.update { it.copy(shippingPerVendorPkr = standardShippingPkr) }
        }
    }

    fun addItem(
        product: Product,
        size: String = product.sizes.firstOrNull() ?: "Standard",
        color: String = product.colors.firstOrNull() ?: "Original",
        quantity: Int = 1
    ) {
        val safeQty = quantity.coerceIn(1, MAX_ITEM_QUANTITY)
        if (product.stock <= 0L) {
            emitSnackbar("${product.name} is currently out of stock")
            return
        }
        if (safeQty > product.stock) {
            emitSnackbar("Only ${product.stock} unit(s) available for ${product.name}")
            return
        }

        viewModelScope.launch {
            val result = cartRepository.addToCart(product, size, color, safeQty)
            result.fold(
                onSuccess = { emitSnackbar("Added ${product.name} to cart") },
                onFailure = { err -> emitSnackbar(err.localizedMessage ?: "Could not add item to cart") }
            )
        }
    }

    fun incrementQuantity(itemId: String) {
        val current = uiState.value.items.firstOrNull { it.id == itemId } ?: return
        if (current.quantity >= MAX_ITEM_QUANTITY) {
            emitSnackbar("Maximum $MAX_ITEM_QUANTITY units per item")
            return
        }
        updateQuantity(itemId, (current.quantity + 1L).toInt())
    }

    fun decrementQuantity(itemId: String) {
        val current = uiState.value.items.firstOrNull { it.id == itemId } ?: return
        if (current.quantity <= 1L) {
            removeItem(itemId)
        } else {
            updateQuantity(itemId, (current.quantity - 1L).toInt())
        }
    }

    fun updateQuantity(itemId: String, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeItem(itemId)
            return
        }
        val clamped = newQuantity.coerceIn(1, MAX_ITEM_QUANTITY)
        _overlay.update { state ->
            state.copy(
                optimisticQuantities = state.optimisticQuantities + (itemId to clamped.toLong()),
                pendingItemIds = state.pendingItemIds + itemId
            )
        }

        viewModelScope.launch {
            val result = cartRepository.updateCartItemQuantity(itemId, clamped)
            _overlay.update { state ->
                state.copy(
                    optimisticQuantities = state.optimisticQuantities - itemId,
                    pendingItemIds = state.pendingItemIds - itemId
                )
            }
            result.onFailure { err ->
                emitSnackbar(err.localizedMessage ?: "Could not update quantity")
            }
        }
    }

    fun removeItem(itemId: String) {
        val target = uiState.value.items.firstOrNull { it.id == itemId } ?: return
        _overlay.update { state ->
            state.copy(
                optimisticRemovedIds = state.optimisticRemovedIds + itemId,
                pendingItemIds = state.pendingItemIds + itemId,
                lastRemovedItem = target
            )
        }

        viewModelScope.launch {
            val result = cartRepository.removeCartItem(itemId)
            _overlay.update { state ->
                state.copy(
                    optimisticRemovedIds = state.optimisticRemovedIds - itemId,
                    pendingItemIds = state.pendingItemIds - itemId
                )
            }
            result.fold(
                onSuccess = {
                    emitSnackbar("Removed ${target.productName}", allowUndo = true)
                },
                onFailure = { err ->
                    _overlay.update { it.copy(lastRemovedItem = null) }
                    emitSnackbar(err.localizedMessage ?: "Could not remove item")
                }
            )
        }
    }

    fun undoLastRemove() {
        val itemToRestore = _overlay.value.lastRemovedItem ?: return
        _overlay.update { it.copy(lastRemovedItem = null) }
        viewModelScope.launch {
            val result = cartRepository.restoreCartItem(itemToRestore)
            result.fold(
                onSuccess = { emitSnackbar("Restored ${itemToRestore.productName}") },
                onFailure = { err -> emitSnackbar(err.localizedMessage ?: "Could not restore item") }
            )
        }
    }

    fun toggleItemSelected(itemId: String) {
        val current = uiState.value.items.firstOrNull { it.id == itemId } ?: return
        val nextSelected = !current.selected
        _overlay.update { state ->
            state.copy(
                optimisticSelections = state.optimisticSelections + (itemId to nextSelected),
                pendingItemIds = state.pendingItemIds + itemId
            )
        }

        viewModelScope.launch {
            val result = cartRepository.toggleCartItemSelected(itemId, nextSelected)
            _overlay.update { state ->
                state.copy(
                    optimisticSelections = state.optimisticSelections - itemId,
                    pendingItemIds = state.pendingItemIds - itemId
                )
            }
            result.onFailure { err ->
                emitSnackbar(err.localizedMessage ?: "Could not update item selection")
            }
        }
    }

    fun toggleSelectAll() {
        val items = uiState.value.items
        if (items.isEmpty()) return
        val nextSelected = !uiState.value.allSelected
        val ids = items.map { it.id }

        _overlay.update { state ->
            state.copy(
                optimisticSelections = state.optimisticSelections + ids.associateWith { nextSelected },
                pendingItemIds = state.pendingItemIds + ids
            )
        }

        viewModelScope.launch {
            val result = cartRepository.setAllCartItemsSelected(ids, nextSelected)
            _overlay.update { state ->
                state.copy(
                    optimisticSelections = state.optimisticSelections - ids.toSet(),
                    pendingItemIds = state.pendingItemIds - ids.toSet()
                )
            }
            result.onFailure { err ->
                emitSnackbar(err.localizedMessage ?: "Could not update selections")
            }
        }
    }

    fun clearCart() {
        val ids = uiState.value.items.map { it.id }
        if (ids.isEmpty()) return

        _overlay.update { state ->
            state.copy(
                optimisticRemovedIds = state.optimisticRemovedIds + ids,
                pendingItemIds = state.pendingItemIds + ids,
                appliedCoupon = null,
                couponError = null,
                lastRemovedItem = null
            )
        }

        viewModelScope.launch {
            val result = cartRepository.removeCartItems(ids)
            _overlay.update { state ->
                state.copy(
                    optimisticRemovedIds = state.optimisticRemovedIds - ids.toSet(),
                    pendingItemIds = state.pendingItemIds - ids.toSet()
                )
            }
            result.fold(
                onSuccess = { emitSnackbar("Shopping cart cleared") },
                onFailure = { err -> emitSnackbar(err.localizedMessage ?: "Could not clear cart") }
            )
        }
    }

    fun applyCoupon(rawCode: String, availableCoupons: List<Coupon>) {
        val clean = rawCode.trim()
        if (clean.isEmpty()) {
            _overlay.update { it.copy(couponError = "Please enter a promo code") }
            return
        }
        val match = availableCoupons.firstOrNull {
            it.code.equals(clean, ignoreCase = true) && it.active
        }
        val subtotal = uiState.value.subtotalPkr
        when {
            match == null -> {
                _overlay.update { it.copy(appliedCoupon = null, couponError = "Invalid or expired promo code") }
            }
            subtotal < match.minPurchasePkr -> {
                _overlay.update {
                    it.copy(
                        appliedCoupon = null,
                        couponError = "Min spend ${formatPkr(match.minPurchasePkr)} required"
                    )
                }
            }
            else -> {
                _overlay.update { it.copy(appliedCoupon = match, couponError = null) }
                emitSnackbar("Promo code ${match.code} applied!")
            }
        }
    }

    fun clearCoupon() {
        _overlay.update { it.copy(appliedCoupon = null, couponError = null) }
    }

    fun clearCouponError() {
        if (_overlay.value.couponError != null) {
            _overlay.update { it.copy(couponError = null) }
        }
    }

    private fun emitSnackbar(message: String, allowUndo: Boolean = false) {
        _events.tryEmit(CartEvent.ShowSnackbar(message, allowUndo))
    }
}
