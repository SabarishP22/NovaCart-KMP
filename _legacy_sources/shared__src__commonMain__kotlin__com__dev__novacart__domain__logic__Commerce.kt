package com.dev.novacart.domain.logic

import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AddressErrors
import com.dev.novacart.domain.model.CartQuote
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.CatalogFacets
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.Category
import com.dev.novacart.domain.model.DeliveryOption
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.PaymentKind
import com.dev.novacart.domain.model.PaymentMethod
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ResolvedCartLine
import com.dev.novacart.domain.model.SortOption
import com.dev.novacart.domain.model.TrackingStep

object CommercePolicy {
    const val FREE_DELIVERY_THRESHOLD: Long = 500_000L
    const val WELCOME_MINIMUM: Long = 200_000L
    const val WELCOME_OFF: Long = 50_000L
    const val DEMO_EMAIL: String = "avery@novacart.app"
    const val DEMO_PASSWORD: String = "studio"
}

object DeliveryCatalog {
    val all: List<DeliveryOption> = listOf(
        DeliveryOption("standard", "Standard", "Arrives in 4–6 days", 14_900L),
        DeliveryOption("express", "Express", "Arrives in 2–3 days", 24_900L),
        DeliveryOption("overnight", "Overnight", "Arrives tomorrow", 39_900L),
    )

    fun byId(id: String): DeliveryOption = all.firstOrNull { it.id == id } ?: all.first()
}

object PaymentCatalog {
    val all: List<PaymentMethod> = listOf(
        PaymentMethod("sim_card", "Demo card", "Simulated ···· 4242", PaymentKind.SimulatedCard),
        PaymentMethod("sim_upi", "Demo UPI", "Simulated · avery@novacart", PaymentKind.SimulatedUpi),
        PaymentMethod("sim_cod", "Pay on delivery", "Simulated cash collection", PaymentKind.SimulatedCod),
    )

    fun byId(id: String): PaymentMethod = all.firstOrNull { it.id == id } ?: all.first()
}

object CartBook {
    fun lineId(productId: String, variantId: String): String = "$productId:$variantId"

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
        if (next > stock) return lines to CartUpdate.InsufficientStock(stock)
        val updated = if (current == 0) {
            lines + PersistedCartLine(id, productId, variantId, next)
        } else {
            lines.map { if (it.lineId == id) it.copy(quantity = next) else it }
        }
        return updated to CartUpdate.Updated
    }

    fun setQuantity(
        lines: List<PersistedCartLine>,
        lineId: String,
        quantity: Int,
        stock: Int,
    ): Pair<List<PersistedCartLine>, CartUpdate> {
        val current = lines.firstOrNull { it.lineId == lineId } ?: return lines to CartUpdate.Unavailable
        if (quantity <= 0) return lines.filterNot { it.lineId == lineId } to CartUpdate.Updated
        if (quantity > stock) return lines to CartUpdate.InsufficientStock(stock)
        return lines.map { if (it.lineId == current.lineId) it.copy(quantity = quantity) else it } to CartUpdate.Updated
    }
}

object WishlistBook {
    fun toggle(ids: Set<String>, productId: String): Set<String> =
        if (productId in ids) ids - productId else ids + productId
}

object CatalogFilters {
    fun apply(
        products: List<Product>,
        categories: List<Category>,
        query: CatalogQuery,
    ): List<Product> {
        val text = query.text.trim()
        val categoryName = categories.firstOrNull { it.id == query.categoryId }?.name.orEmpty()
        val filtered = products.filter { product ->
            val categoryMatch = query.categoryId.isNullOrBlank() || product.categoryId == query.categoryId
            val textMatch = text.isBlank() || matchesText(product, categoryName, text)
            val colorMatch = query.colors.isEmpty() || product.variants.any { it.color in query.colors }
            val sizeMatch = query.sizes.isEmpty() || product.variants.any { it.size in query.sizes }
            val minMatch = query.minPrice?.let { product.price >= it } ?: true
            val maxMatch = query.maxPrice?.let { product.price <= it } ?: true
            val stockMatch = !query.inStockOnly || product.inStock
            categoryMatch && textMatch && colorMatch && sizeMatch && minMatch && maxMatch && stockMatch
        }
        return when (query.sort) {
            SortOption.Featured -> filtered.sortedBy { it.featuredRank }
            SortOption.Newest -> filtered.sortedByDescending { it.createdAt }
            SortOption.PriceLow -> filtered.sortedBy { it.price }
            SortOption.PriceHigh -> filtered.sortedByDescending { it.price }
            SortOption.Rating -> filtered.sortedByDescending { it.rating }
        }
    }

    fun facets(products: List<Product>): CatalogFacets {
        val colors = products.flatMap { product -> product.variants.map { it.color } }.distinct()
        val sizes = products.flatMap { product -> product.variants.map { it.size } }.distinct()
        return CatalogFacets(colors, sizes)
    }

    fun suggestions(products: List<Product>, text: String, limit: Int = 6): List<Product> {
        val query = text.trim()
        if (query.length < 2) return emptyList()
        return products.filter { matchesText(it, "", query) }.take(limit)
    }

