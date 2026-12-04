package com.dev.novacart.core.designsystem

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Semantic colour tokens. Screens use these names, never raw hex values. */
@Immutable
data class NovaColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val imageWell: Color,
    val danger: Color,
    val success: Color,
    val inverse: Color,
    val onInverse: Color,
    val sale: Color,
    val star: Color,
    val isDark: Boolean,
)

private val LightColors = NovaColors(
    background = Color(0xFFF3F0EA),
    surface = Color(0xFFFFFCF8),
    surfaceAlt = Color(0xFFE8E2D8),
    ink = Color(0xFF1C1A17),
    muted = Color(0xFF6F6A63),
    line = Color(0xFFE2DBD1),
    accent = Color(0xFF5C49C8),
    accentSoft = Color(0xFFE6E1F8),
    onAccent = Color(0xFFFFFCF8),
    imageWell = Color(0xFFE6E0D6),
    danger = Color(0xFF8E3A3A),
    success = Color(0xFF2C6B4A),
    inverse = Color(0xFF1C1A17),
    onInverse = Color(0xFFF6F3EE),
    sale = Color(0xFFC2410C),
    star = Color(0xFFD99A1E),
    isDark = false,
)

private val DarkColors = NovaColors(
    background = Color(0xFF121110),
    surface = Color(0xFF1C1B19),
    surfaceAlt = Color(0xFF2A2724),
    ink = Color(0xFFF6F3EE),
    muted = Color(0xFFB7B1A8),
    line = Color(0xFF34312C),
    accent = Color(0xFFC0B2FF),
    accentSoft = Color(0xFF2C2744),
    onAccent = Color(0xFF1C1A17),
    imageWell = Color(0xFF2A2724),
    danger = Color(0xFFF0B4B4),
    success = Color(0xFF9ED6B8),
    inverse = Color(0xFFF6F3EE),
    onInverse = Color(0xFF1C1A17),
    sale = Color(0xFFFF9B6A),
    star = Color(0xFFF2C14E),
    isDark = true,
)

/** Motion policy for the whole app. When [reduced] is true, animations snap instead of moving. */
@Immutable
data class MotionPolicy(val reduced: Boolean) {
    /** A tween that collapses to a snap under reduced motion. */
    fun <T> tween(durationMillis: Int): AnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis, easing = FastOutSlowInEasing)
}

/** 4-point spacing scale. */
object NovaSpace {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Corner radius scale. */
object NovaShape {
    val sm = RoundedCornerShape(12.dp)
    val md = RoundedCornerShape(18.dp)
    val lg = RoundedCornerShape(28.dp)
    val pill = RoundedCornerShape(999.dp)
    val xl = RoundedCornerShape(32.dp)
}

private val NovaTypography = Typography(
    displayMedium = TextStyle(fontSize = 48.sp, lineHeight = 52.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.2).sp),
    displaySmall = TextStyle(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.8).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.2.sp),
)

private val LocalNovaColors = staticCompositionLocalOf { LightColors }
private val LocalNovaMotion = staticCompositionLocalOf { MotionPolicy(reduced = false) }

/** Accessors for the current colour tokens and motion policy. */
object NovaTheme {
    val colors: NovaColors
        @Composable get() = LocalNovaColors.current
    val motion: MotionPolicy
        @Composable get() = LocalNovaMotion.current
}

/** Root theme: provides NovaCart tokens and a matching Material 3 colour scheme. */
@Composable
fun NovaTheme(
    dark: Boolean,
    reducedMotion: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.muted,
            outline = colors.line,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = colors.onAccent,
            background = colors.background,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceAlt,
            onSurfaceVariant = colors.muted,
            outline = colors.line,
            error = colors.danger,
        )
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalNovaColors provides colors,
        LocalNovaMotion provides MotionPolicy(reducedMotion),
    ) {
        MaterialTheme(colorScheme = scheme, typography = NovaTypography, content = content)
    }
}
