package com.dev.novacart.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaMotionSpec
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.lerpFloat
import com.dev.novacart.core.designsystem.pressScale
import com.dev.novacart.core.util.countdownParts
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.core.util.nowMillis
import com.dev.novacart.core.util.twoDigits
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Live HH:MM:SS countdown to [endsAt]. Each digit rolls downward independently
 * when it changes, like a split-flap board.
 */
@Composable
fun CountdownTimer(endsAt: Long, modifier: Modifier = Modifier, onFinished: () -> Unit = {}) {
    val finished by rememberUpdatedState(onFinished)
    var remaining by remember(endsAt) { mutableStateOf((endsAt - nowMillis()).coerceAtLeast(0)) }
    LaunchedEffect(endsAt) {
        while (remaining > 0) {
            delay(1000)
            remaining = (endsAt - nowMillis()).coerceAtLeast(0)
        }
        finished()
    }
    val (hours, minutes, seconds) = countdownParts(remaining)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TimeBlock(hours)
        Text(":", style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.sale)
        TimeBlock(minutes)
        Text(":", style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.sale)
        TimeBlock(seconds)
    }
}

/** Two rolling digits on a dark tile. */
@Composable
private fun TimeBlock(value: Int) {
    Row(
        Modifier.clip(NovaShape.sm).background(NovaTheme.colors.inverse).padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        twoDigits(value).forEach { digit -> RollingDigit(digit, MaterialTheme.typography.titleMedium, NovaTheme.colors.onInverse) }
    }
}

/** A single character that slides in from above when it changes. */
@Composable
fun RollingDigit(digit: Char, style: TextStyle, color: Color) {
    val reduced = NovaTheme.motion.reduced
    AnimatedContent(
        targetState = digit,
        transitionSpec = {
            if (reduced) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                (slideInVertically(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                    (slideOutVertically(tween(260)) { it } + fadeOut(tween(200)))
            }
        },
        label = "digit",
    ) { value ->
        Text(value.toString(), style = style, color = color)
    }
}

/** Rupee amount that counts smoothly to its new value, used for cart and checkout totals. */
@Composable
fun AnimatedRupees(paise: Long, style: TextStyle, color: Color = NovaTheme.colors.ink, modifier: Modifier = Modifier) {
    val rupees by animateIntAsState(
        targetValue = (paise / 100).toInt(),
        animationSpec = if (NovaTheme.motion.reduced) snap() else tween(650, easing = FastOutSlowInEasing),
        label = "rupees",
    )
    Text(formatRupees(rupees * 100L), style = style, color = color, modifier = modifier)
}

/** One confetti particle's launch parameters. */
private data class Particle(val angle: Double, val speed: Float, val size: Float, val color: Color, val spin: Float)

/**
 * Confetti burst drawn on a Canvas. Every time [trigger] increases, 48 particles
 * launch from the centre, arc under gravity and fade out over 1.2 s.
 */
@Composable
fun ConfettiBurst(trigger: Int, modifier: Modifier = Modifier) {
    if (NovaTheme.motion.reduced || trigger <= 0) return
    val palette = listOf(NovaTheme.colors.accent, NovaTheme.colors.sale, NovaTheme.colors.star, NovaTheme.colors.success, Color(0xFF4FA3E0))
    val particles = remember(trigger) {
        val random = Random(trigger)
        List(48) {
            Particle(
                angle = random.nextDouble(-PI, 0.0),
                speed = 0.5f + random.nextFloat() * 0.9f,
                size = 6f + random.nextFloat() * 8f,
                color = palette[random.nextInt(palette.size)],
                spin = random.nextFloat() * 720f - 360f,
            )
        }
    }
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) { progress.animateTo(1f, tween(1200, easing = LinearEasing)) }
    Canvas(modifier) {
        val t = progress.value
        if (t >= 1f) return@Canvas
        val origin = Offset(size.width / 2f, size.height * 0.6f)
        particles.forEach { p ->
            val distance = p.speed * size.minDimension * t
            val x = origin.x + (cos(p.angle) * distance).toFloat()
            val y = origin.y + (sin(p.angle) * distance).toFloat() + 900f * t * t
            val center = Offset(x, y)
            rotate(p.spin * t, pivot = center) {
                drawRect(
                    color = p.color.copy(alpha = 1f - t),
                    topLeft = Offset(center.x - p.size / 2, center.y - p.size / 4),
                    size = Size(p.size, p.size / 2),
                )
            }
        }
    }
}

/**
 * Success mark that draws itself: the ring sweeps 360° first, then the tick is
 * stroked in two segments, finished with a slight overshoot scale.
 */
