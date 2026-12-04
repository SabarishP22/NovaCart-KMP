package com.dev.novacart.feature.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.BadgedIconButton
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.ErrorState
import com.dev.novacart.core.designsystem.HeartButton
import com.dev.novacart.core.designsystem.LoadingGrid
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.PriceLabel
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.RatingBadge
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.SectionLabel
import com.dev.novacart.core.designsystem.SettingSwitch
import com.dev.novacart.core.designsystem.components.RollingDigit
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.SortOption

/** Categories tab: tall photo cards with a gradient caption, entering in a stagger. */
@Composable
fun CategoriesScreen(
    onCategory: (String, String) -> Unit,
    onSearch: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: CategoriesViewModel,
) {
    val state by viewModel.state.collectAsState()
    when {
        state.loading -> LoadingGrid(Modifier.padding(contentPadding))
        state.error != null && state.categories.isEmpty() -> ErrorState(state.error.orEmpty(), viewModel::retry)
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(NovaSpace.md),
        ) {
            item {
                ScreenHeader("Categories", end = { NovaIconButton(NovaIcons.Search, "Search", onSearch) })
            }
            itemsIndexed(state.categories, key = { _, category -> category.id }) { index, category ->
                Box(
                    Modifier
                        .enterRise(index)
                        .padding(horizontal = NovaSpace.lg)
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(NovaShape.lg)
                        .clickable { onCategory(category.id, category.name) },
                ) {
                    ProductImage(category.imageUrl, category.name, Modifier.fillMaxSize())
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xE61C1A17), Color.Transparent))))
                    Column(Modifier.align(Alignment.CenterStart).padding(NovaSpace.lg).fillMaxWidth(0.65f)) {
                        Text("${state.counts[category.id] ?: 0} PIECES", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.75f))
                        Text(category.name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(category.description, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * Product listing with a sort rail, animated result count, grid/list toggle and
 * a filter sheet. Items animate into place when filters change.
 */
@Composable
fun ListingScreen(
    onBack: () -> Unit,
    onProduct: (String) -> Unit,
    contentPadding: PaddingValues,
    viewModel: ListingViewModel,
) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    var sheet by remember { mutableStateOf(false) }
    val result = state.result
    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        ScreenHeader(state.title, onBack = onBack, end = {
            Row {
                NovaIconButton(if (state.layout == ListingLayout.Grid) NovaIcons.ListView else NovaIcons.Grid, "Toggle layout", viewModel::toggleLayout)
                BadgedIconButton(NovaIcons.Filter, "Filter and sort", state.query.activeFilterCount) { sheet = true }
            }
        })
        Row(Modifier.padding(horizontal = NovaSpace.lg), verticalAlignment = Alignment.CenterVertically) {
            result.products.size.toString().forEach { digit -> RollingDigit(digit, MaterialTheme.typography.bodyLarge, NovaTheme.colors.muted) }
            Text(" pieces", color = NovaTheme.colors.muted)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg, vertical = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(NovaSpace.xs)) {
            items(SortOption.entries) { option ->
                NovaChip(option.label(), state.query.sort == option, { viewModel.setSort(option) })
            }
        }
        when {
            result.loading -> LoadingGrid()
            result.error != null && result.products.isEmpty() -> ErrorState(result.error, viewModel::retry)
            result.products.isEmpty() -> EmptyState("Nothing in this edit", "Try another filter or a wider price range.", "Reset filters", viewModel::reset, NovaIcons.Search)
            else -> Crossfade(targetState = state.layout, label = "layout") { layout ->
                ProductResults(result.products, result.wishlist, layout, onProduct, viewModel)
            }
        }
    }
    if (sheet) {
        FilterSheet(state, viewModel, onDismiss = { sheet = false })
    }
}

/** Grid or list of products for the listing. */
@Composable
private fun ProductResults(
    products: List<Product>,
    wishlist: Set<String>,
    layout: ListingLayout,
    onProduct: (String) -> Unit,
    viewModel: ListingViewModel,
) {
    if (layout == ListingLayout.Grid) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(NovaSpace.md),
            horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
            verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
        ) {
            itemsIndexed(products, key = { _, product -> product.id }) { index, product ->
                ProductCard(
                    product = product,
                    wished = product.id in wishlist,
                    onClick = { onProduct(product.id) },
                    onWish = { viewModel.toggleWish(product.id) },
                    onQuickAdd = { viewModel.quickAdd(product) },
                    modifier = Modifier.animateItem().enterRise(index % 6),
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(NovaSpace.md),
            verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
        ) {
            items(products, key = { it.id }) { product ->
                ProductRow(product, product.id in wishlist, { onProduct(product.id) }, { viewModel.toggleWish(product.id) }, Modifier.animateItem())
            }
        }
    }
}

