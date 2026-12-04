package com.dev.novacart.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.BadgedIconButton
import com.dev.novacart.core.designsystem.ErrorState
import com.dev.novacart.core.designsystem.LoadingGrid
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.SectionHeader
import com.dev.novacart.core.designsystem.components.CountdownTimer
import com.dev.novacart.core.designsystem.components.CoverflowCarousel
import com.dev.novacart.core.designsystem.components.HeroCarousel
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.designsystem.formatRating
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.BannerTarget
import com.dev.novacart.domain.model.Category
import com.dev.novacart.domain.model.Product
import kotlinx.coroutines.delay

/** Navigation callbacks the home screen can trigger. */
data class HomeActions(
    val onProduct: (String) -> Unit,
    val onSearch: () -> Unit,
    val onCategory: (String, String) -> Unit,
    val onViewAll: () -> Unit,
    val onSale: () -> Unit,
    val onOffers: () -> Unit,
    val onNotifications: () -> Unit,
    val onRecentlyViewed: () -> Unit,
)

/** Home tab: hero carousel, flash deals, trending cover-flow, arrivals, history and essentials. */
@Composable
fun HomeScreen(actions: HomeActions, contentPadding: PaddingValues, viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    val feed = state.feed
    when {
        feed.loading -> LoadingGrid(Modifier.fillMaxSize().padding(contentPadding))
        feed.error != null && feed.essentials.isEmpty() -> ErrorState(feed.error, viewModel::refresh)
        else -> PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            HomeContent(state, actions, viewModel, contentPadding)
        }
    }
}

