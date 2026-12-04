package com.dev.novacart.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.DiscountBadge
import com.dev.novacart.core.designsystem.HeartButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.RatingBadge
import com.dev.novacart.core.designsystem.lerpFloat
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.Banner
import com.dev.novacart.domain.model.Product
import kotlin.math.absoluteValue

/** Signed distance (in pages) between [page] and the pager's current scroll position. */
fun PagerState.pageOffset(page: Int): Float = (currentPage - page) + currentPageOffsetFraction

/**
 * Infinite, auto-advancing hero carousel.
 *
 * Motion details:
 * - Neighbouring slides shrink and fade (scale 0.88 → 1) as they approach centre.
 * - The photo moves at a different speed from the card (parallax), and the copy
 *   slides faster than the photo, giving the slide depth.
 * - The active indicator fills like a progress bar; when it is full the pager
 *   advances. Dragging pauses auto-play. Reduced motion disables auto-play.
 */
@Composable
fun HeroCarousel(
    banners: List<Banner>,
    onBanner: (Banner) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 400.dp,
    autoScrollMillis: Int = 4500,
) {
    if (banners.isEmpty()) return
    val reduced = NovaTheme.motion.reduced
    val start = remember(banners.size) { (Int.MAX_VALUE / 2).let { it - it % banners.size } }
    val pager = rememberPagerState(initialPage = start, pageCount = { Int.MAX_VALUE })
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    val progress = remember { Animatable(0f) }

    LaunchedEffect(pager.settledPage, dragged, reduced) {
        progress.snapTo(0f)
        if (dragged || reduced) return@LaunchedEffect
        progress.animateTo(1f, tween(autoScrollMillis, easing = LinearEasing))
        pager.animateScrollToPage(pager.settledPage + 1, animationSpec = tween(750, easing = FastOutSlowInEasing))
    }

    Column(modifier) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = NovaSpace.lg),
            pageSpacing = NovaSpace.sm,
            modifier = Modifier.fillMaxWidth().height(height),
        ) { page ->
            val banner = banners[page % banners.size]
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val distance = pager.pageOffset(page).absoluteValue.coerceIn(0f, 1f)
                        val scale = lerpFloat(1f, 0.88f, distance)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerpFloat(1f, 0.6f, distance)
                    }
                    .clip(NovaShape.xl)
                    .clickable { onBanner(banner) }
                    .semantics { contentDescription = "${banner.kicker}. ${banner.title}. ${banner.cta}" },
            ) {
                ProductImage(
                    banner.imageUrl,
                    null,
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = pager.pageOffset(page) * size.width * 0.35f
                            scaleX = 1.2f
                            scaleY = 1.2f
                        },
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x22000000), Color(0xDD1C1A17)))))
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(NovaSpace.xl)
                        .graphicsLayer { translationX = pager.pageOffset(page) * 180.dp.toPx() },
                ) {
                    Text(banner.kicker, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                    Text(banner.title, style = MaterialTheme.typography.displaySmall, color = Color.White, modifier = Modifier.padding(top = 6.dp))
                    Text(banner.subtitle, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(top = 6.dp))
                    Row(
                        Modifier.padding(top = NovaSpace.md).clip(NovaShape.pill).background(Color.White).padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(banner.cta, style = MaterialTheme.typography.titleMedium, color = Color(0xFF1C1A17))
                        Icon(NovaIcons.Chevron, contentDescription = null, tint = Color(0xFF1C1A17), modifier = Modifier.padding(start = 4.dp).width(16.dp))
                    }
                }
            }
        }
        PagerIndicator(
            count = banners.size,
            current = pager.currentPage % banners.size,
            progress = if (reduced) null else progress.value,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = NovaSpace.md),
        )
    }
}

/**
 * Pill indicator for pagers. The active pill widens with a spring; when [progress]
 * is supplied it also fills left-to-right to show time until the next slide.
 */
@Composable
fun PagerIndicator(
    count: Int,
    current: Int,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    activeColor: Color = NovaTheme.colors.accent,
    inactiveColor: Color = NovaTheme.colors.line,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            val active = index == current
            val width by animateDpAsState(if (active) 28.dp else 8.dp, tween(320, easing = FastOutSlowInEasing), label = "indicator")
            Box(Modifier.width(width).height(8.dp).clip(NovaShape.pill).background(if (active && progress != null) inactiveColor else if (active) activeColor else inactiveColor)) {
                if (active && progress != null) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).clip(NovaShape.pill).background(activeColor))
                }
            }
        }
    }
}

/**
 * 3D "cover-flow" carousel. Each card rotates around the Y axis by up to 35°,
 * shrinks and dims as it leaves the centre, so the focused product pops forward.
 */
@Composable
fun CoverflowCarousel(
    products: List<Product>,
    wishlist: Set<String>,
    onProduct: (String) -> Unit,
    onWish: (String) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 360.dp,
) {
    if (products.isEmpty()) return
    val pager = rememberPagerState(initialPage = if (products.size > 2) 1 else 0, pageCount = { products.size })
    val reduced = NovaTheme.motion.reduced
    Column(modifier) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 72.dp),
            pageSpacing = 0.dp,
            modifier = Modifier.fillMaxWidth().height(height),
        ) { page ->
            val product = products[page]
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val offset = pager.pageOffset(page).coerceIn(-1f, 1f)
                        val distance = offset.absoluteValue
                        if (!reduced) {
                            rotationY = offset * 35f
                            cameraDistance = 14f * density
                        }
                        val scale = lerpFloat(1f, 0.8f, distance)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerpFloat(1f, 0.55f, distance)
                    }
                    .clip(NovaShape.lg)
                    .background(NovaTheme.colors.surface)
                    .clickable { onProduct(product.id) },
            ) {
                ProductImage(product.images.firstOrNull(), product.name, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color(0xE61C1A17))))
                HeartButton(product.id in wishlist, { onWish(product.id) }, Modifier.align(Alignment.TopEnd).padding(6.dp))
                if (product.discountPercent > 0) DiscountBadge(product.discountPercent, Modifier.align(Alignment.TopStart).padding(NovaSpace.sm))
                Column(Modifier.align(Alignment.BottomStart).padding(NovaSpace.md)) {
                    Text(product.brand.uppercase(), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f))
                    Text(product.name, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Text(formatRupees(product.price), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        RatingBadge(product.rating, product.reviewCount, Modifier.padding(start = NovaSpace.sm))
                    }
                }
            }
        }
        PagerIndicator(products.size, pager.currentPage, Modifier.align(Alignment.CenterHorizontally).padding(top = NovaSpace.sm))
    }
}
