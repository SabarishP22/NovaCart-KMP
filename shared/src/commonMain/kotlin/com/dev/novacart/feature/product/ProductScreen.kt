package com.dev.novacart.feature.product

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.ColorSwatch
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.HeartButton
import com.dev.novacart.core.designsystem.LoadingGrid
import com.dev.novacart.core.designsystem.NovaBackButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTextField
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.PriceLabel
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.QuantitySelector
import com.dev.novacart.core.designsystem.QuickAddButton
import com.dev.novacart.core.designsystem.RatingBadge
import com.dev.novacart.core.designsystem.RatingStars
import com.dev.novacart.core.designsystem.SectionLabel
import com.dev.novacart.core.designsystem.components.ConfettiBurst
import com.dev.novacart.core.designsystem.components.ExpandableRow
import com.dev.novacart.core.designsystem.components.MorphingBagButton
import com.dev.novacart.core.designsystem.components.PagerIndicator
import com.dev.novacart.core.designsystem.components.pageOffset
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.designsystem.formatRating
import com.dev.novacart.core.designsystem.lerpFloat
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.DeliveryEstimate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.RatingSummary
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Navigation callbacks from the product page. */
data class ProductActions(
    val onBack: () -> Unit,
    val onImage: (Int) -> Unit,
    val onProduct: (String) -> Unit,
    val onReviews: () -> Unit,
    val onWriteReview: () -> Unit,
    val onOffers: () -> Unit,
    val onCart: () -> Unit,
)

/**
 * Product detail page.
 *
 * Motion: parallax gallery that also zooms subtly while swiping, a top bar that
 * fades in once the gallery scrolls away, animated rating bars, a pulsing
 * low-stock warning, and an add-to-bag button that morphs into a tick with confetti.
 */
@Composable
fun ProductScreen(actions: ProductActions, viewModel: ProductViewModel) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    val detail = state.detail
    when {
        state.missing -> Column {
            NovaBackButton(actions.onBack)
            EmptyState("Piece unavailable", "It may have left the collection.")
        }
        detail == null -> LoadingGrid()
        else -> ProductContent(state, detail.product, actions, viewModel)
    }
}

