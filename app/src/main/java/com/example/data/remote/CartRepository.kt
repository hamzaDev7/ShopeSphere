package com.example.data.remote

import com.example.data.model.CartItem
import com.example.data.model.Product
import kotlinx.coroutines.flow.Flow

interface CartRepository {
    fun observeCart(uid: String): Flow<List<CartItem>>

    suspend fun addToCart(
        product: Product,
        selectedSize: String,
        selectedColor: String,
        quantity: Int = 1
    ): Result<Unit>

    suspend fun updateCartItemQuantity(itemId: String, newQuantity: Int): Result<Unit>

    suspend fun toggleCartItemSelected(itemId: String, selected: Boolean): Result<Unit>

    suspend fun setAllCartItemsSelected(itemIds: List<String>, selected: Boolean): Result<Unit>

    suspend fun removeCartItem(itemId: String): Result<Unit>

    suspend fun removeCartItems(itemIds: List<String>): Result<Unit>

    suspend fun restoreCartItem(item: CartItem): Result<Unit>
}
