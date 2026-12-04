package com.dev.novacart.feature.cart

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.HeartButton
import com.dev.novacart.core.designsystem.LoadingGrid
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaCard
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductCard
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.QuantitySelector
import com.dev.novacart.core.designsystem.SectionHeader
import com.dev.novacart.core.designsystem.SummaryLine
import com.dev.novacart.core.designsystem.components.AnimatedProgressBar
import com.dev.novacart.core.designsystem.components.AnimatedRupees
import com.dev.novacart.core.designsystem.components.ConfettiBurst
import com.dev.novacart.core.designsystem.components.SwipeToDelete
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.model.ResolvedCartLine

/** Bag tab. */
@Composable
fun CartScreen(
    onProduct: (String) -> Unit,
    onCheckout: () -> Unit,
    onBrowse: () -> Unit,
    onOffers: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: CartViewModel,
) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    val summary = state.summary
    if (!state.loaded) {
        LoadingGrid(Modifier.padding(contentPadding))
        return
    }
    if (summary.lines.isEmpty() && summary.savedForLater.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyState("Your bag is empty", "Add a piece you want to keep close.", "Browse the edit", onBrowse)
        }
        return
    }
    var celebrate by remember { mutableStateOf(0) }
    var wasFree by remember { mutableStateOf(summary.quote.freeDelivery) }
    LaunchedEffect(summary.quote.freeDelivery) {
        if (summary.quote.freeDelivery && !wasFree) celebrate++
        wasFree = summary.quote.freeDelivery
    }
    Box(Modifier.fillMaxSize().padding(contentPadding)) {
        Column(Modifier.fillMaxSize()) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                item(key = "title") {
                    Row(Modifier.padding(NovaSpace.lg), verticalAlignment = Alignment.Bottom) {
                        Text("Your bag", style = MaterialTheme.typography.headlineMedium)
                        AnimatedContent(
                            targetState = summary.itemCount,
                            transitionSpec = { (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut()) },
                            label = "bag-count",
                        ) { count ->
                            Text("  $count item${if (count == 1) "" else "s"}", style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.muted)
                        }
                    }
                }
                if (summary.lines.isNotEmpty()) {
                    item(key = "free-delivery") { FreeDeliveryMeter(summary.quote.amountToFreeDelivery, summary.quote.freeDelivery) }
                } else {
                    item(key = "empty-bag") {
                        Text("Your bag is empty — move something back from your saved items.", color = NovaTheme.colors.muted, modifier = Modifier.padding(horizontal = NovaSpace.lg))
                    }
                }
                items(summary.lines, key = { it.lineId }) { line ->
                    SwipeToDelete(onDelete = { viewModel.remove(line) }, modifier = Modifier.animateItem().padding(horizontal = NovaSpace.lg)) {
                        CartLineRow(
                            line = line,
                            wished = line.product.id in state.wishlist,
                            first = line == summary.lines.first(),
                            onProduct = { onProduct(line.product.id) },
                            onQuantity = { viewModel.setQuantity(line, it) },
                            onSaveLater = { viewModel.saveLater(line) },
                            onWish = { viewModel.toggleWish(line.product.id) },
                        )
                    }
                }
                if (summary.lines.isNotEmpty()) {
                    item(key = "hint") {
                        Text("Swipe left on an item to remove it.", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted, modifier = Modifier.padding(horizontal = NovaSpace.lg))
                    }
                    item(key = "issues") {
                        AnimatedVisibility(summary.issues.isNotEmpty()) {
                            Column(Modifier.padding(horizontal = NovaSpace.lg)) {
                                summary.issues.forEach { Text(it, color = NovaTheme.colors.danger) }
                            }
                        }
                    }
                    item(key = "offers") { OffersTeaser(onOffers) }
                    item(key = "summary") { PriceSummary(state) }
                }
                if (summary.savedForLater.isNotEmpty()) {
                    item(key = "saved-title") { SectionHeader("Saved for later (${summary.savedForLater.size})") }
                    items(summary.savedForLater, key = { "saved-${it.lineId}" }) { line ->
                        SavedRow(line, Modifier.animateItem(), { onProduct(line.product.id) }, { viewModel.moveToBag(line) }, { viewModel.removeSaved(line) })
                    }
                }
            }
            if (summary.lines.isNotEmpty()) CheckoutBar(summary.quote.total, summary.issues.isEmpty(), onCheckout)
        }
        ConfettiBurst(celebrate, Modifier.fillMaxSize())
    }
}