/** Horizontal product row used by the list layout. */
@Composable
fun ProductRow(product: Product, wished: Boolean, onClick: () -> Unit, onWish: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(NovaShape.md)
            .background(NovaTheme.colors.surface)
            .border(1.dp, NovaTheme.colors.line, NovaShape.md)
            .clickable(onClick = onClick)
            .padding(NovaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProductImage(product.images.firstOrNull(), product.name, Modifier.width(96.dp).height(116.dp).clip(NovaShape.sm))
        Column(Modifier.weight(1f).padding(horizontal = NovaSpace.md)) {
            Text(product.brand.uppercase(), style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.muted)
            Text(product.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            RatingBadge(product.rating, product.reviewCount, Modifier.padding(top = 4.dp))
            PriceLabel(product.price, product.compareAtPrice, Modifier.padding(top = 4.dp))
        }
        HeartButton(wished, onWish, onImage = false)
    }
}

/** Sort and filter bottom sheet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(state: ListingUiState, viewModel: ListingViewModel, onDismiss: () -> Unit) {
    val bands = listOf(
        "Any" to (null to null),
        "Under ₹2,000" to (null to 199_999L),
        "₹2,000–₹5,000" to (200_000L to 500_000L),
        "₹5,000–₹10,000" to (500_000L to 1_000_000L),
        "Over ₹10,000" to (1_000_000L to null),
    )
    val ratings = listOf("Any" to null, "4★ & up" to 4.0, "4.5★ & up" to 4.5)
    val query = state.query
    val facets = state.result.facets
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = NovaTheme.colors.surface) {
        Column(Modifier.fillMaxWidth().heightIn(max = 720.dp).navigationBarsPadding()) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = NovaSpace.lg)) {
                Text("Sort and filter", style = MaterialTheme.typography.headlineSmall)
                FilterGroup("Sort") {
                    SortOption.entries.forEach { option -> NovaChip(option.label(), query.sort == option, { viewModel.setSort(option) }) }
                }
                FilterGroup("Price") {
                    bands.forEach { (label, range) ->
                        NovaChip(label, query.minPrice == range.first && query.maxPrice == range.second, { viewModel.setBand(range.first, range.second) })
                    }
                }
                FilterGroup("Rating") {
                    ratings.forEach { (label, value) -> NovaChip(label, query.minRating == value, { viewModel.setMinRating(value) }) }
                }
                if (facets.colors.isNotEmpty()) {
                    FilterGroup("Colour") {
                        facets.colors.forEach { color -> NovaChip(color, color in query.colors, { viewModel.toggleColor(color) }) }
                    }
                }
                if (facets.sizes.isNotEmpty()) {
                    FilterGroup("Size") {
                        facets.sizes.forEach { size -> NovaChip(size, size in query.sizes, { viewModel.toggleSize(size) }) }
                    }
                }
                Column(Modifier.padding(top = NovaSpace.lg)) {
                    SettingSwitch("In stock only", query.inStockOnly, viewModel::setInStock)
                    SettingSwitch("On sale", query.onSaleOnly, viewModel::setOnSale)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = NovaSpace.lg, vertical = NovaSpace.md),
                horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
            ) {
                NovaButton("Reset", viewModel::reset, style = NovaButtonStyle.Ghost, modifier = Modifier.weight(1f))
                AnimatedContent(
                    targetState = state.result.products.size,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "show-results",
                    modifier = Modifier.weight(1f),
                ) { count ->
                    NovaButton("Show $count", onDismiss)
                }
            }
        }
    }
}

/** Labelled group of wrapping chips inside the filter sheet. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterGroup(label: String, chips: @Composable () -> Unit) {
    SectionLabel(label, Modifier.padding(top = NovaSpace.lg))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = NovaSpace.sm),
    ) { chips() }
}

/** Display label for a sort option. */
fun SortOption.label(): String = when (this) {
    SortOption.Featured -> "Featured"
    SortOption.Newest -> "Newest"
    SortOption.PriceLow -> "Price · low"
    SortOption.PriceHigh -> "Price · high"
    SortOption.Rating -> "Top rated"
    SortOption.Discount -> "Biggest discount"
}

/** Recently viewed products with a clear-history action. */
@Composable
fun RecentlyViewedScreen(onBack: () -> Unit, onProduct: (String) -> Unit, viewModel: RecentlyViewedViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Recently viewed", onBack = onBack, end = {
            if (state.products.isNotEmpty()) NovaIconButton(NovaIcons.Trash, "Clear history", viewModel::clear)
        })
        if (state.products.isEmpty()) {
            EmptyState("No history yet", "Products you open will appear here.", icon = NovaIcons.Eye)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(160.dp),
                contentPadding = PaddingValues(NovaSpace.md),
                horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
                verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("${state.products.size} pieces, most recent first", color = NovaTheme.colors.muted, modifier = Modifier.padding(bottom = NovaSpace.xs))
                }
                itemsIndexed(state.products, key = { _, product -> product.id }) { index, product ->
                    ProductCard(
                        product = product,
                        wished = product.id in state.wishlist,
                        onClick = { onProduct(product.id) },
                        onWish = { viewModel.toggleWish(product.id) },
                        modifier = Modifier.animateItem().enterRise(index % 6),
                    )
                }
            }
        }
    }
}
