package com.dev.novacart.feature.entry

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTextField
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.components.PagerIndicator
import com.dev.novacart.core.designsystem.components.pageOffset
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.designsystem.lerpFloat
import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CommercePolicy
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Copy and artwork for one onboarding page. */
private data class OnboardingPage(val kicker: String, val title: String, val body: String, val image: String)

private val onboardingPages = listOf(
    OnboardingPage("01 · DISCOVER", "Considered pieces.", "Clothing, footwear and objects chosen for how they live in a day — not how loud they look on a shelf.", MockCatalog.heroImage),
    OnboardingPage("02 · SAVE", "Keep what stays.", "Heart anything. Your wishlist, bag and recently viewed follow you across the app.", MockCatalog.categories[2].imageUrl),
    OnboardingPage("03 · CHECKOUT", "A calm checkout.", "Coupons, delivery dates and a clearly simulated payment. Nothing is ever charged.", MockCatalog.editorialImage),
)

/**
 * Brand splash. The dot scales in with an overshoot, then the wordmark rises
 * and the tagline fades in after it.
 */
@Composable
fun SplashScreen() {
    val reduced = NovaTheme.motion.reduced
    val dot = remember { Animatable(if (reduced) 1f else 0f) }
    val word = remember { Animatable(if (reduced) 1f else 0f) }
    val tag = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (reduced) return@LaunchedEffect
        dot.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        launch { word.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        delay(160)
        tag.animateTo(1f, tween(420))
    }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NovaTheme.colors.inverse, Color(0xFF2A2440)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        scaleX = lerpFloat(0.2f, 1f, dot.value)
                        scaleY = lerpFloat(0.2f, 1f, dot.value)
                        rotationZ = lerpFloat(-90f, 0f, dot.value)
                        alpha = dot.value
                    }
                    .clip(NovaShape.md)
                    .background(NovaTheme.colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("N", style = MaterialTheme.typography.headlineMedium, color = NovaTheme.colors.onAccent)
            }
            Text(
                "NOVACART",
                modifier = Modifier.padding(top = NovaSpace.lg).graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * 24f * density
                },
                color = NovaTheme.colors.onInverse,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                "A little more you.",
                modifier = Modifier.padding(top = NovaSpace.xs).graphicsLayer { alpha = tag.value },
                color = NovaTheme.colors.onInverse.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/** Shows the splash for a moment, then cross-fades (with a slight zoom-out) into [content]. */
@Composable
fun HoldSplash(reduced: Boolean, content: @Composable () -> Unit) {
    var hold by remember { mutableStateOf(true) }
    LaunchedEffect(reduced) {
        delay(if (reduced) 180 else 1300)
        hold = false
    }
    AnimatedContent(
        targetState = hold,
        transitionSpec = { fadeIn(tween(320)) togetherWith (fadeOut(tween(260)) + scaleOut(tween(260), targetScale = 1.08f)) },
        label = "splash",
    ) { showing ->
        if (showing) SplashScreen() else content()
    }
}

/**
 * Three-page onboarding. Photos sit in rounded frames that scale and parallax
 * with the swipe; copy fades and slides with page distance.
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(vertical = NovaSpace.lg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = NovaSpace.lg), verticalAlignment = Alignment.CenterVertically) {
            Text("NOVACART", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent, modifier = Modifier.weight(1f))
            if (pager.currentPage < onboardingPages.lastIndex) {
                Text(
                    "Skip",
                    modifier = Modifier.clip(NovaShape.pill).clickable(onClick = onDone).padding(NovaSpace.xs),
                    style = MaterialTheme.typography.titleMedium,
                    color = NovaTheme.colors.muted,
                )
            }
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
            val page = onboardingPages[index]
            Column(Modifier.fillMaxSize().padding(horizontal = NovaSpace.lg), verticalArrangement = Arrangement.Center) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = NovaSpace.lg)
                        .graphicsLayer {
                            val distance = pager.pageOffset(index).absoluteValue.coerceIn(0f, 1f)
                            val scale = lerpFloat(1f, 0.85f, distance)
                            scaleX = scale
                            scaleY = scale
                            rotationZ = pager.pageOffset(index) * 6f
                        }
                        .clip(NovaShape.xl),
                ) {
                    ProductImage(
                        page.image,
                        null,
                        Modifier.fillMaxSize().graphicsLayer {
                            translationX = pager.pageOffset(index) * size.width * 0.4f
                            scaleX = 1.25f
                            scaleY = 1.25f
                        },
                    )
                }
                Column(
                    Modifier.graphicsLayer {
                        val offset = pager.pageOffset(index)
                        alpha = 1f - offset.absoluteValue.coerceIn(0f, 1f)
                        translationX = offset * 120f * density
                    },
                ) {
                    Text(page.kicker, style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent)
                    Text(page.title, style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = NovaSpace.xs))
                    Text(page.body, style = MaterialTheme.typography.bodyLarge, color = NovaTheme.colors.muted, modifier = Modifier.padding(top = NovaSpace.sm))
                }
            }
        }
        PagerIndicator(onboardingPages.size, pager.currentPage, Modifier.padding(NovaSpace.lg))
        val last = pager.currentPage == onboardingPages.lastIndex
        Column(Modifier.padding(horizontal = NovaSpace.lg)) {
            NovaButton(
                text = if (last) "Start shopping" else "Continue",
                onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                testTag = NovaTags.OnboardingNext,
            )
            if (!last) NovaButton("Skip intro", onDone, style = NovaButtonStyle.Ghost, modifier = Modifier.padding(top = NovaSpace.xs))
        }
    }
}

/** Sign-in screen with demo and guest shortcuts. */
@Composable
fun SignInScreen(
    onCreate: () -> Unit,
    onForgot: () -> Unit,
    viewModel: SignInViewModel,
) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(NovaSpace.lg)) {
        Text("NOVACART", style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent, modifier = Modifier.enterRise(0))
        Text("Welcome back.", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = NovaSpace.md).enterRise(1))
        Text(
            "Sign in to a demo account or continue as a guest. Nothing here talks to a live identity provider.",
            color = NovaTheme.colors.muted,
            modifier = Modifier.padding(top = NovaSpace.sm).enterRise(2),
        )
        Spacer(Modifier.height(NovaSpace.xl))
        Column(Modifier.enterRise(3)) {
            NovaTextField(state.email, viewModel::onEmail, "Email", keyboard = KeyboardOptions(keyboardType = KeyboardType.Email))
            NovaTextField(state.password, viewModel::onPassword, "Password", password = true, keyboard = KeyboardOptions(keyboardType = KeyboardType.Password))
            Text(
                "Forgot password?",
                modifier = Modifier.align(Alignment.End).clip(NovaShape.pill).clickable(onClick = onForgot).padding(NovaSpace.xs),
                color = NovaTheme.colors.accent,
                style = MaterialTheme.typography.titleMedium,
            )
        }
        state.error?.let { Text(it, color = NovaTheme.colors.danger, modifier = Modifier.padding(top = NovaSpace.sm)) }
        Spacer(Modifier.height(NovaSpace.lg))
        Column(Modifier.enterRise(4), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            NovaButton("Sign in", viewModel::submit, enabled = !state.loading, loading = state.loading)
            NovaButton("Enter with demo account", viewModel::demo, style = NovaButtonStyle.Secondary, enabled = !state.loading, testTag = NovaTags.DemoSignIn)
            NovaButton("Continue as guest", viewModel::guest, style = NovaButtonStyle.Ghost, testTag = NovaTags.Guest)
        }
        Text(
            "Demo · ${CommercePolicy.DEMO_EMAIL} · ${CommercePolicy.DEMO_PASSWORD}",
            color = NovaTheme.colors.muted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = NovaSpace.sm),
        )
        Spacer(Modifier.height(NovaSpace.lg))
        NovaButton("Create an account", onCreate, style = NovaButtonStyle.Ghost)
    }
}

