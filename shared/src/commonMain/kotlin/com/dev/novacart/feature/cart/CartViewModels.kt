package com.dev.novacart.feature.cart

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.domain.model.CartSummary
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ResolvedCartLine
import com.dev.novacart.domain.usecase.AddToCartUseCase
import com.dev.novacart.domain.usecase.ObserveCartUseCase
import com.dev.novacart.domain.usecase.ObserveWishlistProductsUseCase
import com.dev.novacart.domain.usecase.ObserveWishlistUseCase
import com.dev.novacart.domain.usecase.RemoveFromCartUseCase
import com.dev.novacart.domain.usecase.SaveForLaterUseCase
import com.dev.novacart.domain.usecase.ToggleWishlistUseCase
import com.dev.novacart.domain.usecase.UpdateCartQuantityUseCase
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Bag screen state. */
data class CartUiState(
    val loaded: Boolean = false,
    val summary: CartSummary = CartSummary(),
    val wishlist: Set<String> = emptySet(),
)

/** Bag logic: quantities, swipe-to-delete with undo, save for later. */
class CartViewModel(
    observeCart: ObserveCartUseCase,
    observeWishlist: ObserveWishlistUseCase,
    private val updateQuantity: UpdateCartQuantityUseCase,
    private val removeFromCart: RemoveFromCartUseCase,
    private val saveForLater: SaveForLaterUseCase,
    private val addToCart: AddToCartUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
) : NovaViewModel() {
    val state: StateFlow<CartUiState> = combine(observeCart(), observeWishlist()) { summary, saved ->
        CartUiState(loaded = true, summary = summary, wishlist = saved)
    }.stateInVm(CartUiState())

    /** Changes a line quantity, explaining stock limits. */
    fun setQuantity(line: ResolvedCartLine, quantity: Int) {
        viewModelScope.launch {
            when (val result = updateQuantity(line.lineId, quantity)) {
                CartUpdate.Updated -> Unit
                is CartUpdate.InsufficientStock -> showMessage("Only ${result.available} available in this size.")
                CartUpdate.Unavailable -> showMessage("That piece is no longer available.")
            }
        }
    }

    /** Removes a line and offers Undo, which re-adds the same variant and quantity. */
    fun remove(line: ResolvedCartLine) {
        viewModelScope.launch {
            removeFromCart(line.lineId)
            showMessage("${line.product.name} removed.", "Undo") {
                viewModelScope.launch { addToCart(line.product.id, line.variant.id, line.quantity) }
            }
        }
    }

    /** Moves a line to "Saved for later". */
    fun saveLater(line: ResolvedCartLine) {
        viewModelScope.launch {
            saveForLater(line.lineId)
            showMessage("Saved for later.")
        }
    }

    /** Moves a saved line back into the bag. */
    fun moveToBag(line: ResolvedCartLine) {
        viewModelScope.launch {
            when (saveForLater.moveToBag(line.lineId)) {
                CartUpdate.Updated -> showMessage("Moved to your bag.")
                else -> showMessage("That size is out of stock.")
            }
        }
    }

    /** Deletes a saved line. */
    fun removeSaved(line: ResolvedCartLine) {
        viewModelScope.launch { saveForLater.remove(line.lineId) }
    }

    /** Hearts or un-hearts a product. */
    fun toggleWish(productId: String) {
        viewModelScope.launch { toggleWishlist(productId) }
    }
}

/** Wishlist screen state. */
data class WishlistUiState(val loaded: Boolean = false, val products: List<Product> = emptyList())

/** Saved products with one-tap move to bag. */
class WishlistViewModel(
    observeProducts: ObserveWishlistProductsUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
    private val addToCart: AddToCartUseCase,
) : NovaViewModel() {
    val state: StateFlow<WishlistUiState> = observeProducts().map { products -> WishlistUiState(loaded = true, products = products) }.stateInVm(WishlistUiState())

    /** Removes a product and offers Undo. */
    fun remove(product: Product) {
        viewModelScope.launch {
            toggleWishlist(product.id)
            showMessage("Removed from wishlist.", "Undo") { viewModelScope.launch { toggleWishlist(product.id) } }
        }
    }

    /** Adds the first available variant to the bag and removes it from the wishlist. */
    fun moveToBag(product: Product) {
        viewModelScope.launch {
            when (val result = addToCart.quickAdd(product)) {
                CartUpdate.Updated -> {
                    toggleWishlist(product.id)
                    showMessage("${product.name} moved to your bag.")
                }
                is CartUpdate.InsufficientStock -> showMessage("Only ${result.available} left.")
                CartUpdate.Unavailable -> showMessage("This piece is sold out.")
            }
        }
    }
}
