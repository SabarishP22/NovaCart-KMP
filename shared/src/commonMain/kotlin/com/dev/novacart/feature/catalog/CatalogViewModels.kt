package com.dev.novacart.feature.catalog

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.Category
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductListResult
import com.dev.novacart.domain.model.SortOption
import com.dev.novacart.domain.usecase.AddToCartUseCase
import com.dev.novacart.domain.usecase.GetSearchSuggestionsUseCase
import com.dev.novacart.domain.usecase.ObserveCatalogUseCase
import com.dev.novacart.domain.usecase.ObserveProductListUseCase
import com.dev.novacart.domain.usecase.ObserveRecentlyViewedUseCase
import com.dev.novacart.domain.usecase.ObserveWishlistUseCase
import com.dev.novacart.domain.usecase.PreferencesUseCase
import com.dev.novacart.domain.usecase.RefreshCatalogUseCase
import com.dev.novacart.domain.usecase.ToggleWishlistUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Categories tab state, with a product count per category. */
data class CategoriesUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val categories: List<Category> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
)

/** Lists categories. */
class CategoriesViewModel(
    observeCatalog: ObserveCatalogUseCase,
    private val refreshCatalog: RefreshCatalogUseCase,
) : NovaViewModel() {
    val state: StateFlow<CategoriesUiState> = observeCatalog().map { catalog ->
        CategoriesUiState(
            loading = catalog.loading && catalog.categories.isEmpty(),
            error = catalog.error,
            categories = catalog.categories,
            counts = catalog.products.groupingBy { it.categoryId }.eachCount(),
        )
    }.stateInVm(CategoriesUiState())

    /** Retries a failed load. */
    fun retry() {
        viewModelScope.launch { refreshCatalog() }
    }
}

/** How the listing lays out products. */
enum class ListingLayout { Grid, List }

/** Listing / search-results state. */
data class ListingUiState(
    val title: String = "",
    val result: ProductListResult = ProductListResult(),
    val query: CatalogQuery = CatalogQuery(),
    val layout: ListingLayout = ListingLayout.Grid,
)

/**
 * A filterable, sortable product list. Used for categories, "view all", sale
 * and (via [SearchResultsViewModel]) search results.
 */
open class ListingViewModel(
    categoryId: String,
    private val title: String,
    onSale: Boolean,
    initialText: String,
    observeList: ObserveProductListUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
    private val addToCart: AddToCartUseCase,
    private val refreshCatalog: RefreshCatalogUseCase,
) : NovaViewModel() {
    private val query = MutableStateFlow(
        CatalogQuery(
            text = initialText,
            categoryId = categoryId.ifBlank { null },
            onSaleOnly = onSale,
            sort = if (onSale) SortOption.Discount else SortOption.Featured,
        ),
    )
    private val layout = MutableStateFlow(ListingLayout.Grid)

    val state: StateFlow<ListingUiState> = combine(observeList(query), query, layout) { result, current, mode ->
        ListingUiState(title = title, result = result, query = current, layout = mode)
    }.stateInVm(ListingUiState(title = title))

    /** Changes the sort order. */
    fun setSort(sort: SortOption) = query.update { it.copy(sort = sort) }

    /** Adds or removes a colour filter. */
    fun toggleColor(color: String) = query.update { it.copy(colors = it.colors.toggle(color)) }

    /** Adds or removes a size filter. */
    fun toggleSize(size: String) = query.update { it.copy(sizes = it.sizes.toggle(size)) }

    /** Sets the price band (null means unbounded). */
    fun setBand(min: Long?, max: Long?) = query.update { it.copy(minPrice = min, maxPrice = max) }

    /** Sets a minimum star rating, or clears it with null. */
    fun setMinRating(value: Double?) = query.update { it.copy(minRating = value) }

    /** Toggles the in-stock filter. */
    fun setInStock(value: Boolean) = query.update { it.copy(inStockOnly = value) }

    /** Toggles the on-sale filter. */
    fun setOnSale(value: Boolean) = query.update { it.copy(onSaleOnly = value) }

    /** Clears every filter but keeps the category and search text. */
    fun reset() = query.update { CatalogQuery(categoryId = it.categoryId, text = it.text) }

    /** Switches between grid and list layouts. */
    fun toggleLayout() = layout.update { if (it == ListingLayout.Grid) ListingLayout.List else ListingLayout.Grid }

    /** Hearts or un-hearts a product. */
    fun toggleWish(id: String) {
        viewModelScope.launch { toggleWishlist(id) }
    }

    /** Adds the first in-stock variant to the bag. */
    fun quickAdd(product: Product) {
        viewModelScope.launch {
            when (val result = addToCart.quickAdd(product)) {
                CartUpdate.Updated -> showMessage("${product.name} added to your bag.")
                is CartUpdate.InsufficientStock -> showMessage("Only ${result.available} left.")
                CartUpdate.Unavailable -> showMessage("This piece is sold out.")
            }
        }
    }

    /** Retries a failed load. */
    fun retry() {
        viewModelScope.launch { refreshCatalog() }
    }

    /** Returns a copy of this set with [value] added or removed. */
    private fun Set<String>.toggle(value: String) = if (value in this) this - value else this + value
}