/** Progress toward free standard delivery; turns green with a message once unlocked. */
@Composable
private fun FreeDeliveryMeter(remaining: Long, free: Boolean) {
    val threshold = CommercePolicy.FREE_DELIVERY_THRESHOLD
    val fraction = if (free) 1f else ((threshold - remaining).toFloat() / threshold).coerceIn(0f, 1f)
    Column(
        Modifier.padding(horizontal = NovaSpace.lg).fillMaxWidth().clip(NovaShape.md).background(NovaTheme.colors.surface).padding(NovaSpace.md),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(NovaIcons.Truck, contentDescription = null, tint = if (free) NovaTheme.colors.success else NovaTheme.colors.accent)
            AnimatedContent(targetState = free, label = "free-delivery") { unlocked ->
                Text(
                    if (unlocked) "  You’ve unlocked free delivery!" else "  Add ${formatRupees(remaining)} more for free delivery",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (unlocked) NovaTheme.colors.success else NovaTheme.colors.ink,
                )
            }
        }
        AnimatedProgressBar(fraction, Modifier.padding(top = NovaSpace.sm))
    }
}

/** One bag line: photo, name, variant, animated line total, stepper and actions. */
@Composable
private fun CartLineRow(
    line: ResolvedCartLine,
    wished: Boolean,
    first: Boolean,
    onProduct: () -> Unit,
    onQuantity: (Int) -> Unit,
    onSaveLater: () -> Unit,
    onWish: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(NovaShape.md).background(NovaTheme.colors.surface).border(1.dp, NovaTheme.colors.line, NovaShape.md).padding(NovaSpace.sm),
        verticalAlignment = Alignment.Top,
    ) {
        ProductImage(line.product.images.firstOrNull(), line.product.name, Modifier.width(92.dp).height(116.dp).clip(NovaShape.sm).clickable(onClick = onProduct))
        Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
            Text(line.product.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${line.variant.color} · ${line.variant.size}", color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                AnimatedRupees(line.lineTotal, MaterialTheme.typography.titleMedium)
                if (line.lineSavings > 0) {
                    Text("  saves ${formatRupees(line.lineSavings)}", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.success)
                }
            }
            QuantitySelector(
                quantity = line.quantity,
                onChange = onQuantity,
                modifier = Modifier.padding(top = NovaSpace.xs),
                plusTag = if (first) NovaTags.QuantityPlus else null,
                max = minOf(line.variant.stock, CommercePolicy.MAX_QUANTITY_PER_LINE).coerceAtLeast(1),
            )
            Text(
                "SAVE FOR LATER",
                modifier = Modifier.padding(top = NovaSpace.xs).clip(NovaShape.pill).clickable(onClick = onSaveLater).padding(vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = NovaTheme.colors.accent,
            )
        }
        HeartButton(wished, onWish, onImage = false)
    }
}

