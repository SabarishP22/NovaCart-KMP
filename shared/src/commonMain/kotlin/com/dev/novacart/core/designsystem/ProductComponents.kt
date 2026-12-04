package com.dev.novacart.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.Product
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Network image with a tinted well as placeholder and error state. */
@Composable
fun ProductImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    backdrop: Color = NovaTheme.colors.imageWell,
) {
    if (url.isNullOrBlank()) {
        Box(modifier.background(backdrop), contentAlignment = Alignment.Center) {
            Icon(NovaIcons.Bag, contentDescription = null, tint = NovaTheme.colors.muted)
        }
    } else {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            modifier = modifier.background(backdrop),
            contentScale = contentScale,
            placeholder = ColorPainter(backdrop),
            error = ColorPainter(backdrop),
        )
    }
}

/**
 * Grid / carousel product tile: image with heart and discount badge, brand, name,
 * rating and price. Presses scale the card; the optional quick-add button adds the
 * first in-stock variant without opening the product.
 */
@Composable
fun ProductCard(
    product: Product,
    wished: Boolean,
    onClick: () -> Unit,
    onWish: () -> Unit,
    modifier: Modifier = Modifier,
    onQuickAdd: (() -> Unit)? = null,
    imageAspect: Float = 0.82f,
) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier
            .testTag(NovaTags.product(product.id))
            .pressScale(interaction, 0.97f)
            .clip(NovaShape.md)
            .background(NovaTheme.colors.surface)
            .border(1.dp, NovaTheme.colors.line, NovaShape.md)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .semantics { contentDescription = "${product.name}, ${formatRupees(product.price)}" },
    ) {
        Box {
            ProductImage(
                url = product.images.firstOrNull(),
                contentDescription = product.name,
                modifier = Modifier.fillMaxWidth().aspectRatio(imageAspect),
            )
            HeartButton(wished = wished, onClick = onWish, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
            Column(Modifier.align(Alignment.TopStart).padding(NovaSpace.xs), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (product.discountPercent > 0) DiscountBadge(product.discountPercent)
                if (product.isNew) TagBadge("NEW")
            }
            if (!product.inStock) {
                Text(
                    "Sold out",
                    modifier = Modifier.align(Alignment.BottomStart).padding(NovaSpace.sm).background(NovaTheme.colors.inverse, NovaShape.pill).padding(horizontal = 10.dp, vertical = 4.dp),
                    color = NovaTheme.colors.onInverse,
                    style = MaterialTheme.typography.labelMedium,
                )
            } else if (onQuickAdd != null) {
                QuickAddButton(onQuickAdd, Modifier.align(Alignment.BottomEnd).padding(NovaSpace.xs))
            }
        }
        Column(Modifier.padding(NovaSpace.sm)) {
            Text(product.brand.uppercase(), style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.muted, maxLines = 1)
            Text(
                product.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            RatingBadge(product.rating, product.reviewCount, Modifier.padding(top = 4.dp))
            PriceLabel(product.price, product.compareAtPrice, Modifier.padding(top = 4.dp))
        }
    }
}

/** Small circular "+" that pops and fires a haptic when tapped. */
@Composable
fun QuickAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    var taps by remember { mutableStateOf(0) }
    Box(
        modifier
            .popOnChange(taps, peak = 1.3f)
            .size(36.dp)
            .clip(CircleShape)
            .background(NovaTheme.colors.inverse)
            .clickable {
                taps++
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(NovaIcons.Plus, contentDescription = "Quick add to bag", tint = NovaTheme.colors.onInverse, modifier = Modifier.size(18.dp))
    }
}

/** Orange "-25%" badge for discounted products. */
@Composable
fun DiscountBadge(percent: Int, modifier: Modifier = Modifier) {
    Text(
        "−$percent%",
        modifier = modifier.background(NovaTheme.colors.sale, NovaShape.pill).padding(horizontal = 8.dp, vertical = 3.dp),
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** Neutral uppercase badge, e.g. "NEW". */
@Composable
fun TagBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.background(NovaTheme.colors.surface.copy(alpha = 0.92f), NovaShape.pill).padding(horizontal = 8.dp, vertical = 3.dp),
        color = NovaTheme.colors.ink,
        style = MaterialTheme.typography.labelMedium,
    )
}

/** Compact "★ 4.6 (128)" rating label. */
@Composable
fun RatingBadge(rating: Double, count: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(NovaIcons.StarFilled, contentDescription = null, tint = NovaTheme.colors.star, modifier = Modifier.size(14.dp))
        Text(
            " ${formatRating(rating)}  ($count)",
            style = MaterialTheme.typography.bodySmall,
            color = NovaTheme.colors.muted,
        )
    }
}

/** A row of five stars filled up to [rating]; tappable when [onRate] is set (used by the review form). */
@Composable
fun RatingStars(rating: Int, modifier: Modifier = Modifier, size: Dp = 18.dp, onRate: ((Int) -> Unit)? = null) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        (1..5).forEach { star ->
            val filled = star <= rating
            val tint by animateColorAsState(if (filled) NovaTheme.colors.star else NovaTheme.colors.line, label = "star")
            Icon(
                if (filled) NovaIcons.StarFilled else NovaIcons.Star,
                contentDescription = if (onRate != null) "$star stars" else null,
                tint = tint,
                modifier = Modifier
                    .size(size)
                    .then(if (filled) Modifier.popOnChange(rating) else Modifier)
                    .then(if (onRate != null) Modifier.clip(CircleShape).clickable { onRate(star) } else Modifier),
            )
        }
    }
}