/** Body of the product page once the product is loaded. */
@Composable
private fun ProductContent(state: ProductUiState, product: Product, actions: ProductActions, viewModel: ProductViewModel) {
    val detail = state.detail ?: return
    val list = rememberLazyListState()
    var sizeGuide by remember { mutableStateOf(false) }
    val barAlpha by remember {
        derivedStateOf {
            if (list.firstVisibleItemIndex > 0) 1f else (list.firstVisibleItemScrollOffset / 600f).coerceIn(0f, 1f)
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(state = list, modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = NovaSpace.lg)) {
                item(key = "gallery") {
                    Gallery(
                        product = product,
                        onImage = actions.onImage,
                        modifier = Modifier.graphicsLayer {
                            if (list.firstVisibleItemIndex == 0) {
                                translationY = list.firstVisibleItemScrollOffset * 0.45f
                            }
                        },
                    )
                }
                item(key = "info") {
                    Column(
                        Modifier
                            .background(NovaTheme.colors.background)
                            .padding(NovaSpace.lg)
                            .enterRise(1),
                    ) {
                        Text(product.brand.uppercase(), style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent)
                        Text(product.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 4.dp))
                        Row(
                            Modifier.padding(top = NovaSpace.xs).clip(NovaShape.pill).clickable(onClick = actions.onReviews).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RatingStars(kotlin.math.round(detail.ratingSummary.average).toInt(), size = 16.dp)
                            Text(
                                "  ${formatRating(detail.ratingSummary.average)} · ${detail.ratingSummary.count} reviews",
                                color = NovaTheme.colors.muted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        PriceLabel(state.unitPrice, product.compareAtPrice?.let { it + (state.unitPrice - product.price) }, Modifier.padding(top = NovaSpace.sm), large = true)
                        Text("Inclusive of all taxes", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
                        state.bestCoupon?.let { coupon ->
                            Row(
                                Modifier
                                    .padding(top = NovaSpace.md)
                                    .fillMaxWidth()
                                    .clip(NovaShape.sm)
                                    .border(1.dp, NovaTheme.colors.sale.copy(alpha = 0.4f), NovaShape.sm)
                                    .background(NovaTheme.colors.sale.copy(alpha = 0.08f))
                                    .clickable(onClick = actions.onOffers)
                                    .padding(NovaSpace.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(NovaIcons.Tag, contentDescription = null, tint = NovaTheme.colors.sale)
                                Text(
                                    "Use ${coupon.code} · ${coupon.description}",
                                    modifier = Modifier.weight(1f).padding(horizontal = NovaSpace.sm),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                )
                                Icon(NovaIcons.Chevron, contentDescription = "All offers", tint = NovaTheme.colors.muted)
                            }
                        }
                        Text(product.description, modifier = Modifier.padding(top = NovaSpace.md), style = MaterialTheme.typography.bodyLarge)
                        VariantPicker(product, state, viewModel, onSizeGuide = { sizeGuide = true })
                        StockNote(state.stock)
                        Row(Modifier.padding(top = NovaSpace.md), verticalAlignment = Alignment.CenterVertically) {
                            Text("Quantity", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            QuantitySelector(state.quantity, viewModel::setQuantity, max = state.stock.coerceAtLeast(1))
                        }
                        DeliveryCheck(state.pin, state.estimate, viewModel::onPin)
                        ServiceBadges()
                    }
                }
                item(key = "details") {
                    var expandedSection by remember { mutableStateOf<String?>("Details") }
                    Column(Modifier.padding(horizontal = NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                        ExpandableRow("Details", expandedSection == "Details", { expandedSection = if (expandedSection == "Details") null else "Details" }) {
                            Column { product.details.forEach { Text("·  $it", color = NovaTheme.colors.muted, modifier = Modifier.padding(vertical = 2.dp)) } }
                        }
                        ExpandableRow("Shipping & returns", expandedSection == "Shipping", { expandedSection = if (expandedSection == "Shipping") null else "Shipping" }) {
                            Text(
                                "Standard delivery in 4–6 days, free over ${formatRupees(500_000)}. Express and overnight at checkout. Free 30-day returns on unworn pieces.",
                                color = NovaTheme.colors.muted,
                            )
                        }
                    }
                }
                item(key = "reviews") {
                    ReviewsPreview(detail.ratingSummary, detail.reviews.take(2), actions.onReviews, actions.onWriteReview)
                }
                if (detail.boughtTogether.isNotEmpty()) {
                    item(key = "together") {
                        Column(Modifier.padding(horizontal = NovaSpace.lg, vertical = NovaSpace.md)) {
                            Text("Complete the look", style = MaterialTheme.typography.headlineSmall)
                            detail.boughtTogether.forEach { other ->
                                Row(
                                    Modifier.fillMaxWidth().padding(top = NovaSpace.sm).clip(NovaShape.md).background(NovaTheme.colors.surface)
                                        .clickable { actions.onProduct(other.id) }.padding(NovaSpace.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ProductImage(other.images.firstOrNull(), other.name, Modifier.size(64.dp).clip(NovaShape.sm))
                                    Column(Modifier.weight(1f).padding(horizontal = NovaSpace.md)) {
                                        Text(other.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(formatRupees(other.price), color = NovaTheme.colors.muted)
                                    }
                                    QuickAddButton({ viewModel.quickAdd(other) })
                                }
                            }
                        }
                    }
                }
                if (detail.related.isNotEmpty()) {
                    item(key = "related-title") {
                        Text("You may also like", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm))
                    }
                    item(key = "related") {
                        LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                            items(detail.related, key = { it.id }) { related ->
                                ProductCard(
                                    product = related,
                                    wished = related.id in detail.wishlist,
                                    onClick = { actions.onProduct(related.id) },
                                    onWish = { viewModel.toggleWish(related.id) },
                                    modifier = Modifier.width(170.dp),
                                )
                            }
                        }
                    }
                }
            }
            BuyBar(state, detail.wished, viewModel, actions.onCart)
        }
        TopBar(product.name, barAlpha, detail.wished, actions.onBack) { viewModel.toggleWish() }
        ConfettiBurst(state.celebrate, Modifier.fillMaxSize())
    }
    if (sizeGuide) SizeGuideSheet(onDismiss = { sizeGuide = false })
}

/** Overlay top bar: transparent over the photo, solid once the gallery scrolls away. */
@Composable
private fun TopBar(title: String, alpha: Float, wished: Boolean, onBack: () -> Unit, onWish: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(NovaTheme.colors.background.copy(alpha = alpha))
            .padding(horizontal = NovaSpace.xs, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.clip(CircleShape).background(NovaTheme.colors.surface.copy(alpha = 0.85f * (1f - alpha)))) {
            NovaBackButton(onBack)
        }
        Text(
            title,
            modifier = Modifier.weight(1f).padding(horizontal = NovaSpace.sm).graphicsLayer {
                this.alpha = alpha
                translationY = (1f - alpha) * 12f * density
            },
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        HeartButton(wished, onWish)
    }
}

/** Swipeable gallery with per-page parallax and zoom, an indicator and a thumbnail strip. */
@Composable
private fun Gallery(product: Product, onImage: (Int) -> Unit, modifier: Modifier = Modifier) {
    val images = product.images.ifEmpty { listOf("") }
    val pager = rememberPagerState(pageCount = { images.size })
    val scope = rememberCoroutineScope()
    Column(modifier) {
        Box {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().aspectRatio(0.86f)) { page ->
                Box(Modifier.fillMaxSize().clip(NovaShape.sm)) {
                    ProductImage(
                        images[page],
                        "${product.name}, image ${page + 1}",
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val offset = pager.pageOffset(page)
                                translationX = offset * size.width * 0.5f
                                val zoom = lerpFloat(1f, 1.15f, offset.absoluteValue.coerceIn(0f, 1f))
                                scaleX = zoom
                                scaleY = zoom
                            }
                            .clickable { onImage(page) },
                    )
                }
            }
            if (product.discountPercent > 0) {
                Text(
                    "−${product.discountPercent}%",
                    modifier = Modifier.align(Alignment.BottomStart).padding(NovaSpace.md).background(NovaTheme.colors.sale, NovaShape.pill).padding(horizontal = 10.dp, vertical = 4.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            PagerIndicator(
                images.size,
                pager.currentPage,
                Modifier.align(Alignment.BottomCenter).padding(NovaSpace.md),
                activeColor = Color.White,
                inactiveColor = Color.White.copy(alpha = 0.45f),
            )
        }
        if (images.size > 1) {
            LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg, vertical = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(NovaSpace.xs)) {
                items(images.size) { index ->
                    val selected = pager.currentPage == index
                    ProductImage(
                        images[index],
                        "Show image ${index + 1}",
                        Modifier
                            .size(56.dp)
                            .graphicsLayer { alpha = if (selected) 1f else 0.55f }
                            .clip(NovaShape.sm)
                            .border(2.dp, if (selected) NovaTheme.colors.accent else Color.Transparent, NovaShape.sm)
                            .clickable { scope.launch { pager.animateScrollToPage(index) } },
                    )
                }
            }
        }
    }
}

/** Colour swatches and size chips with a size-guide link. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VariantPicker(product: Product, state: ProductUiState, viewModel: ProductViewModel, onSizeGuide: () -> Unit) {
    val colors = product.variants.distinctBy { it.color }
    SectionLabel("Colour · ${state.color.orEmpty()}", Modifier.padding(top = NovaSpace.lg))
    Row(Modifier.padding(top = NovaSpace.xs), horizontalArrangement = Arrangement.spacedBy(NovaSpace.xs)) {
        colors.forEach { variant -> ColorSwatch(variant.color, variant.colorHex, variant.color == state.color) { viewModel.selectColor(variant.color) } }
    }
    Row(Modifier.fillMaxWidth().padding(top = NovaSpace.lg), verticalAlignment = Alignment.CenterVertically) {
        SectionLabel("Size", Modifier.weight(1f))
        Row(
            Modifier.clip(NovaShape.pill).clickable(onClick = onSizeGuide).padding(NovaSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(NovaIcons.Ruler, contentDescription = null, tint = NovaTheme.colors.accent, modifier = Modifier.size(18.dp))
            Text(" Size guide", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent)
        }
    }
    FlowRow(
        modifier = Modifier.padding(top = NovaSpace.xs),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        product.variants.filter { it.color == state.color }.forEach { variant ->
            val soldOut = variant.stock <= 0
            Box(Modifier.graphicsLayer { alpha = if (soldOut) 0.4f else 1f }) {
                NovaChip(if (soldOut) "${variant.size} · sold out" else variant.size, variant.size == state.size, { if (!soldOut) viewModel.selectSize(variant.size) })
            }
        }
    }
}

/** "Only 2 left" warning that gently pulses to draw the eye. */
@Composable
private fun StockNote(stock: Int) {
    val pulse = rememberInfiniteTransition(label = "stock")
    val alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (NovaTheme.motion.reduced) 1f else 0.45f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "stock-alpha",
    )
    val (text, color, urgent) = when {
        stock <= 0 -> Triple("Sold out in this size", NovaTheme.colors.danger, false)
        stock <= 3 -> Triple("Hurry — only $stock left", NovaTheme.colors.sale, true)
        else -> Triple("In stock · ready to ship", NovaTheme.colors.success, false)
    }
    Row(Modifier.padding(top = NovaSpace.sm), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).graphicsLayer { this.alpha = if (urgent) alpha else 1f }.clip(CircleShape).background(color))
        Text("  $text", color = color, style = MaterialTheme.typography.bodyMedium)
    }
}

/** PIN-code field; the estimate slides in once six digits are typed. */
@Composable
private fun DeliveryCheck(pin: String, estimate: DeliveryEstimate?, onPin: (String) -> Unit) {
    Column(Modifier.padding(top = NovaSpace.lg)) {
        SectionLabel("Delivery")
        NovaTextField(
            value = pin,
            onValueChange = onPin,
            label = "Enter PIN code",
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.padding(top = NovaSpace.xs),
        )
        AnimatedContent(
            targetState = estimate,
            transitionSpec = { (slideInVertically { -it / 2 } + fadeIn()) togetherWith fadeOut() },
            label = "estimate",
        ) { result ->
            when (result) {
                is DeliveryEstimate.Available -> Row(Modifier.padding(top = NovaSpace.xs), verticalAlignment = Alignment.CenterVertically) {
                    Icon(NovaIcons.Truck, contentDescription = null, tint = NovaTheme.colors.success)
                    Column(Modifier.padding(start = NovaSpace.sm)) {
                        Text("Delivery by ${result.dateLabel}", style = MaterialTheme.typography.titleMedium)
                        Text(if (result.codAvailable) "Pay on delivery available" else "Prepaid only for this PIN", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
                    }
                }
                is DeliveryEstimate.Unavailable -> Text(result.message, color = NovaTheme.colors.danger, modifier = Modifier.padding(top = NovaSpace.xs))
                null -> Text("Check delivery date and pay-on-delivery for your area.", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted, modifier = Modifier.padding(top = NovaSpace.xs))
            }
        }
    }
}

/** Three reassurance badges: returns, secure checkout, authenticity. */
@Composable
private fun ServiceBadges() {
    Row(Modifier.fillMaxWidth().padding(top = NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
        listOf(NovaIcons.Return to "30-day returns", NovaIcons.Shield to "Secure checkout", NovaIcons.Check to "100% genuine").forEach { (icon, label) ->
            Column(
                Modifier.weight(1f).clip(NovaShape.md).background(NovaTheme.colors.surface).padding(NovaSpace.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(icon, contentDescription = null, tint = NovaTheme.colors.accent)
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
            }
        }
    }
}

/** Rating summary with bars that grow one after another, plus the first reviews. */
@Composable
fun ReviewsPreview(summary: RatingSummary, reviews: List<ProductReview>, onAll: () -> Unit, onWrite: () -> Unit) {
    Column(Modifier.padding(NovaSpace.lg)) {
        Text("Ratings & reviews", style = MaterialTheme.typography.headlineSmall)
        RatingSummaryPanel(summary, Modifier.padding(top = NovaSpace.md))
        reviews.forEach { ReviewCard(it, Modifier.padding(top = NovaSpace.md)) }
        Row(Modifier.padding(top = NovaSpace.md), horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            NovaButton("All reviews", onAll, style = NovaButtonStyle.Ghost, modifier = Modifier.weight(1f))
            NovaButton("Write a review", onWrite, style = NovaButtonStyle.Secondary, icon = NovaIcons.Edit, modifier = Modifier.weight(1f))
        }
    }
}

/** Big average score next to a 5→1 histogram whose bars animate to their share. */
@Composable
fun RatingSummaryPanel(summary: RatingSummary, modifier: Modifier = Modifier, onStars: ((Int) -> Unit)? = null, selected: Int? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(96.dp)) {
            Text(formatRating(summary.average), style = MaterialTheme.typography.displaySmall)
            RatingStars(kotlin.math.round(summary.average).toInt(), size = 14.dp)
            Text("${summary.count} ratings", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
        }
        Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
            (5 downTo 1).forEachIndexed { index, stars ->
                val fill = remember(summary) { Animatable(0f) }
                LaunchedEffect(summary) {
                    delay(index * 70L)
                    fill.animateTo(summary.fraction(stars), tween(600))
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(NovaShape.sm)
                        .then(if (onStars != null) Modifier.clickable { onStars(stars) } else Modifier)
                        .background(if (selected == stars) NovaTheme.colors.accentSoft else Color.Transparent)
                        .padding(vertical = 3.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("$stars★", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(28.dp))
                    Box(Modifier.weight(1f).height(6.dp).clip(NovaShape.pill).background(NovaTheme.colors.line)) {
                        Box(Modifier.fillMaxWidth(fill.value).height(6.dp).clip(NovaShape.pill).background(NovaTheme.colors.star))
                    }
                    Text("${summary.distribution[stars] ?: 0}", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted, modifier = Modifier.width(36.dp).padding(start = 6.dp))
                }
            }
        }
    }
}

/** One review: stars, headline, author with verified tag, and body. */
@Composable
fun ReviewCard(review: ProductReview, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().clip(NovaShape.md).background(NovaTheme.colors.surface).padding(NovaSpace.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RatingStars(review.rating, size = 14.dp)
            Text("  ${review.title}", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(review.body, modifier = Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
        Text(
            review.author + if (review.verified) " · Verified buyer" else "",
            style = MaterialTheme.typography.bodySmall,
            color = NovaTheme.colors.muted,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** Sticky bottom bar with the morphing add-to-bag button and an "in your bag" hint. */
@Composable
private fun BuyBar(state: ProductUiState, wished: Boolean, viewModel: ProductViewModel, onCart: () -> Unit) {
    val inBag = state.detail?.inBagQuantity ?: 0
    Column(
        Modifier
            .fillMaxWidth()
            .background(NovaTheme.colors.surface)
            .border(1.dp, NovaTheme.colors.line)
            .navigationBarsPadding()
            .padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm),
    ) {
        AnimatedVisibility(visible = inBag > 0) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = NovaSpace.xs).clip(NovaShape.pill).clickable(onClick = onCart).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(NovaIcons.Bag, contentDescription = null, tint = NovaTheme.colors.success, modifier = Modifier.size(16.dp))
                Text("  $inBag in your bag", style = MaterialTheme.typography.bodyMedium, color = NovaTheme.colors.success, modifier = Modifier.weight(1f))
                Text("VIEW BAG", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(NovaShape.md).border(1.dp, NovaTheme.colors.line, NovaShape.md)) {
                HeartButton(wished, { viewModel.toggleWish() }, onImage = false)
            }
            Spacer(Modifier.width(NovaSpace.sm))
            Box(Modifier.weight(1f)) {
                MorphingBagButton(
                    text = if (state.stock <= 0) "Sold out" else "Add to bag · ${formatRupees(state.unitPrice * state.quantity)}",
                    added = state.added,
                    enabled = state.stock > 0,
                    onClick = viewModel::addToBag,
                    modifier = Modifier.testTag(NovaTags.AddToBag),
                )
            }
        }
    }
}

/** Static size chart in a bottom sheet. */
@Composable
private fun SizeGuideSheet(onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rows = listOf(
        listOf("Size", "Chest (in)", "Waist (in)", "Shoe (UK)"),
        listOf("S", "36–38", "28–30", "7"),
        listOf("M", "38–40", "30–32", "8"),
        listOf("L", "40–42", "32–34", "9"),
        listOf("XL", "42–44", "34–36", "10"),
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = NovaTheme.colors.surface) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = NovaSpace.lg, vertical = NovaSpace.md)) {
            Text("Size guide", style = MaterialTheme.typography.headlineSmall)
            Text("Measure over a light layer. Between sizes? Size up for a relaxed fit.", color = NovaTheme.colors.muted, modifier = Modifier.padding(top = 4.dp, bottom = NovaSpace.md))
            rows.forEachIndexed { index, row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (index == 0) NovaTheme.colors.surfaceAlt else if (index % 2 == 0) NovaTheme.colors.background else Color.Transparent)
                        .padding(vertical = NovaSpace.sm, horizontal = NovaSpace.xs)
                        .enterRise(index),
                ) {
                    row.forEach { cell ->
                        Text(cell, modifier = Modifier.weight(1f), style = if (index == 0) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(NovaSpace.lg))
        }
    }
}
