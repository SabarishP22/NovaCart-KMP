package com.dev.novacart.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Shared spring and duration tokens so every animation in the app feels related. */
object NovaMotionSpec {
    const val SHORT = 180
    const val MEDIUM = 320
    const val LONG = 520
    const val STAGGER_MILLIS = 55L

    /** Snappy spring for presses and toggles. */
    fun <T> snappy() = spring<T>(dampingRatio = 0.7f, stiffness = 420f)

    /** Bouncy spring for celebratory pops (badges, hearts, checkmarks). */
    fun <T> bouncy() = spring<T>(dampingRatio = 0.45f, stiffness = 520f)

    /** Gentle spring for layout and entrance motion. */
    fun <T> gentle() = spring<T>(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)
}

/** Linear interpolation between [start] and [stop]. */
fun lerpFloat(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction

/**
 * Staggered entrance: the element fades in and rises 28dp, delayed by its [index].
 * Under reduced motion it renders immediately.
 */
@Composable
fun Modifier.enterRise(index: Int): Modifier {
    if (NovaTheme.motion.reduced) return this
    val progress = remember(index) { Animatable(0f) }
    LaunchedEffect(index) {
        delay(index.coerceIn(0, 8) * NovaMotionSpec.STAGGER_MILLIS)
        progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 280f))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}

/** Scales the element down slightly while [interaction] reports a press. */
@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, pressedScale: Float = 0.96f): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !NovaTheme.motion.reduced) pressedScale else 1f,
        animationSpec = NovaMotionSpec.snappy(),
        label = "press-scale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Pops the element (scale 1 → [peak] → 1) every time [key] changes, skipping the first composition. */
@Composable
fun Modifier.popOnChange(key: Any?, peak: Float = 1.35f): Modifier {
    val reduced = NovaTheme.motion.reduced
    val scale = remember { Animatable(1f) }
    var primed by remember { mutableStateOf(false) }
    LaunchedEffect(key) {
        if (!primed) {
            primed = true
            return@LaunchedEffect
        }
        if (reduced) return@LaunchedEffect
        scale.snapTo(peak)
        scale.animateTo(1f, NovaMotionSpec.bouncy())
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** A diagonal highlight sweeping across skeleton placeholders. */
@Composable
fun rememberShimmerBrush(): Brush {
    val base = NovaTheme.colors.imageWell
    val highlight = NovaTheme.colors.surface
    if (NovaTheme.motion.reduced) return Brush.linearGradient(listOf(base, base))
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -600f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer-x",
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight.copy(alpha = 0.85f), base),
        start = Offset(x, 0f),
        end = Offset(x + 500f, 500f),
    )
}
