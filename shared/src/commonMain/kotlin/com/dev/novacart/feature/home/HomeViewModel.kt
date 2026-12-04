package com.dev.novacart.feature.home

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.core.util.greetingForNow
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.HomeFeed
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.usecase.AddToCartUseCase
import com.dev.novacart.domain.usecase.NotificationsUseCase
import com.dev.novacart.domain.usecase.ObserveHomeFeedUseCase
import com.dev.novacart.domain.usecase.RefreshCatalogUseCase
import com.dev.novacart.domain.usecase.ToggleWishlistUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** Home tab state: the feed plus greeting, unread badge and pull-to-refresh flag. */
data class HomeUiState(
    val feed: HomeFeed = HomeFeed(),
    val greeting: String = "Welcome",
    val unread: Int = 0,
    val refreshing: Boolean = false,
)

/** Presents the home feed and handles hearts, quick-add and refresh. */
class HomeViewModel(
    observeFeed: ObserveHomeFeedUseCase,
    notifications: NotificationsUseCase,
    private val refreshCatalog: RefreshCatalogUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
    private val addToCart: AddToCartUseCase,
) : NovaViewModel() {
    private val refreshing = MutableStateFlow(false)

    val state: StateFlow<HomeUiState> = combine(observeFeed(), notifications.unreadCount(), refreshing) { feed, unread, busy ->
        HomeUiState(feed = feed, greeting = greetingForNow(), unread = unread, refreshing = busy)
    }.stateInVm(HomeUiState())

    init {
        viewModelScope.launch { refreshCatalog() }
    }

    /** Pull-to-refresh: reloads the catalog and keeps the spinner up until it finishes. */
    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            refreshCatalog()
            refreshing.value = false
        }
    }

    /** Hearts or un-hearts a product. */
    fun toggleWish(productId: String) {
        viewModelScope.launch { toggleWishlist(productId) }
    }

    /** Adds the first in-stock variant of [product] to the bag and confirms with a snackbar. */
    fun quickAdd(product: Product) {
        viewModelScope.launch {
            when (val result = addToCart.quickAdd(product)) {
                CartUpdate.Updated -> showMessage("${product.name} added to your bag.")
                is CartUpdate.InsufficientStock -> showMessage("Only ${result.available} left.")
                CartUpdate.Unavailable -> showMessage("This piece is sold out.")
            }
        }
    }
}