@Composable
fun AnimatedCheckmark(modifier: Modifier = Modifier, color: Color = NovaTheme.colors.success, size: Dp = 96.dp) {
    val reduced = NovaTheme.motion.reduced
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    val pop = remember { Animatable(if (reduced) 1f else 0.85f) }
    LaunchedEffect(Unit) {
        if (reduced) return@LaunchedEffect
        progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        pop.animateTo(1f, NovaMotionSpec.bouncy())
    }
    Canvas(modifier.size(size).graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
        val stroke = this.size.minDimension * 0.07f
        val ring = (progress.value / 0.6f).coerceIn(0f, 1f)
        val tick = ((progress.value - 0.6f) / 0.4f).coerceIn(0f, 1f)
        drawCircle(color = color.copy(alpha = 0.12f * ring), radius = this.size.minDimension / 2f)
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * ring,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        val w = this.size.width
        val h = this.size.height
        val a = Offset(w * 0.28f, h * 0.52f)
        val b = Offset(w * 0.44f, h * 0.68f)
        val c = Offset(w * 0.74f, h * 0.36f)
        val first = (tick / 0.4f).coerceIn(0f, 1f)
        val second = ((tick - 0.4f) / 0.6f).coerceIn(0f, 1f)
        if (first > 0f) {
            drawLine(color, a, Offset(lerpFloat(a.x, b.x, first), lerpFloat(a.y, b.y, first)), strokeWidth = stroke, cap = StrokeCap.Round)
        }
        if (second > 0f) {
            drawLine(color, b, Offset(lerpFloat(b.x, c.x, second), lerpFloat(b.y, c.y, second)), strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}

/**
 * Swipe left to delete. The red backdrop deepens and the bin icon grows as the
 * row is dragged; past 35% of the width the row flies out and [onDelete] runs,
 * otherwise it springs back. A haptic tick marks the threshold.
 */
@Composable
fun SwipeToDelete(onDelete: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var width by remember { mutableStateOf(1f) }
    var armed by remember { mutableStateOf(false) }
    val threshold = width * 0.35f
    val progress = (-offset.value / threshold).coerceIn(0f, 1f)
    Box(modifier.onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }.clip(NovaShape.md)) {
        Box(
            Modifier.matchParentSize().background(NovaTheme.colors.danger.copy(alpha = 0.12f + 0.78f * progress)),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Icon(
                NovaIcons.Trash,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.padding(end = 28.dp).graphicsLayer {
                    val s = 0.7f + 0.5f * progress
                    scaleX = s
                    scaleY = s
                },
            )
        }
        Box(
            Modifier
                .graphicsLayer { translationX = offset.value }
                .background(NovaTheme.colors.background)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (-offset.value > width * 0.35f) {
                                    offset.animateTo(-width, tween(200))
                                    currentOnDelete()
                                    offset.snapTo(0f)
                                } else {
                                    offset.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f))
                                }
                                armed = false
                            }
                        },
                        onDragCancel = { scope.launch { offset.animateTo(0f) } },
                    ) { change, drag ->
                        change.consume()
                        scope.launch {
                            val next = (offset.value + drag).coerceIn(-width, 0f)
                            offset.snapTo(next)
                            val past = -next > width * 0.35f
                            if (past != armed) {
                                armed = past
                                if (past) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    }
                },
        ) { content() }
    }
}

/** Horizontal bar that animates to [fraction]; turns green when full. */
@Composable
fun AnimatedProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val animated by animateFloatAsState(fraction.coerceIn(0f, 1f), NovaTheme.motion.tween(700), label = "progress")
    val color = if (fraction >= 1f) NovaTheme.colors.success else NovaTheme.colors.accent
    Box(modifier.fillMaxWidth().height(height).clip(NovaShape.pill).background(NovaTheme.colors.line)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(animated).clip(NovaShape.pill).background(color))
    }
}

/**
 * The product page's primary action. On success it morphs from a full-width
 * pill into a circle with a tick, then expands back — the shopper sees the
 * add land without a dialog.
 */
@Composable
fun MorphingBagButton(
    text: String,
    added: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = NovaTheme.motion.reduced
    val expansion by animateFloatAsState(
        targetValue = if (added && !reduced) 0f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 300f),
        label = "bag-morph",
    )
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    val colors = NovaTheme.colors
    BoxWithConstraints(modifier.fillMaxWidth().heightIn(min = 56.dp), contentAlignment = Alignment.Center) {
        val collapsed = 56.dp
        val width = collapsed + (maxWidth - collapsed) * expansion
        Box(
            Modifier
                .width(width)
                .height(56.dp)
                .pressScale(interaction, 0.97f)
                .clip(NovaShape.pill)
                .background(if (!enabled) colors.accent.copy(alpha = 0.4f) else if (added) colors.success else colors.accent)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled && !added, role = Role.Button) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = added, label = "bag-content") { done ->
                if (done) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(NovaIcons.Check, contentDescription = "Added to bag", tint = colors.onAccent)
                        if (expansion > 0.6f) Text("  Added", color = colors.onAccent, style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(NovaIcons.Bag, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                        Text("  $text", color = colors.onAccent, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Expanding FAQ-style row: tap the header and the body unfolds with a size animation. */
@Composable
fun ExpandableRow(title: String, expanded: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    val rotation by animateFloatAsState(if (expanded) 90f else 0f, NovaTheme.motion.tween(240), label = "chevron")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(NovaShape.md)
            .background(NovaTheme.colors.surface)
            .clickable(onClick = onToggle)
            .padding(16.dp)
            .then(if (NovaTheme.motion.reduced) Modifier else Modifier.animateContentSize()),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(NovaIcons.Chevron, contentDescription = null, tint = NovaTheme.colors.muted, modifier = Modifier.graphicsLayer { rotationZ = rotation })
        }
        if (expanded) {
            Box(Modifier.padding(top = 8.dp)) { content() }
        }
    }
}
