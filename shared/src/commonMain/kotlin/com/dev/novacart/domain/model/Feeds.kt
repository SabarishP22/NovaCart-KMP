package com.dev.novacart.domain.model

/*
 * Read models assembled by use cases. Each one is exactly what a screen needs,
 * so ViewModels only map them to UI state and never touch repositories directly.
 */

/** Everything on the home tab. */
data class HomeFeed(
    val loading: Boolean = true,
    val error: String? = null,
    val firstName: String = "",
    val banners: List<Banner> = emptyList(),
    val categories: List<Category> = emptyList(),
    val flashSale: FlashSale? = null,
    val flashProducts: List<Product> = emptyList(),
    val trending: List<Product> = emptyList(),
    val arrivals: List<Product> = emptyList(),
    val recentlyViewed: List<Product> = emptyList(),
    val essentials: List<Product> = emptyList(),
    val wishlist: Set<String> = emptySet(),
)

/** A filtered, sorted product list with the facets needed by the filter sheet. */
data class ProductListResult(
    val loading: Boolean = true,
    val error: String? = null,
    val products: List<Product> = emptyList(),
    val facets: CatalogFacets = CatalogFacets(emptyList(), emptyList()),
    val wishlist: Set<String> = emptySet(),
)

/** A product page: the product plus ratings, reviews and recommendations. */
data class ProductDetail(
    val product: Product,
    val wished: Boolean,
    val inBagQuantity: Int,
    val ratingSummary: RatingSummary,
    val reviews: List<ProductReview>,
    val related: List<Product>,
    val boughtTogether: List<Product>,
    val wishlist: Set<String>,
)

/** All checkout data for the review step, priced with the same calculator as the cart. */
data class CheckoutSummary(
    val draft: CheckoutDraft = CheckoutDraft(),
    val lines: List<ResolvedCartLine> = emptyList(),
    val quote: CartQuote = CartQuote(0, 0, 0, 0, null, null, false, false),
    val address: Address? = null,
    val delivery: DeliveryOption? = null,
    val payment: PaymentMethod? = null,
    val itemCount: Int = 0,
)

/** A coupon with eligibility against the current bag. */
data class CouponOffer(
    val coupon: Coupon,
    val eligible: Boolean,
    val shortfall: Long,
    val applied: Boolean,
)

/** An inbox notification with its read flag. */
data class NotificationItem(
    val notification: AppNotification,
    val read: Boolean,
)
