package com.dev.novacart.domain.usecase

import com.dev.novacart.domain.logic.CartCalculator
import com.dev.novacart.domain.logic.DeliveryCatalog
import com.dev.novacart.domain.logic.resolveLines
import com.dev.novacart.domain.model.CartSummary
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Prices the bag with standard delivery and no coupon, plus the saved-for-later shelf. */
class ObserveCartUseCase(
    private val cart: CartRepository,
    private val catalog: CatalogRepository,
) {
    /** Emits a fully priced [CartSummary] whenever lines or catalog prices change. */
    operator fun invoke(): Flow<CartSummary> = combine(cart.lines, cart.savedForLater, catalog.catalog) { lines, saved, state ->
        val resolved = resolveLines(lines, state.products)
        val subtotal = CartCalculator.subtotal(resolved)
        CartSummary(
            lines = resolved,
            savedForLater = resolveLines(saved, state.products),
            quote = CartCalculator.quote(subtotal, DeliveryCatalog.byId("standard"), ""),
            savings = CartCalculator.savings(resolved),
            itemCount = resolved.sumOf { it.quantity },
            issues = CartCalculator.unavailable(resolved),
        )
    }
}

/** Total units in the bag, for the tab badge. */
class ObserveCartCountUseCase(private val cart: CartRepository) {
    /** Emits the number of units across every line. */
    operator fun invoke(): Flow<Int> = cart.lines.map { lines -> lines.sumOf { it.quantity } }

    /** Returns the current count synchronously, used as the initial value. */
    fun current(): Int = cart.lines.value.sumOf { it.quantity }
}

/** Adds a variant to the bag. */
class AddToCartUseCase(private val cart: CartRepository) {
    /** Adds [quantity] units and reports whether stock allowed it. */
    suspend operator fun invoke(productId: String, variantId: String, quantity: Int = 1): CartUpdate =
        cart.add(productId, variantId, quantity)

    /** Adds the first in-stock variant of [product], used by one-tap "Add to bag" buttons. */
    suspend fun quickAdd(product: Product): CartUpdate {
        val variant = product.variants.firstOrNull { it.stock > 0 } ?: return CartUpdate.Unavailable
        return cart.add(product.id, variant.id, 1)
    }
}

/** Changes a line quantity. */
class UpdateCartQuantityUseCase(private val cart: CartRepository) {
    /** Sets [quantity] on [lineId]; zero removes it. */
    suspend operator fun invoke(lineId: String, quantity: Int): CartUpdate = cart.setQuantity(lineId, quantity)
}

/** Removes a line, used by swipe-to-delete. Returns the removed quantity so the UI can offer Undo. */
class RemoveFromCartUseCase(private val cart: CartRepository) {
    /** Removes [lineId] from the bag. */
    suspend operator fun invoke(lineId: String) = cart.remove(lineId)
}

/** Moves lines between the bag and the saved-for-later shelf. */
class SaveForLaterUseCase(private val cart: CartRepository) {
    /** Moves a bag line to the shelf. */
    suspend operator fun invoke(lineId: String) = cart.saveForLater(lineId)

    /** Moves a shelf line back into the bag. */
    suspend fun moveToBag(lineId: String): CartUpdate = cart.moveToCart(lineId)

    /** Deletes a line from the shelf. */
    suspend fun remove(lineId: String) = cart.removeSaved(lineId)
}

/** Wishlist membership. */
class ObserveWishlistUseCase(private val wishlist: WishlistRepository) {
    /** Emits the saved product ids. */
    operator fun invoke(): StateFlow<Set<String>> = wishlist.productIds
}

/** Saved products resolved against the catalog. */
class ObserveWishlistProductsUseCase(
    private val wishlist: WishlistRepository,
    private val catalog: CatalogRepository,
) {
    /** Emits wishlisted products in catalog order. */
    operator fun invoke(): Flow<List<Product>> = combine(catalog.catalog, wishlist.productIds) { state, ids ->
        state.products.filter { it.id in ids }
    }
}

/** Hearts or un-hearts a product. */
class ToggleWishlistUseCase(private val wishlist: WishlistRepository) {
    /** Toggles [productId]. */
    suspend operator fun invoke(productId: String) = wishlist.toggle(productId)
}
