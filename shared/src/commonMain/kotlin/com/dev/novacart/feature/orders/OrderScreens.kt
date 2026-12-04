package com.dev.novacart.feature.orders

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaCard
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.SummaryLine
import com.dev.novacart.core.designsystem.components.AnimatedProgressBar
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.core.util.formatWhen
import com.dev.novacart.domain.logic.OrderTracking
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.TrackingStep
import kotlinx.coroutines.delay

/** Order history with filter chips and live progress per order. */
@Composable
fun OrdersScreen(onBack: () -> Unit, onOrder: (String) -> Unit, viewModel: OrdersViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize().testTag(NovaTags.Orders)) {
        ScreenHeader("Your orders", onBack = onBack)
        LazyRow(contentPadding = PaddingValues(horizontal = NovaSpace.lg), horizontalArrangement = Arrangement.spacedBy(NovaSpace.xs)) {
            items(OrderFilter.entries) { filter ->
                NovaChip("${filter.name} · ${state.counts[filter] ?: 0}", state.filter == filter, { viewModel.setFilter(filter) })
            }
        }
        if (state.loaded && state.orders.isEmpty()) {
            EmptyState("No orders here", "Orders you place are kept on this device.", icon = NovaIcons.Truck)
        } else {
            LazyColumn(contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                items(state.orders, key = { it.order.id }) { card ->
                    OrderCardView(card, Modifier.animateItem()) { onOrder(card.order.id) }
                }
            }
        }
    }
}

/** A card in the order list: thumbnails, status pill, total and progress bar. */
@Composable
private fun OrderCardView(card: OrderCard, modifier: Modifier, onClick: () -> Unit) {
    val order = card.order
    NovaCard(modifier, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(order.id, style = MaterialTheme.typography.titleMedium)
                Text("Placed ${formatWhen(order.placedAt)}", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
            }
            StatusPill(card.status)
        }
        Row(Modifier.padding(top = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            order.items.take(4).forEach { item -> ProductImage(item.imageUrl, item.name, Modifier.size(48.dp).clip(NovaShape.sm)) }
            if (order.items.size > 4) Text("+${order.items.size - 4}", color = NovaTheme.colors.muted)
            Text(formatRupees(order.total), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        if (card.status != OrderStatus.Cancelled) AnimatedProgressBar(card.progress, Modifier.padding(top = NovaSpace.sm), height = 4.dp)
    }
}

/** Coloured status label. */
@Composable
fun StatusPill(status: OrderStatus) {
    val color = when (status) {
        OrderStatus.Delivered -> NovaTheme.colors.success
        OrderStatus.Cancelled -> NovaTheme.colors.danger
        else -> NovaTheme.colors.accent
    }
    Text(
        OrderTracking.label(status),
        modifier = Modifier.background(color.copy(alpha = 0.12f), NovaShape.pill).padding(horizontal = 10.dp, vertical = 4.dp),
        color = color,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** Order detail with live status, items, totals and actions (track, cancel, buy again, review). */
@Composable
fun OrderDetailScreen(
    onBack: () -> Unit,
    onTrack: (String) -> Unit,
    onProduct: (String) -> Unit,
    onReview: (String) -> Unit,
    onCart: () -> Unit,
    onHelp: () -> Unit,
    viewModel: OrderDetailViewModel,
) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    val order = state.order
    var confirmCancel by remember { mutableStateOf(false) }
    if (order == null) {
        Column {
            ScreenHeader("Order", onBack = onBack)
            if (state.loaded) EmptyState("Order not found", "It may have been placed on another install.")
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = NovaSpace.xxl)) {
        item { ScreenHeader(order.id, onBack = onBack) }
        item {
            NovaCard(Modifier.padding(horizontal = NovaSpace.lg).enterRise(0), onClick = { onTrack(order.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        StatusPill(state.status)
                        Text(state.steps.lastOrNull { it.reached }?.detail.orEmpty(), modifier = Modifier.padding(top = NovaSpace.xs))
                    }
                    androidx.compose.material3.Icon(NovaIcons.Chevron, contentDescription = "Track", tint = NovaTheme.colors.muted)
                }
                if (state.status != OrderStatus.Cancelled) {
                    MiniTimeline(state.steps, Modifier.padding(top = NovaSpace.md))
                }
            }
        }
        item {
            Text("Items", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = NovaSpace.lg, top = NovaSpace.lg))
        }
        items(order.items, key = { "${it.productId}-${it.variantId}" }) { item ->
            Row(
                Modifier.fillMaxWidth().clickable { onProduct(item.productId) }.padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProductImage(item.imageUrl, item.name, Modifier.width(64.dp).height(80.dp).clip(NovaShape.sm))
                Column(Modifier.padding(start = NovaSpace.md).weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    Text(item.variantLabel, color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodySmall)
                    Text("${item.quantity} × ${formatRupees(item.unitPrice)}")
                    if (state.delivered) {
                        Text(
                            "RATE & REVIEW",
                            modifier = Modifier.padding(top = 4.dp).clip(NovaShape.pill).clickable { onReview(item.productId) }.padding(vertical = 2.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = NovaTheme.colors.accent,
                        )
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.md)) {
                NovaCard {
                    Text("DELIVERY", style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.muted)
                    Text(order.addressSummary, modifier = Modifier.padding(top = 2.dp))
                    Text("${order.deliveryName} · ${order.paymentLabel}", color = NovaTheme.colors.muted, modifier = Modifier.padding(top = 2.dp))
                    if (order.simulated) Text("Payment ref ${order.paymentReference} · simulated, no charge.", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted, modifier = Modifier.padding(top = 4.dp))
                }
                NovaCard {
                    SummaryLine("Subtotal", formatRupees(order.subtotal))
                    if (order.discount > 0) SummaryLine("Discount", "−${formatRupees(order.discount)}", valueColor = NovaTheme.colors.success)
                    SummaryLine("Delivery", if (order.delivery == 0L) "Free" else formatRupees(order.delivery))
                    SummaryLine("Total", formatRupees(order.total), emphasis = true)
                }
                NovaButton("Track order", { onTrack(order.id) }, style = NovaButtonStyle.Secondary, icon = NovaIcons.Truck)
                NovaButton("Buy again", { viewModel.buyAgain(onCart) }, icon = NovaIcons.Refresh, loading = state.working)
                if (state.canCancel) NovaButton("Cancel order", { confirmCancel = true }, style = NovaButtonStyle.Ghost, icon = NovaIcons.Close)
                NovaButton("Need help with this order?", onHelp, style = NovaButtonStyle.Ghost, icon = NovaIcons.Help)
            }
        }
    }
    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("Cancel this order?") },
            text = { Text("${order.id} hasn’t shipped yet. Cancelling releases the items and nothing is charged.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmCancel = false
                    viewModel.cancel()
                }) { Text("Cancel order", color = NovaTheme.colors.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Keep it") } },
            containerColor = NovaTheme.colors.surface,
        )
    }
}

/** Horizontal five-dot progress used on the order detail card. */
@Composable
private fun MiniTimeline(steps: List<TrackingStep>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        steps.forEachIndexed { index, step ->
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (step.reached) NovaTheme.colors.accent else NovaTheme.colors.line))
            if (index < steps.lastIndex) {
                Box(Modifier.weight(1f).height(2.dp).background(if (steps[index + 1].reached) NovaTheme.colors.accent else NovaTheme.colors.line))
            }
        }
    }
}

