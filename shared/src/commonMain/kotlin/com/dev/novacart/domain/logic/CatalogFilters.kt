package com.dev.novacart.domain.logic

import com.dev.novacart.domain.model.CatalogFacets
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.Category
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.SortOption

/** Search, filter, sort and suggestion rules for product lists. */
object CatalogFilters {
    /** Applies every part of [query] to [products] and returns the sorted result. */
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
            val ratingMatch = query.minRating?.let { product.rating >= it } ?: true
            val stockMatch = !query.inStockOnly || product.inStock
            val saleMatch = !query.onSaleOnly || product.discountPercent > 0
            categoryMatch && textMatch && colorMatch && sizeMatch && minMatch && maxMatch && ratingMatch && stockMatch && saleMatch
        }
        return sort(filtered, query.sort)
    }

    /** Sorts [products] by [sort]. Ties keep the featured order. */
    fun sort(products: List<Product>, sort: SortOption): List<Product> = when (sort) {
        SortOption.Featured -> products.sortedBy { it.featuredRank }
        SortOption.Newest -> products.sortedByDescending { it.createdAt }
        SortOption.PriceLow -> products.sortedBy { it.price }
        SortOption.PriceHigh -> products.sortedByDescending { it.price }
        SortOption.Rating -> products.sortedByDescending { it.rating }
        SortOption.Discount -> products.sortedByDescending { it.discountPercent }
    }

    /** Distinct colours and sizes across [products], for building filter chips. */
    fun facets(products: List<Product>): CatalogFacets {
        val colors = products.flatMap { product -> product.variants.map { it.color } }.distinct()
        val sizes = products.flatMap { product -> product.variants.map { it.size } }.distinct()
        return CatalogFacets(colors, sizes)
    }

    /** Type-ahead suggestions once the shopper has typed at least two characters. */
    fun suggestions(products: List<Product>, text: String, limit: Int = 6): List<Product> {
        val query = text.trim()
        if (query.length < 2) return emptyList()
        return products.filter { matchesText(it, "", query) }.take(limit)
    }

    /** Tags that appear most often across the catalog, used as "trending searches". */
    fun trendingTags(products: List<Product>, limit: Int = 8): List<String> =
        products.flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(limit)

    /** True when [text] appears in the name, brand, description, category, tags or colours. */
    private fun matchesText(product: Product, categoryName: String, text: String): Boolean {
        val haystack = buildList {
            add(product.name)
            add(product.brand)
            add(product.description)
            add(categoryName)
            addAll(product.tags)
            addAll(product.variants.map { it.color })
        }.joinToString(" ").lowercase()
        return text.lowercase().split(' ').filter { it.isNotBlank() }.all { haystack.contains(it) }
    }
}