/** Search results are a listing pre-filled with the query; the query is also saved to recent searches. */
class SearchResultsViewModel(
    query: String,
    observeList: ObserveProductListUseCase,
    toggleWishlist: ToggleWishlistUseCase,
    addToCart: AddToCartUseCase,
    refreshCatalog: RefreshCatalogUseCase,
    preferences: PreferencesUseCase,
) : ListingViewModel("", "“$query”", false, query, observeList, toggleWishlist, addToCart, refreshCatalog) {
    init {
        viewModelScope.launch { preferences.addRecentSearch(query) }
    }
}

/** Search screen state. */
data class SearchUiState(
    val text: String = "",
    val recent: List<String> = emptyList(),
    val trending: List<String> = emptyList(),
    val suggestions: List<Product> = emptyList(),
)

/** Type-ahead search with recent and trending terms. */
class SearchViewModel(
    private val suggestions: GetSearchSuggestionsUseCase,
    private val preferences: PreferencesUseCase,
    observeCatalog: ObserveCatalogUseCase,
) : NovaViewModel() {
    private val text = MutableStateFlow("")

    val state: StateFlow<SearchUiState> = combine(text, preferences(), observeCatalog()) { query, prefs, _ ->
        SearchUiState(
            text = query,
            recent = prefs.recentSearches,
            trending = suggestions.trending(),
            suggestions = suggestions(query),
        )
    }.stateInVm(SearchUiState())

    /** Updates the search text. */
    fun onText(value: String) {
        text.value = value
    }

    /** Submits the current text when it isn't blank. */
    fun submit(onResult: (String) -> Unit) {
        val query = text.value.trim()
        if (query.isNotBlank()) onResult(query)
    }

    /** Clears recent searches. */
    fun clearRecent() {
        viewModelScope.launch { preferences.clearRecentSearches() }
    }
}

/** Recently viewed screen state. */
data class RecentlyViewedUiState(val products: List<Product> = emptyList(), val wishlist: Set<String> = emptySet())

/** Shows and clears browsing history. */
class RecentlyViewedViewModel(
    private val recentlyViewed: ObserveRecentlyViewedUseCase,
    wishlist: ObserveWishlistUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
) : NovaViewModel() {
    val state: StateFlow<RecentlyViewedUiState> = combine(recentlyViewed(), wishlist()) { products, saved ->
        RecentlyViewedUiState(products, saved)
    }.stateInVm(RecentlyViewedUiState())

    /** Clears the history. */
    fun clear() {
        viewModelScope.launch { recentlyViewed.clear() }
    }

    /** Hearts or un-hearts a product. */
    fun toggleWish(id: String) {
        viewModelScope.launch { toggleWishlist(id) }
    }
}
