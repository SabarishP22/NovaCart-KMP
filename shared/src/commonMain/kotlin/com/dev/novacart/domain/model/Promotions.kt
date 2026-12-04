package com.dev.novacart.domain.model

/** How a coupon reduces the bag total. */
enum class CouponType { Percent, Flat, FreeDelivery }

/** A promo code with its rules. Values are in paise, except [value] for [CouponType.Percent]. */
data class Coupon(
    val code: String,
    val title: String,
    val description: String,
    val type: CouponType,
    val value: Long,
    val minSubtotal: Long = 0,
    val maxDiscount: Long? = null,
)

/** Where tapping a hero banner should take the shopper. */
sealed interface BannerTarget {
    /** Open a category listing. */
    data class CategoryTarget(val categoryId: String, val title: String) : BannerTarget

    /** Open a single product. */
    data class ProductTarget(val productId: String) : BannerTarget

    /** Open the full collection. */
    data object Collection : BannerTarget

    /** Open the offers screen. */
    data object Offers : BannerTarget
}

/** One slide of the home hero carousel. */
data class Banner(
    val id: String,
    val kicker: String,
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    val cta: String,
    val target: BannerTarget,
)

/** A time-boxed deal window. [endsAt] is epoch millis; the UI counts down to it. */
data class FlashSale(
    val title: String,
    val endsAt: Long,
    val productIds: List<String>,
)

/** An inbox message. [kind] is "order", "offer" or "edit". */
data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeLabel: String,
    val kind: String,
)