    private fun matchesText(product: Product, categoryName: String, text: String): Boolean {
        val haystack = buildList {
            add(product.name)
            add(product.brand)
            add(product.description)
            add(categoryName)
            addAll(product.tags)
            addAll(product.variants.map { it.color })
        }.joinToString(" ").lowercase()
        return haystack.contains(text.lowercase())
    }
}

object CartCalculator {
    fun subtotal(lines: List<ResolvedCartLine>): Long = lines.sumOf { it.lineTotal }

    fun quote(subtotal: Long, delivery: DeliveryOption, promoCode: String): CartQuote {
        val code = promoCode.trim().uppercase()
        val discount: Long
        val label: String?
        val message: String?
        val applied: Boolean
        when (code) {
            "" -> {
                discount = 0
                label = null
                message = null
                applied = false
            }
            "NOVA10" -> {
                discount = subtotal / 10
                label = "NOVA10 · 10% off"
                message = null
                applied = true
            }
            "WELCOME" -> {
                if (subtotal >= CommercePolicy.WELCOME_MINIMUM) {
                    discount = CommercePolicy.WELCOME_OFF
                    label = "WELCOME · ₹500 off"
                    message = null
                    applied = true
                } else {
                    discount = 0
                    label = null
                    message = "WELCOME needs a ₹2,000 subtotal."
                    applied = false
                }
            }
            else -> {
                discount = 0
                label = null
                message = "That code isn’t active."
                applied = false
            }
        }
        val discounted = (subtotal - discount).coerceAtLeast(0)
        val free = delivery.id == "standard" && discounted >= CommercePolicy.FREE_DELIVERY_THRESHOLD
        val deliveryCharge = if (free || subtotal == 0L) 0L else delivery.price
        return CartQuote(
            subtotal = subtotal,
            discount = discount,
            delivery = deliveryCharge,
            total = discounted + deliveryCharge,
            promoLabel = label,
            promoMessage = message,
            promoApplied = applied,
            freeDelivery = free,
        )
    }

    fun unavailable(lines: List<ResolvedCartLine>): List<String> =
        lines.filter { it.overStock || it.variant.stock <= 0 }.map { line ->
            "${line.product.name} · ${line.variant.color} / ${line.variant.size} has ${line.variant.stock} in stock."
        }
}

object CheckoutValidator {
    fun validateAddress(address: Address): AddressErrors {
        val phone = address.phone.filter { it.isDigit() }
        val pin = address.postalCode.filter { it.isDigit() }
        return AddressErrors(
            fullName = if (address.fullName.trim().length < 2) "Enter the recipient’s name." else null,
            phone = if (phone.length != 10) "Enter a 10-digit mobile number." else null,
            line1 = if (address.line1.trim().length < 4) "Enter a street address." else null,
            city = if (address.city.trim().length < 2) "Enter a city." else null,
            state = if (address.state.trim().length < 2) "Enter a state." else null,
            postalCode = if (pin.length != 6) "Enter a 6-digit PIN code." else null,
        )
    }

    fun validateEmail(email: String): String? {
        val value = email.trim()
        val valid = value.contains('@') && value.substringAfter('@').contains('.') && !value.contains(' ')
        return if (valid) null else "Enter a valid email address."
    }

    fun validatePassword(password: String): String? =
        if (password.length < 8) "Use at least 8 characters." else null

    fun validateName(name: String): String? =
        if (name.trim().length < 2) "Enter your name." else null

    fun checkoutReady(
        hasItems: Boolean,
        address: Address?,
        acknowledged: Boolean,
        stockIssues: List<String>,
    ): String? = when {
        !hasItems -> "Your bag is empty."
        address == null -> "Choose a delivery address."
        !validateAddress(address).valid -> "Update the delivery address before continuing."
        stockIssues.isNotEmpty() -> stockIssues.first()
        !acknowledged -> "Confirm that this payment is simulated."
        else -> null
    }
}

object OrderTracking {
    private val stages = listOf(
        OrderStatus.Confirmed to ("Confirmed" to "We’ve received your order."),
        OrderStatus.Packed to ("Packed" to "The pieces are being prepared."),
        OrderStatus.Shipped to ("Shipped" to "Handed to the delivery partner."),
        OrderStatus.OutForDelivery to ("Out for delivery" to "On the way to your address."),
        OrderStatus.Delivered to ("Delivered" to "Signed for and complete."),
    )

    fun timeline(order: Order): List<TrackingStep> {
        val current = stages.indexOfFirst { it.first == order.status }.coerceAtLeast(0)
        return stages.mapIndexed { index, (status, copy) ->
            TrackingStep(
                status = status,
                label = copy.first,
                detail = copy.second,
                reached = index <= current,
            )
        }
    }
}

fun resolveLines(lines: List<PersistedCartLine>, products: List<Product>): List<ResolvedCartLine> =
    lines.mapNotNull { line ->
        val product = products.firstOrNull { it.id == line.productId } ?: return@mapNotNull null
        val variant = product.variant(line.variantId) ?: return@mapNotNull null
        ResolvedCartLine(line.lineId, product, variant, line.quantity)
    }
