package com.dev.novacart.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Stable test tags used by UI tests and accessibility tooling. */
object NovaTags {
    const val Home = "home_screen"
    const val OnboardingNext = "onboarding_next"
    const val DemoSignIn = "demo_sign_in"
    const val Guest = "continue_guest"
    const val AddToBag = "add_to_bag"
    const val CartTab = "tab_cart"
    const val HomeTab = "tab_home"
    const val Checkout = "checkout"
    const val CheckoutContinue = "checkout_continue"
    const val PlaceOrder = "place_order"
    const val Confirmation = "order_confirmation"
    const val ViewOrder = "view_order"
    const val Orders = "orders_screen"
    const val QuantityPlus = "qty_plus"

    /** Tag for a product card. */
    fun product(id: String) = "product_$id"
}

/** Visual weight of a [NovaButton]. */
enum class NovaButtonStyle { Primary, Secondary, Ghost }

/** Full-width button with press feedback, optional leading icon and loading spinner. */
@Composable
fun NovaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    style: NovaButtonStyle = NovaButtonStyle.Primary,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    val colors = NovaTheme.colors
    val container = when (style) {
        NovaButtonStyle.Primary -> colors.accent
        NovaButtonStyle.Secondary -> colors.inverse
        NovaButtonStyle.Ghost -> Color.Transparent
    }
    val content = when (style) {
        NovaButtonStyle.Primary -> colors.onAccent
        NovaButtonStyle.Secondary -> colors.onInverse
        NovaButtonStyle.Ghost -> colors.ink
    }
    val border = if (style == NovaButtonStyle.Ghost) colors.line else Color.Transparent
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .fillMaxWidth()
            .pressScale(interaction, 0.97f)
            .heightIn(min = 52.dp)
            .clip(NovaShape.sm)
            .background(if (enabled) container else container.copy(alpha = 0.4f))
            .border(1.dp, border, NovaShape.sm)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled && !loading, role = Role.Button, onClick = onClick)
            .padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading && !NovaTheme.motion.reduced) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = content, strokeWidth = 2.dp)
            Spacer(Modifier.width(NovaSpace.sm))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(NovaSpace.xs))
        }
        Text(text, color = content, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 48dp circular icon button, the minimum touch target on both platforms. */
@Composable
fun NovaIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NovaTheme.colors.ink,
    testTag: String? = null,
) {
    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint)
    }
}