/** Price with a struck-through compare-at price and a percentage saved. */
@Composable
fun PriceLabel(price: Long, compareAt: Long?, modifier: Modifier = Modifier, large: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            formatRupees(price),
            style = if (large) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
            color = NovaTheme.colors.ink,
        )
        if (compareAt != null && compareAt > price) {
            Text(
                formatRupees(compareAt),
                style = MaterialTheme.typography.bodySmall,
                color = NovaTheme.colors.muted,
                textDecoration = TextDecoration.LineThrough,
            )
            if (large) {
                Text("${((compareAt - price) * 100 / compareAt)}% off", style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.sale)
            }
        }
    }
}

/**
 * Wishlist heart. Toggling on scales the icon from 0.6 with a bouncy spring and
 * fires an expanding ring, plus a light haptic tick.
 */
@Composable
fun HeartButton(wished: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, onImage: Boolean = true) {
    val reduced = NovaTheme.motion.reduced
    val haptics = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }
    val burst = remember { Animatable(0f) }
    var skipFirst by remember { mutableStateOf(true) }
    LaunchedEffect(wished) {
        if (skipFirst) {
            skipFirst = false
            return@LaunchedEffect
        }
        if (reduced) return@LaunchedEffect
        scale.snapTo(0.6f)
        burst.snapTo(0.2f)
        coroutineScope {
            launch { scale.animateTo(1f, NovaMotionSpec.bouncy()) }
            if (wished) launch { burst.animateTo(1.8f, NovaMotionSpec.gentle()) }
        }
        burst.snapTo(0f)
    }
    val tint by animateColorAsState(if (wished) NovaTheme.colors.sale else NovaTheme.colors.ink, label = "heart")
    Box(modifier, contentAlignment = Alignment.Center) {
        if (!reduced && burst.value in 0.2f..1.75f) {
            Box(
                Modifier
                    .size(32.dp)
                    .graphicsLayer {
                        scaleX = burst.value
                        scaleY = burst.value
                        alpha = (1.8f - burst.value).coerceIn(0f, 0.8f)
                    }
                    .border(2.dp, NovaTheme.colors.sale, CircleShape),
            )
        }
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (onImage) NovaTheme.colors.surface.copy(alpha = 0.85f) else Color.Transparent),
        )
        NovaIconButton(
            icon = if (wished) NovaIcons.HeartFilled else NovaIcons.Heart,
            contentDescription = if (wished) "Remove from wishlist" else "Add to wishlist",
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
            modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            tint = tint,
        )
    }
}

/** − n + stepper; the number rolls up or down depending on direction. */
@Composable
fun QuantitySelector(
    quantity: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    plusTag: String? = null,
    min: Int = 1,
    max: Int = Int.MAX_VALUE,
) {
    val reduced = NovaTheme.motion.reduced
    val canDecrease = quantity > min
    val canIncrease = quantity < max
    Row(
        modifier.clip(NovaShape.pill).border(1.dp, NovaTheme.colors.line, NovaShape.pill).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NovaIconButton(
            NovaIcons.Minus,
            "Decrease quantity",
            { if (canDecrease) onChange(quantity - 1) },
            tint = if (canDecrease) NovaTheme.colors.ink else NovaTheme.colors.muted,
        )
        AnimatedContent(
            targetState = quantity,
            transitionSpec = {
                if (reduced) {
                    fadeIn() togetherWith fadeOut()
                } else if (targetState > initialState) {
                    (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                } else {
                    (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
                }
            },
            label = "quantity",
        ) { value ->
            Text("$value", modifier = Modifier.width(28.dp), style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
        NovaIconButton(
            NovaIcons.Plus,
            "Increase quantity",
            { if (canIncrease) onChange(quantity + 1) },
            tint = if (canIncrease) NovaTheme.colors.ink else NovaTheme.colors.muted,
            testTag = plusTag,
        )
    }
}

/** Colour swatch chip with a selection ring. */
@Composable
fun ColorSwatch(name: String, hex: Long, selected: Boolean, onClick: () -> Unit) {
    val ring by animateColorAsState(if (selected) NovaTheme.colors.accent else Color.Transparent, label = "swatch")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(NovaShape.sm).clickable(onClick = onClick).padding(4.dp)) {
        Box(
            Modifier.size(40.dp).border(2.dp, ring, CircleShape).padding(4.dp).clip(CircleShape).background(Color(hex))
                .border(1.dp, NovaTheme.colors.line, CircleShape),
        )
        Text(name, style = MaterialTheme.typography.bodySmall, color = if (selected) NovaTheme.colors.ink else NovaTheme.colors.muted, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Formats a rating to one decimal place without platform-specific formatting APIs. */
fun formatRating(rating: Double): String {
    val tenths = kotlin.math.round(rating * 10).toInt()
    return "${tenths / 10}.${tenths % 10}"
}
