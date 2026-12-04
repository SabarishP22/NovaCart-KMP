package com.dev.novacart.feature.product

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.NovaBackButton
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTextField
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.RatingStars
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.components.PagerIndicator

/**
 * Full-screen gallery. Pinch to zoom (1×–4×), drag to pan while zoomed,
 * double-tap to toggle 2.5× at the tapped point. Swiping between photos is
 * disabled while zoomed so panning never flips the page by accident.
 */
@Composable
fun ImageViewerScreen(onBack: () -> Unit, viewModel: ImageViewerViewModel) {
    val state by viewModel.state.collectAsState()
    if (state.images.isEmpty()) {
        Column {
            NovaBackButton(onBack)
            EmptyState("No images", "This piece has no gallery yet.")
        }
        return
    }
    var zoomed by remember { mutableStateOf(false) }
    val pager = rememberPagerState(initialPage = viewModel.startIndex.coerceIn(0, state.images.lastIndex), pageCount = { state.images.size })
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(state = pager, userScrollEnabled = !zoomed, modifier = Modifier.fillMaxSize()) { page ->
            ZoomableImage(state.images[page], "${state.name}, image ${page + 1}", onZoomChanged = { zoomed = it })
        }
        NovaIconButton(
            NovaIcons.Close,
            "Close gallery",
            onBack,
            modifier = Modifier.padding(NovaSpace.sm).background(Color.Black.copy(alpha = 0.45f), CircleShape),
            tint = Color.White,
        )
        Column(Modifier.align(Alignment.BottomCenter).padding(NovaSpace.xl), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (zoomed) "Double-tap to reset" else "Pinch or double-tap to zoom", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            PagerIndicator(state.images.size, pager.currentPage, Modifier.padding(top = NovaSpace.sm), activeColor = Color.White, inactiveColor = Color.White.copy(alpha = 0.35f))
        }
    }
}

/** A single photo with pinch, pan and double-tap zoom. Scale and offset animate when reset. */
@Composable
private fun ZoomableImage(url: String, description: String, onZoomChanged: (Boolean) -> Unit) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val animatedScale by animateFloatAsState(scale, NovaTheme.motion.tween(220), label = "zoom")
    val animatedOffset by animateOffsetAsState(offset, NovaTheme.motion.tween(220), label = "pan")
    LaunchedEffect(scale > 1f) { onZoomChanged(scale > 1f) }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            offset = (Offset(size.width / 2f, size.height / 2f) - tap) * 1.5f
                        }
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 4f)
                            offset = if (scale > 1f) offset + event.calculatePan() else Offset.Zero
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        ProductImage(
            url,
            description,
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                translationX = animatedOffset.x
                translationY = animatedOffset.y
            },
            ContentScale.Fit,
            Color.Black,
        )
    }
}

/** Every review for a product, filterable by star rating via the histogram. */
@Composable
fun ReviewsScreen(onBack: () -> Unit, onWrite: () -> Unit, viewModel: ReviewsViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Reviews", onBack = onBack, end = { NovaIconButton(NovaIcons.Edit, "Write a review", onWrite) })
        LazyColumn(contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            item {
                Text(state.productName, style = MaterialTheme.typography.titleLarge)
                state.summary?.let { summary ->
                    RatingSummaryPanel(summary, Modifier.padding(vertical = NovaSpace.md), onStars = viewModel::setFilter, selected = state.filter)
                }
                Text(
                    state.filter?.let { "Showing $it-star reviews · tap again to clear" } ?: "Tap a bar to filter",
                    color = NovaTheme.colors.muted,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (state.reviews.isEmpty()) {
                item { EmptyState("No reviews here yet", "Be the first to share how it fits.", "Write a review", onWrite, NovaIcons.Star) }
            }
            items(state.reviews, key = { it.id.ifBlank { it.title + it.author } }) { review ->
                ReviewCard(review, Modifier.animateItem())
            }
        }
    }
}

/** Write-a-review form: tappable stars with a mood label, headline and body. */
@Composable
fun WriteReviewScreen(onBack: () -> Unit, viewModel: WriteReviewViewModel) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.done) { if (state.done) onBack() }
    val moods = listOf("Tap to rate", "Not for me", "Could be better", "It's okay", "Really like it", "Love it!")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = NovaSpace.lg)) {
        ScreenHeader("Write a review", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(vertical = NovaSpace.lg), horizontalAlignment = Alignment.CenterHorizontally) {
            RatingStars(state.rating, size = 44.dp, onRate = viewModel::onRating)
            AnimatedContent(
                targetState = moods[state.rating.coerceIn(0, 5)],
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.8f)) togetherWith fadeOut() },
                label = "mood",
            ) { mood ->
                Text(mood, style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.accent, modifier = Modifier.padding(top = NovaSpace.sm))
            }
        }
        NovaTextField(state.title, viewModel::onTitle, "Headline")
        NovaTextField(state.body, viewModel::onBody, "What did you think?", singleLine = false, minLines = 4)
        Row(Modifier.fillMaxWidth()) {
            Text("${state.body.length}/600", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted, modifier = Modifier.weight(1f))
        }
        state.error?.let { Text(it, color = NovaTheme.colors.danger, modifier = Modifier.padding(top = NovaSpace.sm)) }
        NovaButton("Submit review", viewModel::submit, loading = state.saving, modifier = Modifier.padding(vertical = NovaSpace.lg))
    }
}