/** Icon button with a numeric badge that pops whenever the count changes. */
@Composable
fun BadgedIconButton(icon: ImageVector, contentDescription: String, count: Int, onClick: () -> Unit) {
    Box {
        NovaIconButton(icon, contentDescription, onClick)
        if (count > 0) {
            Text(
                if (count > 9) "9+" else "$count",
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .popOnChange(count)
                    .background(NovaTheme.colors.accent, CircleShape)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                color = NovaTheme.colors.onAccent,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** Outlined text field themed for NovaCart, with inline error text and an optional show/hide toggle. */
@Composable
fun NovaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    actions: KeyboardActions = KeyboardActions.Default,
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    var visible by remember { mutableStateOf(false) }
    val colors = NovaTheme.colors
    Column(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(label) },
            singleLine = singleLine,
            minLines = minLines,
            isError = error != null,
            supportingText = error?.let { message -> { Text(message) } },
            visualTransformation = if (password && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = keyboard,
            keyboardActions = actions,
            trailingIcon = if (password) {
                {
                    Text(
                        if (visible) "Hide" else "Show",
                        modifier = Modifier.clickable { visible = !visible }.padding(horizontal = NovaSpace.sm),
                        color = NovaTheme.colors.accent,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                null
            },
            shape = NovaShape.sm,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.line,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                cursorColor = colors.accent,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink,
            ),
        )
    }
}

/** Top bar used by pushed screens: back button, title and an optional trailing slot. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    end: @Composable (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) NovaBackButton(onBack) else Spacer(Modifier.width(NovaSpace.md))
        Text(
            title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (end != null) end() else Spacer(Modifier.width(NovaSpace.md))
    }
}

/** Standard back arrow. */
@Composable
fun NovaBackButton(onClick: () -> Unit) {
    NovaIconButton(NovaIcons.Back, "Back", onClick)
}

/** Section title with an optional trailing text action such as "View all". */
@Composable
fun SectionHeader(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    leading: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(leading, contentDescription = null, tint = NovaTheme.colors.sale, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(title, modifier = Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
        trailing?.invoke()
        if (action != null && onAction != null) {
            Text(
                action.uppercase(),
                modifier = Modifier.clip(NovaShape.pill).clickable(onClick = onAction).padding(NovaSpace.xs),
                style = MaterialTheme.typography.labelLarge,
                color = NovaTheme.colors.accent,
            )
        }
    }
}

/** Small uppercase label for groups inside a screen. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = NovaTheme.colors.accent, modifier = modifier)
}

/** Friendly empty screen with a gently floating icon and an optional call to action. */
@Composable
fun EmptyState(
    title: String,
    body: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    icon: ImageVector = NovaIcons.Bag,
) {
    val reduced = NovaTheme.motion.reduced
    val float = rememberInfiniteTransition(label = "empty-float")
    val offset by float.animateFloat(
        initialValue = 0f,
        targetValue = if (reduced) 0f else -8f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "empty-offset",
    )
    Column(
        Modifier.fillMaxWidth().padding(NovaSpace.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .graphicsLayer { translationY = offset * density }
                .size(88.dp)
                .clip(CircleShape)
                .background(NovaTheme.colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = NovaTheme.colors.accent, modifier = Modifier.size(36.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = NovaSpace.lg), textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = NovaTheme.colors.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = NovaSpace.xs),
        )
        if (action != null && onAction != null) {
            Spacer(Modifier.height(NovaSpace.lg))
            NovaButton(action, onAction, style = NovaButtonStyle.Secondary)
        }
    }
}

/** Error panel with a retry button. */
@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(NovaSpace.xxl), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(NovaIcons.Refresh, contentDescription = null, tint = NovaTheme.colors.danger, modifier = Modifier.size(36.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = NovaSpace.md))
        Spacer(Modifier.height(NovaSpace.lg))
        NovaButton("Try again", onRetry, style = NovaButtonStyle.Secondary)
    }
}

/** Skeleton block with a sweeping shimmer. */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Box(modifier.clip(NovaShape.md).background(brush))
}

/** Skeleton layout shown while the catalog loads: a hero and a two-column grid. */
@Composable
fun LoadingGrid(modifier: Modifier = Modifier) {
    Column(modifier.padding(NovaSpace.md), verticalArrangement = Arrangement.spacedBy(NovaSpace.md)) {
        ShimmerBox(Modifier.fillMaxWidth().height(56.dp))
        ShimmerBox(Modifier.fillMaxWidth().height(220.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(NovaSpace.md)) {
            repeat(4) { ShimmerBox(Modifier.weight(1f).height(72.dp)) }
        }
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(NovaSpace.md)) {
                ShimmerBox(Modifier.weight(1f).height(240.dp))
                ShimmerBox(Modifier.weight(1f).height(240.dp))
            }
        }
    }
}

