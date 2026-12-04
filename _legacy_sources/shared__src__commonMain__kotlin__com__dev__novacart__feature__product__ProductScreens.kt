package com.dev.novacart.feature.product

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.HeartButton
import com.dev.novacart.core.designsystem.NovaBackButton
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.designsystem.sharedChrome
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.PriceLabel
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.QuantitySelector
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductVariant
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProductUi(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val product: Product? = null,
    val wished: Boolean = false,
    val color: String? = null,
    val size: String? = null,
    val quantity: Int = 1,
    val related: List<Product> = emptyList(),
    val wishlist: Set<String> = emptySet(),
    val message: String? = null,
    val added: Boolean = false,
)

class ProductViewModel(
    private val productId: String,
    private val catalog: CatalogRepository,
    private val wishlist: WishlistRepository,
    private val cart: CartRepository,
) : ViewModel() {
    private data class Selection(
        val color: String? = null,
        val size: String? = null,
        val quantity: Int = 1,
        val message: String? = null,
        val added: Boolean = false,
    )

    private val selection = MutableStateFlow(Selection())

    val state = combine(catalog.catalog, wishlist.productIds, selection) { catalogState, saved, current ->
        val product = catalogState.products.firstOrNull { it.id == productId }
        val selectedColor = current.color ?: product?.variants?.firstOrNull { it.stock > 0 }?.color
        val sizesForColor = product?.variants?.filter { it.color == selectedColor }.orEmpty()
        val selectedSize = current.size?.takeIf { size -> sizesForColor.any { it.size == size } }
            ?: sizesForColor.firstOrNull { it.stock > 0 }?.size
        ProductUi(
            loading = catalogState.loading && product == null,
            missing = !catalogState.loading && product == null,
            product = product,
            wished = productId in saved,
            color = selectedColor,
            size = selectedSize,
            quantity = current.quantity,
            related = catalogState.products.filter { it.categoryId == product?.categoryId && it.id != productId }.take(6),
            wishlist = saved,
            message = current.message,
            added = current.added,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductUi())

    fun selectColor(value: String) {
        selection.value = selection.value.copy(color = value, size = null, quantity = 1)
    }

    fun selectSize(value: String) {
        selection.value = selection.value.copy(size = value, quantity = 1)
    }

    fun setQuantity(value: Int) {
        val stock = selectedVariant()?.stock ?: 1
        selection.value = selection.value.copy(quantity = value.coerceIn(1, stock.coerceAtLeast(1)))
    }

    fun toggleWish() {
        viewModelScope.launch { wishlist.toggle(productId) }
    }

    fun toggleRelated(id: String) {
        viewModelScope.launch { wishlist.toggle(id) }
    }

    fun clearMessage() {
        selection.value = selection.value.copy(message = null)
    }

    fun addToBag() {
        val variant = selectedVariant()
        if (variant == null || variant.stock <= 0) {
            selection.value = selection.value.copy(message = "Choose an available size.")
            return
        }
        viewModelScope.launch {
            when (val result = cart.add(productId, variant.id, selection.value.quantity)) {
                CartUpdate.Updated -> {
                    selection.value = selection.value.copy(added = true, message = "Added to your bag.")
                    kotlinx.coroutines.delay(900)
                    selection.value = selection.value.copy(added = false)
                }
                is CartUpdate.InsufficientStock -> selection.value = selection.value.copy(message = "Only ${result.available} left in this size.")
                CartUpdate.Unavailable -> selection.value = selection.value.copy(message = "This piece is sold out.")
            }
        }
    }

    private fun selectedVariant(): ProductVariant? {
        val product = catalog.product(productId) ?: return null
        val current = selection.value
        val selectedColor = current.color ?: product.variants.firstOrNull { it.stock > 0 }?.color
        val selectedSize = current.size ?: product.variants.firstOrNull { it.color == selectedColor && it.stock > 0 }?.size
        return product.variants.firstOrNull { it.color == selectedColor && it.size == selectedSize }
    }
}

@Composable
fun ProductScreen(
    onBack: () -> Unit,
    onImage: (Int) -> Unit,
    onProduct: (String) -> Unit,
    viewModel: ProductViewModel,
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbar.showSnackbar(message)
        viewModel.clearMessage()
    }
    val product = state.product
    Box(Modifier.fillMaxSize()) {
        when {
            state.missing -> Column { NovaBackButton(onBack); EmptyState("Piece unavailable", "It may have left the collection.") }
            product == null -> Box(Modifier.fillMaxSize())
            else -> Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = NovaSpace.lg)) {
                    item(key = "gallery") {
                        Gallery(product, onBack, state.wished, viewModel::toggleWish, onImage)
                    }
                    item(key = "info") {
                        Column(Modifier.padding(NovaSpace.lg).enterRise(1)) {
                            Text(product.brand.uppercase(), style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent)
                            Text(product.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 4.dp))
                            PriceLabel(product.price, product.compareAtPrice, Modifier.padding(top = NovaSpace.xs))
                            Text("${product.rating} · ${product.reviewCount} notes", color = NovaTheme.colors.muted, modifier = Modifier.padding(top = NovaSpace.xs))
                            Text(product.description, modifier = Modifier.padding(top = NovaSpace.md), style = MaterialTheme.typography.bodyLarge)
                            OptionRow("Colour", product.variants.map { it.color }.distinct(), state.color) { viewModel.selectColor(it) }
                            OptionRow("Size", product.variants.filter { it.color == state.color }.map { it.size }.distinct(), state.size) { viewModel.selectSize(it) }
                            val stock = product.variants.firstOrNull { it.color == state.color && it.size == state.size }?.stock ?: 0
                            Text(
                                if (stock == 0) "Sold out in this size" else "$stock in stock",
                                color = if (stock == 0) NovaTheme.colors.danger else NovaTheme.colors.muted,
                                modifier = Modifier.padding(top = NovaSpace.sm),
                            )
                            product.details.forEach { detail ->
                                Text("·  $detail", modifier = Modifier.padding(top = NovaSpace.xs), color = NovaTheme.colors.muted)
                            }
                            product.reviews.forEach { review ->
                                Column(Modifier.padding(top = NovaSpace.lg)) {
                                    Text(review.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${review.author} · ${review.rating}/5", color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
                                    Text(review.body, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                    if (state.related.isNotEmpty()) {
                        item(key = "related-title") {
                            Text("You may also like", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = NovaSpace.lg))
                        }
                        item(key = "related") {
                            LazyRow(contentPadding = PaddingValues(NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                                items(state.related, key = { it.id }) { related ->
                                    ProductCard(
                                        related,
                                        related.id in state.wishlist,
                                        { onProduct(related.id) },
                                        { viewModel.toggleRelated(related.id) },
                                        Modifier.fillParentMaxWidth(0.62f),
                                    )
                                }
                            }
                        }
                    }
                }
                val stock = product.variants.firstOrNull { it.color == state.color && it.size == state.size }?.stock ?: 0
                val soldOut = stock == 0
                Row(
                    Modifier.padding(horizontal = NovaSpace.lg, vertical = NovaSpace.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
                ) {
                    QuantitySelector(state.quantity, viewModel::setQuantity)
                    AnimatedContent(
                        targetState = state.added,
                        transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                        label = "add-to-bag",
                        modifier = Modifier.weight(1f),
                    ) { added ->
                        NovaButton(
                            text = if (soldOut) "Sold out" else if (added) "Added" else "Add to bag",
                            onClick = viewModel::addToBag,
                            enabled = !soldOut,
                            testTag = NovaTags.AddToBag,
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
    }
}

@Composable
private fun Gallery(
    product: Product,
    onBack: () -> Unit,
    wished: Boolean,
    onWish: () -> Unit,
    onImage: (Int) -> Unit,
) {
    val pager = rememberPagerState(pageCount = { product.images.size.coerceAtLeast(1) })
    Box {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().aspectRatio(0.86f)) { page ->
            ProductImage(
                product.images.getOrNull(page),
                "${product.name}, image ${page + 1}",
                Modifier.fillMaxSize().clickable { onImage(page) },
            )
        }
        Row(
            Modifier.sharedChrome().fillMaxWidth().padding(NovaSpace.xs),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            NovaBackButton(onBack)
            HeartButton(wished, onWish)
        }
        Row(
            Modifier.sharedChrome().align(Alignment.BottomCenter).padding(NovaSpace.md),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(product.images.size) { index ->
                val width by animateDpAsState(if (pager.currentPage == index) 18.dp else 6.dp, spring(dampingRatio = 0.7f, stiffness = 400f), label = "dot")
                Box(Modifier.size(width, 6.dp).clip(CircleShape).background(Color.White.copy(alpha = if (pager.currentPage == index) 0.95f else 0.5f)))
            }
        }
    }
}

@Composable
private fun OptionRow(label: String, values: List<String>, selected: String?, onSelect: (String) -> Unit) {
    Column(Modifier.padding(top = NovaSpace.lg)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.muted)
        FlowRow(
            modifier = Modifier.padding(top = NovaSpace.sm),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            values.forEach { value -> NovaChip(value, value == selected) { onSelect(value) } }
        }
    }
}

class ImageViewerViewModel(val productId: String, val startIndex: Int, catalog: CatalogRepository) : ViewModel() {
    val images = catalog.product(productId)?.images.orEmpty()
    val name = catalog.product(productId)?.name.orEmpty()
}

@Composable
fun ImageViewerScreen(onBack: () -> Unit, viewModel: ImageViewerViewModel) {
    if (viewModel.images.isEmpty()) {
        Column { NovaBackButton(onBack); EmptyState("No images", "This piece has no gallery yet.") }
        return
    }
    val pager = rememberPagerState(initialPage = viewModel.startIndex.coerceIn(0, viewModel.images.lastIndex), pageCount = { viewModel.images.size })
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            ProductImage(
                viewModel.images[page],
                "${viewModel.name}, image ${page + 1}",
                Modifier.fillMaxSize(),
                ContentScale.Fit,
                Color.Black,
            )
        }
        NovaIconButton(
            NovaIcons.Back,
            "Back",
            onBack,
            modifier = Modifier.sharedChrome().padding(NovaSpace.sm).background(Color.Black.copy(alpha = 0.45f), CircleShape),
            tint = Color.White,
        )
        Text(
            "${pager.currentPage + 1} / ${viewModel.images.size}",
            modifier = Modifier.sharedChrome().align(Alignment.BottomCenter).padding(NovaSpace.xl),
            color = Color.White,
        )
    }
}
