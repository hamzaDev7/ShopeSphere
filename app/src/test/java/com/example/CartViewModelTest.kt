package com.example

import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Product
import com.example.data.remote.CartRepository
import com.example.ui.viewmodel.CartEvent
import com.example.ui.viewmodel.CartViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeCartRepository(initialItems: List<CartItem> = emptyList()) : CartRepository {
    private val itemsFlow = MutableStateFlow(initialItems)

    override fun observeCart(uid: String): Flow<List<CartItem>> = itemsFlow

    override suspend fun addToCart(
        product: Product,
        selectedSize: String,
        selectedColor: String,
        quantity: Int
    ): Result<Unit> {
        val docId = "${product.id}_${selectedSize}_${selectedColor}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val current = itemsFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == docId }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            current.add(
                CartItem(
                    id = docId,
                    productId = product.id,
                    vendorId = product.vendorId,
                    vendorOwnerUid = product.vendorOwnerUid,
                    vendorName = product.vendorName,
                    productName = product.name,
                    imageKey = product.imageKey,
                    unitPricePkr = product.pricePkr,
                    originalPricePkr = product.originalPricePkr,
                    quantity = quantity.toLong(),
                    selectedSize = selectedSize,
                    selectedColor = selectedColor,
                    selected = true
                )
            )
        }
        itemsFlow.value = current
        return Result.success(Unit)
    }

    override suspend fun updateCartItemQuantity(itemId: String, newQuantity: Int): Result<Unit> {
        if (newQuantity <= 0) return removeCartItem(itemId)
        itemsFlow.value = itemsFlow.value.map {
            if (it.id == itemId) it.copy(quantity = newQuantity.toLong()) else it
        }
        return Result.success(Unit)
    }

    override suspend fun toggleCartItemSelected(itemId: String, selected: Boolean): Result<Unit> {
        itemsFlow.value = itemsFlow.value.map {
            if (it.id == itemId) it.copy(selected = selected) else it
        }
        return Result.success(Unit)
    }

    override suspend fun setAllCartItemsSelected(itemIds: List<String>, selected: Boolean): Result<Unit> {
        val idSet = itemIds.toSet()
        itemsFlow.value = itemsFlow.value.map {
            if (it.id in idSet) it.copy(selected = selected) else it
        }
        return Result.success(Unit)
    }

    override suspend fun removeCartItem(itemId: String): Result<Unit> {
        itemsFlow.value = itemsFlow.value.filterNot { it.id == itemId }
        return Result.success(Unit)
    }

    override suspend fun removeCartItems(itemIds: List<String>): Result<Unit> {
        val idSet = itemIds.toSet()
        itemsFlow.value = itemsFlow.value.filterNot { it.id in idSet }
        return Result.success(Unit)
    }

    override suspend fun restoreCartItem(item: CartItem): Result<Unit> {
        val current = itemsFlow.value.filterNot { it.id == item.id }
        itemsFlow.value = current + item
        return Result.success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val denimJacket = Product(
        id = "prod_1",
        vendorId = "vendor_a",
        vendorOwnerUid = "owner_a",
        vendorName = "Lahore Looms",
        name = "Indigo Denim Jacket",
        pricePkr = 4500.0,
        originalPricePkr = 6000.0,
        stock = 10L,
        sizes = listOf("M", "L"),
        colors = listOf("Indigo")
    )

    private val runnerShoes = Product(
        id = "prod_2",
        vendorId = "vendor_b",
        vendorOwnerUid = "owner_b",
        vendorName = "Karachi Kicks",
        name = "Urban Mesh Sneakers",
        pricePkr = 3200.0,
        originalPricePkr = 3200.0,
        stock = 5L,
        sizes = listOf("42"),
        colors = listOf("White")
    )

    private val outOfStockProduct = Product(
        id = "prod_3",
        vendorId = "vendor_a",
        vendorOwnerUid = "owner_a",
        vendorName = "Lahore Looms",
        name = "Sold Out Watch",
        pricePkr = 8000.0,
        originalPricePkr = 8000.0,
        stock = 0L
    )

    private val couponShop20 = Coupon(
        id = "c1",
        code = "SHOP20",
        discountType = "PERCENTAGE",
        discountValue = 20.0,
        minPurchasePkr = 5000.0,
        maxDiscountPkr = 1500.0,
        active = true
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addItem_mergesSameVariant_andSeparatesDifferentVariants() = runTest(testDispatcher) {
        val repo = FakeCartRepository()
        val vm = CartViewModel(repo, "user_1")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.addItem(denimJacket, size = "M", color = "Indigo", quantity = 1)
        vm.addItem(denimJacket, size = "M", color = "Indigo", quantity = 2)
        vm.addItem(denimJacket, size = "L", color = "Indigo", quantity = 1)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.items.size)
        assertEquals(4, state.totalItemCount)
        assertEquals(3L, state.items.first { it.selectedSize == "M" }.quantity)
        assertEquals(1L, state.items.first { it.selectedSize == "L" }.quantity)
    }

    @Test
    fun addItem_rejectsOutOfStockProduct() = runTest(testDispatcher) {
        val repo = FakeCartRepository()
        val vm = CartViewModel(repo, "user_1")
        val events = mutableListOf<CartEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        vm.addItem(outOfStockProduct)
        advanceUntilIdle()

        assertTrue(vm.uiState.value.items.isEmpty())
        val snackbar = events.lastOrNull() as? CartEvent.ShowSnackbar
        assertNotNull(snackbar)
        assertTrue(snackbar!!.message.contains("out of stock", ignoreCase = true))
    }

    @Test
    fun incrementAndDecrement_updatesQuantity_andRemovesAtZero() = runTest(testDispatcher) {
        val repo = FakeCartRepository()
        val vm = CartViewModel(repo, "user_1")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.addItem(denimJacket, size = "M", color = "Indigo", quantity = 1)
        advanceUntilIdle()
        val itemId = vm.uiState.value.items.single().id

        vm.incrementQuantity(itemId)
        advanceUntilIdle()
        assertEquals(2L, vm.uiState.value.items.single().quantity)

        vm.decrementQuantity(itemId)
        advanceUntilIdle()
        assertEquals(1L, vm.uiState.value.items.single().quantity)

        // Decrementing from 1 removes item
        vm.decrementQuantity(itemId)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.items.isEmpty())
    }

    @Test
    fun removeItem_andUndoLastRemove_restoresRemovedItem() = runTest(testDispatcher) {
        val repo = FakeCartRepository()
        val vm = CartViewModel(repo, "user_1")
        val events = mutableListOf<CartEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.collect { events.add(it) } }
        advanceUntilIdle()

        vm.addItem(denimJacket, size = "M", color = "Indigo", quantity = 2)
        advanceUntilIdle()
        val itemId = vm.uiState.value.items.single().id

        vm.removeItem(itemId)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.items.isEmpty())
        val removeEvent = events.last() as CartEvent.ShowSnackbar
        assertTrue(removeEvent.allowUndo)

        vm.undoLastRemove()
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals(2L, vm.uiState.value.items.single().quantity)
    }

    @Test
    fun selectionAndTotals_computeMultiVendorShippingCouponAndSavings() = runTest(testDispatcher) {
        val repo = FakeCartRepository()
        val vm = CartViewModel(repo, "user_1")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        advanceUntilIdle()

        vm.syncShippingRate(300.0)
        vm.addItem(denimJacket, size = "M", color = "Indigo", quantity = 1) // 4500 (orig 6000 -> 1500 savings)
        vm.addItem(runnerShoes, size = "42", color = "White", quantity = 1) // 3200
        advanceUntilIdle()

        // Subtotal = 7700 across 2 vendors -> shipping = 600
        var state = vm.uiState.value
        assertEquals(7700.0, state.subtotalPkr, 0.01)
        assertEquals(2, state.selectedVendorCount)
        assertEquals(600.0, state.shippingPkr, 0.01)
        assertEquals(1500.0, state.productSavingsPkr, 0.01)
        assertEquals(8300.0, state.grandTotalPkr, 0.01)

        // Apply SHOP20 (20% of 7700 = 1540 -> capped at 1500)
        vm.applyCoupon("shop20", listOf(couponShop20))
        advanceUntilIdle()
        state = vm.uiState.value
        assertNotNull(state.appliedCoupon)
        assertEquals(1500.0, state.discountPkr, 0.01)
        assertEquals(3000.0, state.totalSavingsPkr, 0.01)
        assertEquals(6800.0, state.grandTotalPkr, 0.01)

        // Deselect runnerShoes -> subtotal drops to 4500 (< 5000 min spend) -> coupon auto-invalidates
        val shoesId = state.items.first { it.productId == runnerShoes.id }.id
        vm.toggleItemSelected(shoesId)
        advanceUntilIdle()
        state = vm.uiState.value
        assertEquals(4500.0, state.subtotalPkr, 0.01)
        assertEquals(1, state.selectedVendorCount)
        assertEquals(300.0, state.shippingPkr, 0.01)
        assertNull(state.appliedCoupon)
        assertEquals(0.0, state.discountPkr, 0.01)
        assertEquals(4800.0, state.grandTotalPkr, 0.01)

        // Select all & then deselect all
        vm.toggleSelectAll()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.allSelected)

        vm.toggleSelectAll()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.allSelected)
        assertFalse(vm.uiState.value.canCheckout)

        // Clear cart
        vm.clearCart()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.items.isEmpty())
        assertEquals(0, vm.uiState.value.totalItemCount)
    }
}