/** Selectable card used for addresses, delivery speeds and payment methods. Lifts when selected. */
@Composable
fun ChoiceCard(
    title: String,
    body: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: String? = null,
) {
    val border by animateColorAsState(if (selected) NovaTheme.colors.accent else NovaTheme.colors.line, label = "choice")
    val background by animateColorAsState(if (selected) NovaTheme.colors.accentSoft else NovaTheme.colors.surface, label = "choice-bg")
    val lift by animateFloatAsState(if (selected && !NovaTheme.motion.reduced) 1f else 0.985f, spring(dampingRatio = 0.7f, stiffness = 380f), label = "choice-lift")
    Row(
        modifier
            .graphicsLayer { scaleX = lift; scaleY = lift }
            .fillMaxWidth()
            .clip(NovaShape.md)
            .background(background)
            .border(if (selected) 1.5.dp else 1.dp, border, NovaShape.md)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(NovaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (selected) NovaTheme.colors.accent else NovaTheme.colors.muted)
            Spacer(Modifier.width(NovaSpace.md))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = NovaTheme.colors.muted, modifier = Modifier.padding(top = 2.dp))
        }
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = NovaSpace.sm))
        }
        RadioDot(selected, Modifier.padding(start = NovaSpace.sm))
    }
}

/** Animated radio indicator: the inner dot springs in when selected. */
@Composable
fun RadioDot(selected: Boolean, modifier: Modifier = Modifier) {
    val inner by animateFloatAsState(if (selected) 1f else 0f, NovaMotionSpec.bouncy(), label = "radio")
    Box(
        modifier.size(22.dp).clip(CircleShape).border(2.dp, if (selected) NovaTheme.colors.accent else NovaTheme.colors.line, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(10.dp).graphicsLayer { scaleX = inner; scaleY = inner }.clip(CircleShape).background(NovaTheme.colors.accent))
    }
}

/** Checkout step indicator: segments fill as the shopper advances. */
@Composable
fun StepProgress(step: Int, total: Int, label: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = NovaSpace.lg, vertical = NovaSpace.sm)) {
        Text("STEP $step OF $total", style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.accent)
        Text(label, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp).semantics { heading() })
        Row(Modifier.fillMaxWidth().padding(top = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { index ->
                val active = index < step
                val fraction by animateFloatAsState(if (active) 1f else 0.25f, NovaTheme.motion.tween(320), label = "step")
                Box(Modifier.weight(1f).height(4.dp).clip(NovaShape.pill).background(NovaTheme.colors.accent.copy(alpha = fraction)))
            }
        }
    }
}

/** A label/value row in a price summary. */
@Composable
fun SummaryLine(label: String, value: String, emphasis: Boolean = false, valueColor: Color = NovaTheme.colors.ink) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (emphasis) NovaTheme.colors.ink else NovaTheme.colors.muted, style = if (emphasis) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
        Text(value, color = valueColor, style = if (emphasis) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge)
    }
}

/** Reminder that payments are simulated. */
@Composable
fun SimulatedBanner(text: String = "Payment is simulated. No card details are collected and nothing is charged.") {
    Row(
        Modifier.fillMaxWidth().clip(NovaShape.sm).background(NovaTheme.colors.accentSoft).padding(NovaSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NovaIcons.Shield, contentDescription = null, tint = NovaTheme.colors.accent)
        Text(text, color = NovaTheme.colors.ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = NovaSpace.sm))
    }
}

/** A titled switch row for settings. */
@Composable
fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit, detail: String? = null) {
    Row(
        Modifier.fillMaxWidth().clip(NovaShape.sm).clickable { onChange(!checked) }.padding(vertical = NovaSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = NovaTheme.colors.accent, checkedThumbColor = NovaTheme.colors.onAccent),
        )
    }
}

/** Rounded surface card used to group content. */
@Composable
fun NovaCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(NovaShape.md)
            .background(NovaTheme.colors.surface)
            .border(1.dp, NovaTheme.colors.line, NovaShape.md)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(NovaSpace.md),
    ) { content() }
}

