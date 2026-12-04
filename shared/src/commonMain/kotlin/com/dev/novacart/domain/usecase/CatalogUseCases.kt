package com.dev.novacart.domain.usecase

import com.dev.novacart.domain.logic.CatalogFilters
import com.dev.novacart.domain.logic.DeliveryEstimator
import com.dev.novacart.domain.logic.RatingMath
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.DeliveryEstimate
import com.dev.novacart.domain.model.HomeFeed
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductDetail
import com.dev.novacart.domain.model.ProductListResult
import com.dev.novacart.domain.repository.AccountRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogState
import com.dev.novacart.domain.repository.PromotionRepository
import com.dev.novacart.domain.repository.RecentlyViewedRepository
import com.dev.novacart.domain.repository.ReviewRepository
import com.dev.novacart.domain.repository.TimeSource
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Exposes the raw catalog state (loading, error, categories, products). */
class ObserveCatalogUseCase(private val catalog: CatalogRepository) {
    /** Returns the catalog as a hot state flow. */
    operator fun invoke(): StateFlow<CatalogState> = catalog.catalog
}

/** Reloads the catalog from its remote source. */
class RefreshCatalogUseCase(private val catalog: CatalogRepository) {
    /** Triggers a refresh; errors are surfaced through [CatalogState.error]. */
    suspend operator fun invoke() = catalog.refresh()
}

/** Builds the home feed: banners, flash deals, trending, arrivals and recently viewed. */
class ObserveHomeFeedUseCase(
    private val catalog: CatalogRepository,
    private val wishlist: WishlistRepository,
    private val recentlyViewed: RecentlyViewedRepository,
    private val account: AccountRepository,
    private val promotions: PromotionRepository,
    private val time: TimeSource,
) {
    /** Emits a fresh [HomeFeed] whenever the catalog, wishlist, history or profile change. */
    operator fun invoke(): Flow<HomeFeed> = combine(
        catalog.catalog,
        wishlist.productIds,
        recentlyViewed.productIds,
        account.profile,
    ) { state, saved, recentIds, profile ->
        val products = state.products
        val byId = products.associateBy { it.id }
        val sale = promotions.flashSale(time.now())
        HomeFeed(
            loading = state.loading && products.isEmpty(),
            error = state.error,
            firstName = profile?.takeIf { !it.guest }?.name?.substringBefore(' ').orEmpty(),
            banners = promotions.banners(),
            categories = state.categories,
            flashSale = sale,
            flashProducts = sale.productIds.mapNotNull { byId[it] },
            trending = products.sortedByDescending { it.rating * it.reviewCount }.take(6),
            arrivals = products.filter { it.isNew }.sortedBy { it.featuredRank },
            recentlyViewed = recentIds.mapNotNull { byId[it] }.take(10),
            essentials = products.sortedBy { it.featuredRank },
            wishlist = saved,
        )
    }
}

/** Applies a changing [CatalogQuery] to the catalog for listing and search-result screens. */
class ObserveProductListUseCase(
    private val catalog: CatalogRepository,
    private val wishlist: WishlistRepository,
) {
    /** Emits the filtered list each time the query, catalog or wishlist changes. */
    operator fun invoke(query: Flow<CatalogQuery>): Flow<ProductListResult> =
        combine(catalog.catalog, wishlist.productIds, query) { state, saved, current ->
            val scoped = state.products.filter { current.categoryId == null || it.categoryId == current.categoryId }
            ProductListResult(
                loading = state.loading && state.products.isEmpty(),
                error = state.error,
                products = CatalogFilters.apply(state.products, state.categories, current),
                facets = CatalogFilters.facets(scoped),
                wishlist = saved,
            )
        }
}

/** Type-ahead suggestions and trending searches for the search screen. */
class GetSearchSuggestionsUseCase(private val catalog: CatalogRepository) {
    /** Returns up to six products matching [text]. */
    operator fun invoke(text: String): List<Product> = CatalogFilters.suggestions(catalog.catalog.value.products, text)

    /** Returns the most common product tags as trending searches. */
    fun trending(): List<String> = CatalogFilters.trendingTags(catalog.catalog.value.products)
}

/** Builds the product page model, including rating summary, reviews and recommendations. */
class ObserveProductDetailUseCase(
    private val catalog: CatalogRepository,
    private val wishlist: WishlistRepository,
    private val reviews: ReviewRepository,
    private val cart: CartRepository,
) {
    /** Emits null while the catalog has no product with [productId]. */
    operator fun invoke(productId: String): Flow<ProductDetail?> = combine(
        catalog.catalog,
        wishlist.productIds,
        reviews.userReviews,
        cart.lines,
    ) { state, saved, userReviews, lines ->
        val product = state.products.firstOrNull { it.id == productId } ?: return@combine null
        val mine = userReviews.filter { it.productId == productId }.sortedByDescending { it.createdAt }
        val related = state.products.filter { it.categoryId == product.categoryId && it.id != productId }.take(8)
        val together = state.products
            .filter { it.categoryId != product.categoryId && it.inStock }
            .sortedBy { it.featuredRank }
            .take(2)
        ProductDetail(
            product = product,
            wished = productId in saved,
            inBagQuantity = lines.filter { it.productId == productId }.sumOf { it.quantity },
            ratingSummary = RatingMath.summary(product, mine),
            reviews = mine + product.reviews,
            related = related,
            boughtTogether = together,
            wishlist = saved,
        )
    }
}

/** Records that the shopper opened a product, feeding "Recently viewed". */
class TrackProductViewUseCase(private val recentlyViewed: RecentlyViewedRepository) {
    /** Moves [productId] to the front of the history. */
    suspend operator fun invoke(productId: String) = recentlyViewed.record(productId)
}

/** Recently viewed products, newest first. */
class ObserveRecentlyViewedUseCase(
    private val catalog: CatalogRepository,
    private val recentlyViewed: RecentlyViewedRepository,
) {
    /** Emits products in the order they were last opened. */
    operator fun invoke(): Flow<List<Product>> = combine(catalog.catalog, recentlyViewed.productIds) { state, ids ->
        val byId = state.products.associateBy { it.id }
        ids.mapNotNull { byId[it] }
    }

    /** Clears the history. */
    suspend fun clear() = recentlyViewed.clear()
}

/** PIN-code delivery estimate for the product page. */
class CheckDeliveryUseCase(private val time: TimeSource) {
    /** Returns when an order to [pin] would arrive, or why it can't be delivered. */
    operator fun invoke(pin: String): DeliveryEstimate = DeliveryEstimator.estimate(pin, time.now())
}

/** Looks up product images for the full-screen viewer. */
class GetProductUseCase(private val catalog: CatalogRepository) {
    /** Returns the product with [productId] from the loaded catalog. */
    operator fun invoke(productId: String): Product? = catalog.product(productId)

    /** Emits the product whenever the catalog changes. */
    fun observe(productId: String): Flow<Product?> = catalog.catalog.map { state -> state.products.firstOrNull { it.id == productId } }
}
