package com.dev.novacart.feature.wishlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WishlistUi(val products: List<Product> = emptyList(), val notice: String? = null)

class WishlistViewModel(
    private val catalog: CatalogRepository,
    private val wishlist: WishlistRepository,
    private val cart: CartRepository,
) : ViewModel() {
    val state = combine(catalog.catalog, wishlist.productIds) { catalogState, ids ->
        WishlistUi(products = catalogState.products.filter { it.id in ids })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WishlistUi())

    fun toggle(id: String) { viewModelScope.launch { wishlist.toggle(id) } }

    fun add(product: Product, onMessage: (String) -> Unit) {
        val variant = product.variants.firstOrNull { it.stock > 0 }
        if (variant == null) {
            onMessage("This piece is sold out.")
            return
        }
        viewModelScope.launch {
            when (val result = cart.add(product.id, variant.id, 1)) {
                CartUpdate.Updated -> onMessage("Added ${product.name} to your bag.")
                is CartUpdate.InsufficientStock -> onMessage("Only ${result.available} left.")
                CartUpdate.Unavailable -> onMessage("This piece is sold out.")
            }
        }
    }
}

@Composable
fun WishlistScreen(
    onProduct: (String) -> Unit,
    onBrowse: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: WishlistViewModel,
) {
    val state by viewModel.state.collectAsState()
    if (state.products.isEmpty()) {
        EmptyState(
            "Nothing saved yet",
            "Tap the heart on a piece and it will wait for you here.",
            "Browse the edit",
            onBrowse,
        )
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(150.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
            verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "Saved",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = NovaSpace.lg, vertical = NovaSpace.md),
                )
            }
            items(state.products, key = { it.id }) { product ->
                ProductCard(product, wished = true, onClick = { onProduct(product.id) }, onWish = { viewModel.toggle(product.id) })
            }
        }
    }
}
