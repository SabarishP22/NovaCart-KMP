package com.dev.novacart.domain.model

import kotlinx.serialization.Serializable

/** Sort orders a shopper can apply to any product list. */
@Serializable
enum class SortOption { Featured, Newest, PriceLow, PriceHigh, Rating, Discount }

/** A top-level shelf in the store, such as Clothing or Footwear. */
@Serializable
data class Category(
    val id: String,
    val name: String,
    val description: String,
    val imageUrl: String,
)

/** One purchasable combination of colour and size, with its own stock level. */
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

/** A customer review. Seeded reviews come from the catalog; new ones are written on device. */
@Serializable
data class ProductReview(
    val author: String,
    val rating: Int,
    val title: String,
    val body: String,
    val id: String = "",
    val productId: String = "",
    val createdAt: Long = 0,
    val verified: Boolean = true,
)

/** A product in the catalog. Money is stored in paise to avoid floating-point rounding. */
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
    /** True when at least one variant can still be bought. */
    val inStock: Boolean get() = variants.any { it.stock > 0 }

    /** Whole-number percentage saved against the compare-at price, or 0 when not on sale. */
    val discountPercent: Int
        get() = compareAtPrice?.takeIf { it > price }?.let { (((it - price) * 100) / it).toInt() } ?: 0

    /** Returns the variant with [id], or null when it does not belong to this product. */
    fun variant(id: String): ProductVariant? = variants.firstOrNull { it.id == id }

    /** Returns the final unit price for [variant], including any size or colour surcharge. */
    fun priceFor(variant: ProductVariant): Long = price + variant.priceDelta
}

/** Every filter and sort the listing, search results and filter sheet can express. */
data class CatalogQuery(
    val text: String = "",
    val categoryId: String? = null,
    val colors: Set<String> = emptySet(),
    val sizes: Set<String> = emptySet(),
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val minRating: Double? = null,
    val inStockOnly: Boolean = false,
    val onSaleOnly: Boolean = false,
    val sort: SortOption = SortOption.Featured,
) {
    /** Number of active filters, shown as a badge on the filter button. */
    val activeFilterCount: Int
        get() = colors.size + sizes.size +
            (if (minPrice != null || maxPrice != null) 1 else 0) +
            (if (minRating != null) 1 else 0) +
            (if (inStockOnly) 1 else 0) +
            (if (onSaleOnly) 1 else 0)
}

/** The colours and sizes that exist in a product list, used to build filter chips. */
data class CatalogFacets(
    val colors: List<String>,
    val sizes: List<String>,
)

/** Aggregate rating for the reviews panel: average, total and a 5→1 star histogram. */
data class RatingSummary(
    val average: Double,
    val count: Int,
    val distribution: Map<Int, Int>,
) {
    /** Share of reviews (0..1) that gave [stars] stars, used to animate the bars. */
    fun fraction(stars: Int): Float = if (count == 0) 0f else (distribution[stars] ?: 0).toFloat() / count
}
