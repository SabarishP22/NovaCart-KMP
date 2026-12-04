package com.dev.novacart.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode { System, Light, Dark }

@Serializable
enum class SortOption { Featured, Newest, PriceLow, PriceHigh, Rating }

@Serializable
enum class OrderStatus { Confirmed, Packed, Shipped, OutForDelivery, Delivered }

@Serializable
enum class PaymentKind { SimulatedCard, SimulatedUpi, SimulatedCod }

@Serializable
data class Category(
    val id: String,
    val name: String,
    val description: String,
    val imageUrl: String,
)

@Serializable
data class ProductVariant(
    val id: String,
    val color: String,
    val colorHex: Long,
    val size: String,
    val sku: String,
    val stock: Int,
    val priceDelta: Long = 0,
)

@Serializable
data class ProductReview(
    val author: String,
    val rating: Int,
    val title: String,
    val body: String,
)

@Serializable
data class Product(
    val id: String,
    val name: String,
    val brand: String,
    val categoryId: String,
    val price: Long,
    val compareAtPrice: Long? = null,
    val description: String,
    val details: List<String>,
    val images: List<String>,
    val variants: List<ProductVariant>,
    val rating: Double,
    val reviewCount: Int,
    val reviews: List<ProductReview>,
    val tags: List<String>,
    val isNew: Boolean,
    val featuredRank: Int,
    val createdAt: Long,
) {
    val inStock: Boolean get() = variants.any { it.stock > 0 }
    fun variant(id: String): ProductVariant? = variants.firstOrNull { it.id == id }
    fun priceFor(variant: ProductVariant): Long = price + variant.priceDelta
}

@Serializable
data class PersistedCartLine(
    val lineId: String,
    val productId: String,
    val variantId: String,
    val quantity: Int,
)

data class ResolvedCartLine(
    val lineId: String,
    val product: Product,
    val variant: ProductVariant,
    val quantity: Int,
) {
    val unitPrice: Long get() = product.priceFor(variant)
    val lineTotal: Long get() = unitPrice * quantity
    val overStock: Boolean get() = quantity > variant.stock
}

@Serializable
data class Address(
    val id: String,
    val label: String,
    val fullName: String,
    val phone: String,
    val line1: String,
    val line2: String,
    val city: String,
    val state: String,
    val postalCode: String,
    val isDefault: Boolean,
)

@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val guest: Boolean,
)

@Serializable
data class UserPreferences(
    val theme: ThemeMode = ThemeMode.System,
    val notificationsEnabled: Boolean = true,
    val orderUpdates: Boolean = true,
    val offers: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val readNotificationIds: List<String> = emptyList(),
    val supportTickets: List<String> = emptyList(),
)

@Serializable
data class StoredAccount(
    val profile: UserProfile,
    val password: String,
)

data class DeliveryOption(
    val id: String,
    val name: String,
    val detail: String,
    val price: Long,
)

data class PaymentMethod(
    val id: String,
    val label: String,
    val detail: String,
    val kind: PaymentKind,
)

@Serializable
data class OrderItem(
    val productId: String,
    val variantId: String,
    val name: String,
    val variantLabel: String,
    val imageUrl: String,
    val unitPrice: Long,
    val quantity: Int,
)

@Serializable
data class Order(
    val id: String,
    val placedAt: Long,
    val status: OrderStatus,
    val items: List<OrderItem>,
    val subtotal: Long,
    val discount: Long,
    val delivery: Long,
    val total: Long,
    val addressSummary: String,
    val deliveryName: String,
    val paymentLabel: String,
    val paymentReference: String,
    val simulated: Boolean = true,
)

data class CatalogQuery(
    val text: String = "",
    val categoryId: String? = null,
    val colors: Set<String> = emptySet(),
    val sizes: Set<String> = emptySet(),
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val inStockOnly: Boolean = false,
    val sort: SortOption = SortOption.Featured,
)

data class CatalogFacets(
    val colors: List<String>,
    val sizes: List<String>,
)

data class CartQuote(
    val subtotal: Long,
    val discount: Long,
    val delivery: Long,
    val total: Long,
    val promoLabel: String?,
    val promoMessage: String?,
    val promoApplied: Boolean,
    val freeDelivery: Boolean,
)

data class CheckoutDraft(
    val addressId: String? = null,
    val deliveryId: String = "standard",
    val paymentId: String = "sim_card",
    val promoInput: String = "",
    val appliedPromo: String = "",
    val acknowledgeSimulated: Boolean = false,
)

data class AddressErrors(
    val fullName: String? = null,
    val phone: String? = null,
    val line1: String? = null,
    val city: String? = null,
    val state: String? = null,
    val postalCode: String? = null,
) {
    val valid: Boolean
        get() = listOf(fullName, phone, line1, city, state, postalCode).all { it == null }
}

data class TrackingStep(
    val status: OrderStatus,
    val label: String,
    val detail: String,
    val reached: Boolean,
)

data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val kind: String,
)

sealed interface CartUpdate {
    data object Updated : CartUpdate
    data class InsufficientStock(val available: Int) : CartUpdate
    data object Unavailable : CartUpdate
}

sealed interface AuthResult {
    data object Success : AuthResult
    data class Failure(val message: String) : AuthResult
}

sealed interface PlaceOrderResult {
    data class Success(val order: Order) : PlaceOrderResult
    data class Failure(val message: String) : PlaceOrderResult
}

data class PaymentRequest(
    val orderId: String,
    val amount: Long,
    val methodId: String,
)

sealed interface PaymentResult {
    data class SimulatedApproval(val reference: String) : PaymentResult
    data class Declined(val message: String) : PaymentResult
}