/** Account creation with an animated four-segment password strength meter. */
@Composable
fun SignUpScreen(onBack: () -> Unit, viewModel: SignUpViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = NovaSpace.lg)) {
        ScreenHeader("Create account", onBack = onBack)
        Text("Your account stays on this device until a real auth service is connected.", color = NovaTheme.colors.muted)
        Spacer(Modifier.height(NovaSpace.lg))
        NovaTextField(state.name, viewModel::onName, "Name")
        NovaTextField(state.email, viewModel::onEmail, "Email", keyboard = KeyboardOptions(keyboardType = KeyboardType.Email))
        NovaTextField(state.password, viewModel::onPassword, "Password", password = true)
        StrengthMeter(state.strength, visible = state.password.isNotEmpty())
        state.error?.let { Text(it, color = NovaTheme.colors.danger, modifier = Modifier.padding(top = NovaSpace.sm)) }
        Spacer(Modifier.height(NovaSpace.lg))
        NovaButton("Create account", viewModel::submit, enabled = !state.loading, loading = state.loading)
    }
}

/** Four bars that fill and change colour as the password gets stronger. */
@Composable
private fun StrengthMeter(strength: Int, visible: Boolean) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, NovaTheme.motion.tween(200), label = "meter")
    val labels = listOf("Too short", "Weak", "Fair", "Good", "Strong")
    val color by animateColorAsState(
        when (strength) {
            0, 1 -> NovaTheme.colors.danger
            2 -> NovaTheme.colors.star
            else -> NovaTheme.colors.success
        },
        label = "meter-color",
    )
    Column(Modifier.padding(top = NovaSpace.sm).graphicsLayer { this.alpha = alpha }) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { index ->
                val fill by animateFloatAsState(if (index < strength) 1f else 0f, NovaTheme.motion.tween(260), label = "bar")
                Box(Modifier.weight(1f).height(4.dp).clip(NovaShape.pill).background(NovaTheme.colors.line)) {
                    Box(Modifier.fillMaxWidth(fill).height(4.dp).clip(NovaShape.pill).background(color))
                }
            }
        }
        Text(labels[strength.coerceIn(0, 4)], style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.padding(top = 4.dp))
    }
}

/** Simulated password reset. */
@Composable
fun ForgotPasswordScreen(onBack: () -> Unit, viewModel: ForgotPasswordViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = NovaSpace.lg)) {
        ScreenHeader("Reset password", onBack = onBack)
        Text("Password reset is simulated. No email is sent.", color = NovaTheme.colors.muted)
        Spacer(Modifier.height(NovaSpace.lg))
        NovaTextField(state.email, viewModel::onEmail, "Email", keyboard = KeyboardOptions(keyboardType = KeyboardType.Email))
        state.message?.let {
            Text(
                it,
                modifier = Modifier.padding(top = NovaSpace.md).fillMaxWidth().clip(NovaShape.sm).background(NovaTheme.colors.accentSoft).padding(NovaSpace.md),
                color = NovaTheme.colors.ink,
            )
        }
        Spacer(Modifier.height(NovaSpace.lg))
        NovaButton("Request reset", viewModel::submit, enabled = !state.loading, loading = state.loading)
    }
}
