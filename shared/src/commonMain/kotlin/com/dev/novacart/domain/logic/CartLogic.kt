package com.dev.novacart.domain.logic

import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.CartQuote
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Coupon
import com.dev.novacart.domain.model.CouponType
import com.dev.novacart.domain.model.DeliveryOption
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ResolvedCartLine

/** Pure, side-effect free cart mutations. Repositories call these and persist the result. */
object CartBook {
    /** Stable id for a product + variant pair, so adding the same variant twice merges lines. */
    fun lineId(productId: String, variantId: String): String = "$productId:$variantId"

    /** Adds [quantity] units, merging with an existing line and refusing anything over [stock]. */
    fun add(
        lines: List<PersistedCartLine>,
        productId: String,
        variantId: String,
        quantity: Int,
        stock: Int,
    ): Pair<List<PersistedCartLine>, CartUpdate> {
        if (quantity <= 0 || stock <= 0) return lines to CartUpdate.Unavailable
        val id = lineId(productId, variantId)
        val current = lines.firstOrNull { it.lineId == id }?.quantity ?: 0
        val next = current + quantity
        val ceiling = minOf(stock, CommercePolicy.MAX_QUANTITY_PER_LINE)
        if (next > ceiling) return lines to CartUpdate.InsufficientStock(ceiling)
        val updated = if (current == 0) {
            lines + PersistedCartLine(id, productId, variantId, next)
        } else {
            lines.map { if (it.lineId == id) it.copy(quantity = next) else it }
        }
        return updated to CartUpdate.Updated
    }

    /** Sets an exact quantity. Zero or below removes the line. */
    fun setQuantity(
        lines: List<PersistedCartLine>,
        lineId: String,
        quantity: Int,
        stock: Int,
    ): Pair<List<PersistedCartLine>, CartUpdate> {
        val current = lines.firstOrNull { it.lineId == lineId } ?: return lines to CartUpdate.Unavailable
        if (quantity <= 0) return lines.filterNot { it.lineId == lineId } to CartUpdate.Updated
        val ceiling = minOf(stock, CommercePolicy.MAX_QUANTITY_PER_LINE)
        if (quantity > ceiling) return lines to CartUpdate.InsufficientStock(ceiling)
        return lines.map { if (it.lineId == current.lineId) it.copy(quantity = quantity) else it } to CartUpdate.Updated
    }
}

/** Pure wishlist rules. */
object WishlistBook {
    /** Adds [productId] when absent and removes it when present. */
    fun toggle(ids: Set<String>, productId: String): Set<String> =
        if (productId in ids) ids - productId else ids + productId
}

/** Prices a bag. Cart and checkout both call [quote], so the numbers can never drift apart. */
object CartCalculator {
    /** Sum of every line total. */
    fun subtotal(lines: List<ResolvedCartLine>): Long = lines.sumOf { it.lineTotal }

    /** Total saved against compare-at prices across the bag. */
    fun savings(lines: List<ResolvedCartLine>): Long = lines.sumOf { it.lineSavings }

    /**
     * Builds the full price breakdown for [subtotal] with the chosen [delivery] and [promoCode].
     * Unknown or ineligible codes produce a [CartQuote.promoMessage] instead of a discount.
     */
    fun quote(
        subtotal: Long,
        delivery: DeliveryOption,
        promoCode: String,
        coupons: List<Coupon> = CouponBook.all,
    ): CartQuote {
        val code = promoCode.trim().uppercase()
        val coupon = if (code.isEmpty()) null else CouponBook.find(code, coupons)
        var discount = 0L
        var label: String? = null
        var message: String? = null
        var applied = false
        var waiveDelivery = false
        when {
            code.isEmpty() -> Unit
            coupon == null -> message = "That code isn’t active."
            subtotal < coupon.minSubtotal -> message = "${coupon.code} needs a ${formatRupees(coupon.minSubtotal)} subtotal."
            else -> {
                applied = true
                label = "${coupon.code} · ${coupon.title}"
                when (coupon.type) {
                    CouponType.Percent -> {
                        val raw = subtotal * coupon.value / 100
                        discount = coupon.maxDiscount?.let { minOf(raw, it) } ?: raw
                    }
                    CouponType.Flat -> discount = minOf(coupon.value, subtotal)
                    CouponType.FreeDelivery -> waiveDelivery = true
                }
            }
        }
        val discounted = (subtotal - discount).coerceAtLeast(0)
        val thresholdMet = delivery.id == "standard" && discounted >= CommercePolicy.FREE_DELIVERY_THRESHOLD
        val free = thresholdMet || waiveDelivery
        val deliveryCharge = if (free || subtotal == 0L) 0L else delivery.price
        val toFree = if (delivery.id == "standard" && !free && subtotal > 0) {
            CommercePolicy.FREE_DELIVERY_THRESHOLD - discounted
        } else {
            0L
        }
        return CartQuote(
            subtotal = subtotal,
            discount = discount,
            delivery = deliveryCharge,
            total = discounted + deliveryCharge,
            promoLabel = label,
            promoMessage = message,
            promoApplied = applied,
            freeDelivery = free,
            amountToFreeDelivery = toFree,
        )
    }

    /** Human-readable problems that block checkout, such as a line exceeding stock. */
    fun unavailable(lines: List<ResolvedCartLine>): List<String> =
        lines.filter { it.overStock || it.variant.stock <= 0 }.map { line ->
            "${line.product.name} · ${line.variant.color} / ${line.variant.size} has ${line.variant.stock} in stock."
        }
}

/** Joins stored cart rows with catalog products, silently dropping rows whose product vanished. */
fun resolveLines(lines: List<PersistedCartLine>, products: List<Product>): List<ResolvedCartLine> =
    lines.mapNotNull { line ->
        val product = products.firstOrNull { it.id == line.productId } ?: return@mapNotNull null
        val variant = product.variant(line.variantId) ?: return@mapNotNull null
        ResolvedCartLine(line.lineId, product, variant, line.quantity)
    }