/**
 * Tracking timeline. The connecting line draws downward step by step, reached
 * dots pop in with a spring, and the current step pulses.
 */
@Composable
fun TrackingScreen(onBack: () -> Unit, viewModel: OrderDetailViewModel) {
    val state by viewModel.state.collectAsState()
    val order = state.order
    if (order == null) {
        Column {
            ScreenHeader("Tracking", onBack = onBack)
            if (state.loaded) EmptyState("Nothing to track", "This order isn’t on this device.")
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Track ${order.id}", onBack = onBack)
        Text(
            "Demo fulfilment: each stage advances every few minutes after the order is placed.",
            modifier = Modifier.padding(horizontal = NovaSpace.lg),
            color = NovaTheme.colors.muted,
            style = MaterialTheme.typography.bodySmall,
        )
        Column(Modifier.padding(NovaSpace.lg)) {
            state.steps.forEachIndexed { index, step ->
                TimelineRow(step, index, isLast = index == state.steps.lastIndex, nextReached = state.steps.getOrNull(index + 1)?.reached == true)
            }
        }
    }
}

/** One timeline row: animated dot, growing connector and copy. */
@Composable
private fun TimelineRow(step: TrackingStep, index: Int, isLast: Boolean, nextReached: Boolean) {
    val reduced = NovaTheme.motion.reduced
    val dot = remember(step.label) { Animatable(if (reduced) 1f else 0f) }
    val line = remember(step.label) { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(step.reached, nextReached) {
        if (reduced) return@LaunchedEffect
        delay(index * 260L)
        if (step.reached) dot.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 400f))
        if (nextReached) line.animateTo(1f, tween(260))
    }
    val pulse = rememberInfiniteTransition(label = "pulse")
    val ring by pulse.animateFloat(1f, if (reduced) 1f else 1.9f, infiniteRepeatable(tween(1100), RepeatMode.Restart), label = "ring")
    val color = when {
        step.status == OrderStatus.Cancelled -> NovaTheme.colors.danger
        step.reached -> NovaTheme.colors.accent
        else -> NovaTheme.colors.line
    }
    Row(Modifier.fillMaxWidth().height(84.dp)) {
        Box(Modifier.width(28.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            if (!isLast) {
                Box(Modifier.padding(top = 18.dp).width(2.dp).fillMaxHeight().background(NovaTheme.colors.line))
                Box(
                    Modifier
                        .padding(top = 18.dp)
                        .width(2.dp)
                        .fillMaxHeight(line.value)
                        .background(NovaTheme.colors.accent),
                )
            }
            if (step.current && !reduced) {
                Box(
                    Modifier.size(18.dp).graphicsLayer {
                        scaleX = ring
                        scaleY = ring
                        alpha = (1.9f - ring).coerceIn(0f, 0.6f)
                    }.clip(CircleShape).background(color),
                )
            }
            Box(
                Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        val s = if (step.reached) 0.5f + 0.5f * dot.value else 1f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(if (step.reached) color else NovaTheme.colors.background)
                    .border(2.dp, color, CircleShape),
            )
        }
        Column(Modifier.padding(start = NovaSpace.md)) {
            Text(
                step.label,
                style = MaterialTheme.typography.titleMedium,
                color = if (step.reached) NovaTheme.colors.ink else NovaTheme.colors.muted,
            )
            Text(step.detail, color = NovaTheme.colors.muted, style = MaterialTheme.typography.bodyMedium)
            if (step.current) Text("NOW", style = MaterialTheme.typography.labelMedium, color = Color.White, modifier = Modifier.padding(top = 4.dp).background(color, NovaShape.pill).padding(horizontal = 8.dp, vertical = 2.dp))
        }
    }
}