/** Row on the saved-for-later shelf. */
@Composable
private fun SavedRow(line: ResolvedCartLine, modifier: Modifier, onProduct: () -> Unit, onMove: () -> Unit, onRemove: () -> Unit) {
    Row(modifier.padding(horizontal = NovaSpace.lg).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        ProductImage(line.product.images.firstOrNull(), line.product.name, Modifier.size(64.dp).clip(NovaShape.sm).clickable(onClick = onProduct))
        Column(Modifier.weight(1f).padding(horizontal = NovaSpace.md)) {
            Text(line.product.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${line.variant.color} · ${line.variant.size} · ${formatRupees(line.unitPrice)}", color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
            Text(
                "MOVE TO BAG",
                modifier = Modifier.padding(top = 4.dp).clip(NovaShape.pill).clickable(onClick = onMove).padding(vertical = 4.dp),
                style = MaterialTheme.typography.labelLarge,
                color = NovaTheme.colors.accent,
            )
        }
        NovaIconButton(NovaIcons.Trash, "Remove ${line.product.name}", onRemove, tint = NovaTheme.colors.muted)
    }
}

/** Link to the offers screen. */
@Composable
private fun OffersTeaser(onOffers: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = NovaSpace.lg)
            .fillMaxWidth()
            .clip(NovaShape.md)
            .border(1.dp, NovaTheme.colors.sale.copy(alpha = 0.35f), NovaShape.md)
            .background(NovaTheme.colors.sale.copy(alpha = 0.07f))
            .clickable(onClick = onOffers)
            .padding(NovaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NovaIcons.Tag, contentDescription = null, tint = NovaTheme.colors.sale)
        Column(Modifier.weight(1f).padding(horizontal = NovaSpace.sm)) {
            Text("Coupons & offers", style = MaterialTheme.typography.titleMedium)
            Text("See which codes your bag qualifies for", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
        }
        Icon(NovaIcons.Chevron, contentDescription = null, tint = NovaTheme.colors.muted)
    }
}

/** Price breakdown card. */
@Composable
private fun PriceSummary(state: CartUiState) {
    val quote = state.summary.quote
    NovaCard(Modifier.padding(horizontal = NovaSpace.lg)) {
        SummaryLine("Subtotal", formatRupees(quote.subtotal))
        if (state.summary.savings > 0) SummaryLine("You save", "−${formatRupees(state.summary.savings)}", valueColor = NovaTheme.colors.success)
        SummaryLine("Estimated delivery", if (quote.freeDelivery) "Free" else formatRupees(quote.delivery))
        Text(
            "Coupons and delivery speed are chosen at checkout.",
            color = NovaTheme.colors.muted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(vertical = NovaSpace.xs),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Estimated total", style = MaterialTheme.typography.titleMedium)
            AnimatedRupees(quote.total, MaterialTheme.typography.titleMedium)
        }
    }
}

/** Sticky footer with the animated total and the checkout button. */
@Composable
private fun CheckoutBar(total: Long, enabled: Boolean, onCheckout: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(NovaTheme.colors.surface)
            .border(1.dp, NovaTheme.colors.line)
            .padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(0.8f)) {
            Text("TOTAL", style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.muted)
            AnimatedRupees(total, MaterialTheme.typography.headlineSmall)
        }
        NovaButton("Checkout", onCheckout, enabled = enabled, icon = NovaIcons.Shield, testTag = NovaTags.Checkout, modifier = Modifier.weight(1.2f))
    }
}

/** Wishlist tab: saved products with "Move to bag" under each card. */
@Composable
fun WishlistScreen(
    onProduct: (String) -> Unit,
    onBrowse: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: WishlistViewModel,
) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    if (state.loaded && state.products.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
            EmptyState("Nothing saved yet", "Tap the heart on a piece and it will wait for you here.", "Browse the edit", onBrowse, NovaIcons.Heart)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = NovaSpace.md, end = NovaSpace.md, bottom = contentPadding.calculateBottomPadding() + NovaSpace.lg, top = contentPadding.calculateTopPadding()),
        horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm),
        verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.padding(vertical = NovaSpace.md), verticalAlignment = Alignment.Bottom) {
                Text("Wishlist", style = MaterialTheme.typography.headlineMedium)
                Text("  ${state.products.size} saved", style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.muted)
            }
        }
        itemsIndexed(state.products, key = { _, product -> product.id }) { index, product ->
            Column(Modifier.animateItem().enterRise(index % 6)) {
                ProductCard(product, wished = true, onClick = { onProduct(product.id) }, onWish = { viewModel.remove(product) })
                Spacer(Modifier.height(NovaSpace.xs))
                NovaButton(
                    if (product.inStock) "Move to bag" else "Sold out",
                    { viewModel.moveToBag(product) },
                    enabled = product.inStock,
                    style = NovaButtonStyle.Ghost,
                    icon = NovaIcons.Bag,
                )
            }
        }
    }
}