/** Tappable list row with a leading icon, optional badge and a chevron. */
@Composable
fun NavRow(label: String, icon: ImageVector, onClick: () -> Unit, badge: Int = 0, detail: String? = null) {
    Row(
        Modifier.fillMaxWidth().clip(NovaShape.sm).clickable(onClick = onClick).padding(vertical = NovaSpace.md, horizontal = NovaSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(NovaTheme.colors.surfaceAlt), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = NovaTheme.colors.ink, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
        }
        if (badge > 0) {
            Text(
                "$badge",
                modifier = Modifier.popOnChange(badge).background(NovaTheme.colors.accent, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                color = NovaTheme.colors.onAccent,
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.width(NovaSpace.xs))
        }
        Icon(NovaIcons.Chevron, contentDescription = null, tint = NovaTheme.colors.muted)
    }
}

/** Bottom navigation with a spring-driven selection pill and a popping bag badge. */
@Composable
fun NovaBottomBar(
    selected: String,
    cartCount: Int,
    wishlistCount: Int,
    onSelect: (String) -> Unit,
) {
    val items = listOf(
        "Home" to NovaIcons.Home,
        "Categories" to NovaIcons.Grid,
        "Wishlist" to NovaIcons.Heart,
        "Cart" to NovaIcons.Bag,
        "Profile" to NovaIcons.Person,
    )
    val selectedIndex = items.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val reduced = NovaTheme.motion.reduced
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .background(NovaTheme.colors.surface)
            .border(width = 1.dp, color = NovaTheme.colors.line)
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        val tabWidth = maxWidth / items.size
        val indicator by animateDpAsState(
            targetValue = tabWidth * selectedIndex,
            animationSpec = if (reduced) snap() else spring(dampingRatio = 0.72f, stiffness = 380f),
            label = "tab-indicator",
        )
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .offset(x = indicator)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .clip(NovaShape.pill)
                    .background(NovaTheme.colors.accentSoft),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            items.forEach { (label, icon) ->
                val isSelected = selected == label
                val tint by animateColorAsState(if (isSelected) NovaTheme.colors.accent else NovaTheme.colors.muted, label = "tab")
                val iconScale by animateFloatAsState(if (isSelected && !reduced) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = 420f), label = "tab-icon")
                val tag = when (label) {
                    "Cart" -> NovaTags.CartTab
                    "Home" -> NovaTags.HomeTab
                    else -> "tab_${label.lowercase()}"
                }
                Column(
                    Modifier
                        .testTag(tag)
                        .weight(1f)
                        .clip(NovaShape.sm)
                        .clickable(role = Role.Tab, onClick = { onSelect(label) })
                        .padding(vertical = 6.dp)
                        .semantics {
                            contentDescription = when (label) {
                                "Cart" -> "Cart, $cartCount items"
                                "Wishlist" -> "Wishlist, $wishlistCount saved"
                                else -> label
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        Icon(
                            if (label == "Wishlist" && wishlistCount > 0) NovaIcons.HeartFilled else icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
                        )
                        if (label == "Cart" && cartCount > 0) {
                            Text(
                                if (cartCount > 9) "9+" else "$cartCount",
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 6.dp, y = (-4).dp)
                                    .popOnChange(cartCount, peak = 1.5f)
                                    .background(NovaTheme.colors.accent, CircleShape)
                                    .padding(horizontal = 4.dp),
                                color = NovaTheme.colors.onAccent,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    Text(label, color = tint, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

/** Pill-shaped filter chip whose colours cross-fade on selection. */
@Composable
fun NovaChip(label: String, selected: Boolean, onClick: () -> Unit, leading: ImageVector? = null) {
    val bg by animateColorAsState(if (selected) NovaTheme.colors.inverse else NovaTheme.colors.surface, label = "chip")
    val fg by animateColorAsState(if (selected) NovaTheme.colors.onInverse else NovaTheme.colors.ink, label = "chip-fg")
    Row(
        Modifier
            .clip(NovaShape.pill)
            .background(bg)
            .border(1.dp, if (selected) NovaTheme.colors.inverse else NovaTheme.colors.line, NovaShape.pill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            Icon(leading, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = fg, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Bottom padding for scrollable screens. */
val ScreenPadding = PaddingValues(bottom = NovaSpace.xxl)