/** The scrolling body of the home tab. */
@Composable
private fun HomeContent(state: HomeUiState, actions: HomeActions, viewModel: HomeViewModel, contentPadding: PaddingValues) {
    val feed = state.feed
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(NovaTags.Home),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
    ) {
        item(key = "header") {
            HomeHeader(state.greeting, feed.firstName, state.unread, actions.onSearch, actions.onNotifications, Modifier.enterRise(0))
        }
        item(key = "hero") {
            HeroCarousel(
                banners = feed.banners,
                onBanner = { banner ->
                    when (val target = banner.target) {
                        is BannerTarget.CategoryTarget -> actions.onCategory(target.categoryId, target.title)
                        is BannerTarget.ProductTarget -> actions.onProduct(target.productId)
                        BannerTarget.Collection -> actions.onViewAll()
                        BannerTarget.Offers -> actions.onOffers()
                    }
                },
                modifier = Modifier.enterRise(1),
            )
        }
        item(key = "categories") {
            LazyRow(
                modifier = Modifier.enterRise(2).padding(top = NovaSpace.sm),
                contentPadding = PaddingValues(horizontal = NovaSpace.lg),
                horizontalArrangement = Arrangement.spacedBy(NovaSpace.md),
            ) {
                itemsIndexed(feed.categories, key = { _, item -> item.id }) { index, category ->
                    CategoryBubble(category, Modifier.enterRise(index + 2)) { actions.onCategory(category.id, category.name) }
                }
            }
        }
        if (feed.flashProducts.isNotEmpty() && feed.flashSale != null) {
            item(key = "flash-title") {
                SectionHeader(
                    title = feed.flashSale.title,
                    action = "See all",
                    onAction = actions.onSale,
                    leading = NovaIcons.Bolt,
                    trailing = { CountdownTimer(feed.flashSale.endsAt, Modifier.padding(end = NovaSpace.xs)) },
                )
            }
            item(key = "flash") {
                LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                    items(feed.flashProducts, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            wished = product.id in feed.wishlist,
                            onClick = { actions.onProduct(product.id) },
                            onWish = { viewModel.toggleWish(product.id) },
                            onQuickAdd = { viewModel.quickAdd(product) },
                            modifier = Modifier.width(172.dp),
                        )
                    }
                }
            }
        }
        if (feed.trending.isNotEmpty()) {
            item(key = "trending-title") { SectionHeader("Trending now", "View all", actions.onViewAll) }
            item(key = "trending") {
                CoverflowCarousel(feed.trending, feed.wishlist, actions.onProduct, viewModel::toggleWish)
            }
        }
        item(key = "promo") { PromoStrip(actions.onOffers) }
        if (feed.arrivals.isNotEmpty()) {
            item(key = "arrivals-title") { SectionHeader("New this week", "View all", actions.onViewAll) }
            item(key = "arrivals") {
                LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                    items(feed.arrivals, key = { it.id }) { product ->
                        ProductCard(
                            product = product,
                            wished = product.id in feed.wishlist,
                            onClick = { actions.onProduct(product.id) },
                            onWish = { viewModel.toggleWish(product.id) },
                            modifier = Modifier.width(180.dp),
                        )
                    }
                }
            }
        }
        if (feed.recentlyViewed.isNotEmpty()) {
            item(key = "recent-title") { SectionHeader("Recently viewed", "See all", actions.onRecentlyViewed) }
            item(key = "recent") {
                LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                    items(feed.recentlyViewed, key = { "recent-${it.id}" }) { product ->
                        MiniProduct(product) { actions.onProduct(product.id) }
                    }
                }
            }
        }
        item(key = "essentials-title") { SectionHeader("Everyday essentials") }
        items(feed.essentials.chunked(2), key = { row -> "row-" + row.joinToString { it.id } }) { row ->
            Row(
                Modifier.animateItem().padding(horizontal = NovaSpace.lg),
                horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
            ) {
                row.forEach { product ->
                    ProductCard(
                        product = product,
                        wished = product.id in feed.wishlist,
                        onClick = { actions.onProduct(product.id) },
                        onWish = { viewModel.toggleWish(product.id) },
                        onQuickAdd = { viewModel.quickAdd(product) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item(key = "footer") { Spacer(Modifier.height(NovaSpace.xl)) }
    }
}

/** Greeting, notification bell and a search pill whose hint rotates every few seconds. */
@Composable
private fun HomeHeader(
    greeting: String,
    firstName: String,
    unread: Int,
    onSearch: () -> Unit,
    onNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hints = remember { listOf("linen shirts", "runners", "a minimal watch", "gifts under ₹2,500", "ceramics") }
    var hintIndex by remember { mutableStateOf(0) }
    val reduced = NovaTheme.motion.reduced
    LaunchedEffect(reduced) {
        if (reduced) return@LaunchedEffect
        while (true) {
            delay(2600)
            hintIndex = (hintIndex + 1) % hints.size
        }
    }
    Column(modifier.padding(horizontal = NovaSpace.lg, vertical = NovaSpace.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("NOVACART", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent)
                Text(
                    if (firstName.isBlank()) "$greeting." else "$greeting, $firstName.",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BadgedIconButton(NovaIcons.Bell, "Notifications, $unread unread", unread, onNotifications)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = NovaSpace.md)
                .clip(NovaShape.pill)
                .background(NovaTheme.colors.surface)
                .border(1.dp, NovaTheme.colors.line, NovaShape.pill)
                .clickable(onClick = onSearch)
                .padding(horizontal = NovaSpace.md, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(NovaIcons.Search, contentDescription = "Search", tint = NovaTheme.colors.muted)
            Text("Search ", color = NovaTheme.colors.muted, modifier = Modifier.padding(start = NovaSpace.sm))
            AnimatedContent(
                targetState = hints[hintIndex],
                transitionSpec = {
                    (slideInVertically(tween(320)) { it } + fadeIn(tween(320))) togetherWith
                        (slideOutVertically(tween(260)) { -it } + fadeOut(tween(200)))
                },
                label = "search-hint",
            ) { hint ->
                Text(hint, color = NovaTheme.colors.muted, maxLines = 1)
            }
        }
    }
}

/** Circular category photo with its name underneath. */
@Composable
private fun CategoryBubble(category: Category, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.width(76.dp).clip(NovaShape.md).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(68.dp).clip(CircleShape).border(2.dp, NovaTheme.colors.accent, CircleShape).padding(3.dp).clip(CircleShape)) {
            ProductImage(category.imageUrl, category.name, Modifier.fillMaxSize())
        }
        Text(category.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.padding(top = NovaSpace.xs))
    }
}

/** Promo card whose gradient slowly drifts, pointing to the offers screen. */
@Composable
private fun PromoStrip(onOffers: () -> Unit) {
    val reduced = NovaTheme.motion.reduced
    val drift = rememberInfiniteTransition(label = "promo")
    val shift by drift.animateFloat(
        initialValue = 0f,
        targetValue = if (reduced) 0f else 1f,
        animationSpec = infiniteRepeatable(tween(4000), RepeatMode.Reverse),
        label = "promo-shift",
    )
    val colors = NovaTheme.colors
    Row(
        Modifier
            .padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm)
            .fillMaxWidth()
            .clip(NovaShape.lg)
            .background(
                Brush.horizontalGradient(
                    listOf(colors.inverse, colors.accent.copy(alpha = 0.55f + 0.35f * shift), colors.inverse),
                ),
            )
            .clickable(onClick = onOffers)
            .padding(NovaSpace.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            NovaIcons.Gift,
            contentDescription = null,
            tint = colors.onInverse,
            modifier = Modifier.size(32.dp).graphicsLayer { rotationZ = -8f + 16f * shift },
        )
        Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
            Text("USE CODE WELCOME", style = MaterialTheme.typography.labelLarge, color = colors.onInverse.copy(alpha = 0.8f))
            Text("₹500 off your first order", style = MaterialTheme.typography.titleLarge, color = colors.onInverse)
            Text("Free standard delivery over ${formatRupees(500_000)}", style = MaterialTheme.typography.bodySmall, color = colors.onInverse.copy(alpha = 0.75f))
        }
        Icon(NovaIcons.Chevron, contentDescription = "See offers", tint = colors.onInverse)
    }
}

/** Compact product tile for the recently viewed rail. */
@Composable
private fun MiniProduct(product: Product, onClick: () -> Unit) {
    Column(Modifier.width(120.dp).clip(NovaShape.md).clickable(onClick = onClick)) {
        ProductImage(product.images.firstOrNull(), product.name, Modifier.fillMaxWidth().height(140.dp).clip(NovaShape.md))
        Text(product.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        Text("${formatRupees(product.price)} · ★ ${formatRating(product.rating)}", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
    }
}
