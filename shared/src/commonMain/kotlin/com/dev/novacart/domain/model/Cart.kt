package com.dev.novacart.domain.model

import kotlinx.serialization.Serializable

/** A cart or saved-for-later row as stored on disk: identifiers only, no prices. */
@Serializable
data class PersistedCartLine(
    val lineId: String,
    val productId: String,
    val variantId: String,
    val quantity: Int,
)

/** A cart row joined with live catalog data so prices and stock are always current. */
data class ResolvedCartLine(
    val lineId: String,
    val product: Product,
    val variant: ProductVariant,
    val quantity: Int,
) {
    /** Price of one unit of this variant. */
    val unitPrice: Long get() = product.priceFor(variant)

    /** Unit price multiplied by quantity. */
    val lineTotal: Long get() = unitPrice * quantity

    /** True when the shopper holds more units than are currently in stock. */
    val overStock: Boolean get() = quantity > variant.stock

    /** How much the shopper saves on this line against the compare-at price. */
    val lineSavings: Long
        get() = product.compareAtPrice?.takeIf { it > product.price }?.let { (it - product.price) * quantity } ?: 0L
}

/** Outcome of any cart mutation, so the UI can explain exactly why a change was refused. */
sealed interface CartUpdate {
    /** The change was saved. */
    data object Updated : CartUpdate

    /** The change would exceed stock; [available] units remain. */
    data class InsufficientStock(val available: Int) : CartUpdate

    /** The product or variant no longer exists or is sold out. */
    data object Unavailable : CartUpdate
}

/** Price breakdown for a bag: shared by the cart screen and checkout so totals always agree. */
data class CartQuote(
    val subtotal: Long,
    val discount: Long,
    val delivery: Long,
    val total: Long,
    val promoLabel: String?,
    val promoMessage: String?,
    val promoApplied: Boolean,
    val freeDelivery: Boolean,
    val amountToFreeDelivery: Long = 0,
)

/** Everything the cart screen renders, produced by a single use case. */
data class CartSummary(
    val lines: List<ResolvedCartLine> = emptyList(),
    val savedForLater: List<ResolvedCartLine> = emptyList(),
    val quote: CartQuote = CartQuote(0, 0, 0, 0, null, null, false, false),
    val savings: Long = 0,
    val itemCount: Int = 0,
    val issues: List<String> = emptyList(),
)
