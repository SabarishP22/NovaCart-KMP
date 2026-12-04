package com.dev.novacart.feature.checkout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dev.novacart.core.designsystem.ChoiceCard
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaCard
import com.dev.novacart.core.designsystem.NovaChip
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTextField
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.SectionLabel
import com.dev.novacart.core.designsystem.SettingSwitch
import com.dev.novacart.core.designsystem.SimulatedBanner
import com.dev.novacart.core.designsystem.StepProgress
import com.dev.novacart.core.designsystem.SummaryLine
import com.dev.novacart.core.designsystem.components.AnimatedCheckmark
import com.dev.novacart.core.designsystem.components.AnimatedRupees
import com.dev.novacart.core.designsystem.components.ConfettiBurst
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.PaymentKind

/** Step 1 — address. */
@Composable
fun AddressSelectionScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (String) -> Unit,
    onNext: () -> Unit,
    viewModel: AddressSelectionViewModel,
) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Checkout", onBack = onBack)
        StepProgress(1, 4, "Where should it go?")
        if (state.addresses.isEmpty()) {
            EmptyState("No saved addresses", "Add one to continue.", "Add address", onAdd, NovaIcons.Pin)
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                itemsIndexed(state.addresses, key = { _, address -> address.id }) { index, address ->
                    Box(Modifier.enterRise(index)) {
                        ChoiceCard(
                            title = "${address.label}${if (address.isDefault) " · Default" else ""}",
                            body = "${address.fullName}\n${address.line1}, ${address.city} ${address.postalCode}",
                            selected = address.id == state.selectedId,
                            onClick = { viewModel.select(address.id) },
                            icon = NovaIcons.Pin,
                        )
                        NovaIconButton(NovaIcons.Edit, "Edit ${address.label}", { onEdit(address.id) }, Modifier.align(Alignment.TopEnd).padding(end = 36.dp))
                    }
                }
                item { NovaButton("Add a new address", onAdd, style = NovaButtonStyle.Ghost, icon = NovaIcons.Plus) }
            }
            NovaButton(
                "Deliver here",
                { if (viewModel.confirm()) onNext() },
                enabled = state.selectedId != null,
                modifier = Modifier.padding(NovaSpace.lg),
                testTag = NovaTags.CheckoutContinue,
            )
        }
    }
}

/** Add / edit address form with quick label chips and inline validation. */
@Composable
fun AddressEditorScreen(onBack: () -> Unit, viewModel: AddressEditorViewModel) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = NovaSpace.lg)) {
        ScreenHeader(if (state.isNew) "New address" else "Edit address", onBack = onBack)
        SectionLabel("Save as")
        Row(Modifier.padding(vertical = NovaSpace.sm), horizontalArrangement = Arrangement.spacedBy(NovaSpace.xs)) {
            listOf("Home", "Work", "Studio", "Other").forEach { label ->
                NovaChip(label, state.label == label, { viewModel.edit { it.copy(label = label) } })
            }
        }
        NovaTextField(state.name, { v -> viewModel.edit { it.copy(name = v) } }, "Full name", error = state.errors.fullName)
        NovaTextField(state.phone, { v -> viewModel.edit { it.copy(phone = v) } }, "Mobile", error = state.errors.phone, keyboard = KeyboardOptions(keyboardType = KeyboardType.Phone))
        NovaTextField(state.line1, { v -> viewModel.edit { it.copy(line1 = v) } }, "House no., street", error = state.errors.line1)
        NovaTextField(state.line2, { v -> viewModel.edit { it.copy(line2 = v) } }, "Area, landmark (optional)")
        Row(horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            NovaTextField(state.city, { v -> viewModel.edit { it.copy(city = v) } }, "City", error = state.errors.city, modifier = Modifier.weight(1f))
            NovaTextField(state.postal, { v -> viewModel.edit { it.copy(postal = v.filter { c -> c.isDigit() }.take(6)) } }, "PIN code", error = state.errors.postalCode, keyboard = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        NovaTextField(state.region, { v -> viewModel.edit { it.copy(region = v) } }, "State", error = state.errors.state)
        SettingSwitch("Make this my default address", state.makeDefault, { v -> viewModel.edit { it.copy(makeDefault = v) } })
        NovaButton("Save address", viewModel::save, loading = state.saving, modifier = Modifier.padding(vertical = NovaSpace.lg))
    }
}

/** Step 2 — delivery speed, each with its arrival date. */
@Composable
fun DeliveryScreen(onBack: () -> Unit, onNext: () -> Unit, viewModel: DeliveryViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Checkout", onBack = onBack)
        StepProgress(2, 4, "How soon?")
        Column(Modifier.weight(1f).padding(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            state.choices.forEachIndexed { index, choice ->
                val price = if (choice.option.id == "standard") "${formatRupees(choice.option.price)}*" else formatRupees(choice.option.price)
                ChoiceCard(
                    title = choice.option.name,
                    body = "Arrives ${choice.arrives} · ${choice.option.detail}",
                    selected = state.selectedId == choice.option.id,
                    onClick = { viewModel.select(choice.option.id) },
                    icon = NovaIcons.Truck,
                    trailing = price,
                    modifier = Modifier.enterRise(index),
                )
            }
            Text("*Standard delivery is free when your bag is over ${formatRupees(500_000)}.", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted)
        }
        NovaButton("Continue to payment", onNext, modifier = Modifier.padding(NovaSpace.lg), testTag = NovaTags.CheckoutContinue)
    }
}

/** Step 3 — payment method. */
@Composable
fun PaymentScreen(onBack: () -> Unit, onNext: () -> Unit, viewModel: PaymentViewModel) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Checkout", onBack = onBack)
        StepProgress(3, 4, "How would you like to pay?")
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
            item { SimulatedBanner() }
            itemsIndexed(state.methods, key = { _, method -> method.id }) { index, method ->
                ChoiceCard(
                    title = method.label,
                    body = method.detail,
                    selected = state.selectedId == method.id,
                    onClick = { viewModel.select(method.id) },
                    icon = when (method.kind) {
                        PaymentKind.SimulatedCard, PaymentKind.SimulatedNetBanking -> NovaIcons.Card
                        PaymentKind.SimulatedUpi -> NovaIcons.Bolt
                        PaymentKind.SimulatedWallet -> NovaIcons.Gift
                        PaymentKind.SimulatedCod -> NovaIcons.Truck
                    },
                    modifier = Modifier.enterRise(index),
                )
            }
        }
        NovaButton("Review order", onNext, modifier = Modifier.padding(NovaSpace.lg), testTag = NovaTags.CheckoutContinue)
    }
}

/** Step 4 — review, coupon, acknowledgement and place order. */
@Composable
fun ReviewScreen(onBack: () -> Unit, onOffers: () -> Unit, onSuccess: (String) -> Unit, viewModel: ReviewViewModel) {
    val state by viewModel.state.collectAsState()
    val summary = state.summary
    val quote = summary.quote
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Checkout", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).imePadding()) {
            StepProgress(4, 4, "Review and place order")
            Column(Modifier.padding(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.md)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(NovaSpace.xs)) {
                    items(summary.lines, key = { it.lineId }) { line ->
                        Box {
                            ProductImage(line.product.images.firstOrNull(), line.product.name, Modifier.size(64.dp).clip(NovaShape.sm))
                            if (line.quantity > 1) {
                                Text(
                                    "×${line.quantity}",
                                    modifier = Modifier.align(Alignment.BottomEnd).background(NovaTheme.colors.inverse, NovaShape.pill).padding(horizontal = 6.dp),
                                    color = NovaTheme.colors.onInverse,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
                NovaCard {
                    ReviewRow(NovaIcons.Pin, "Deliver to", summary.address?.summary ?: "Choose an address")
                    ReviewRow(NovaIcons.Truck, "Delivery", summary.delivery?.let { "${it.name} · ${it.detail}" }.orEmpty())
                    ReviewRow(NovaIcons.Card, "Payment", summary.payment?.label.orEmpty())
                }
                CouponBox(state, onOffers, viewModel)
                NovaCard {
                    SummaryLine("Subtotal (${summary.itemCount} items)", formatRupees(quote.subtotal))
                    AnimatedVisibility(quote.discount > 0) {
                        SummaryLine("Coupon discount", "−${formatRupees(quote.discount)}", valueColor = NovaTheme.colors.success)
                    }
                    SummaryLine("Delivery", if (quote.delivery == 0L) "Free" else formatRupees(quote.delivery))
                    Row(Modifier.fillMaxWidth().padding(top = NovaSpace.xs), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleLarge)
                        AnimatedRupees(quote.total, MaterialTheme.typography.titleLarge)
                    }
                }
                SimulatedBanner()
                Row(
                    Modifier.fillMaxWidth().clip(NovaShape.sm).clickable { viewModel.acknowledge(!summary.draft.acknowledgeSimulated) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        summary.draft.acknowledgeSimulated,
                        viewModel::acknowledge,
                        colors = CheckboxDefaults.colors(checkedColor = NovaTheme.colors.accent),
                    )
                    Text("I understand this payment is simulated.")
                }
                AnimatedContent(state.error, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "error") { message ->
                    if (message != null) Text(message, color = NovaTheme.colors.danger)
                }
            }
        }
        NovaButton(
            if (state.placing) "Processing payment…" else "Place order · ${formatRupees(quote.total)}",
            { viewModel.place(onSuccess) },
            enabled = !state.placing,
            loading = state.placing,
            icon = NovaIcons.Shield,
            modifier = Modifier.padding(NovaSpace.lg),
            testTag = NovaTags.PlaceOrder,
        )
    }
}

/** Icon + label + value row inside the review card. */
@Composable
private fun ReviewRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = NovaSpace.xs), verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = NovaTheme.colors.accent, modifier = Modifier.size(20.dp))
        Column(Modifier.padding(start = NovaSpace.sm)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = NovaTheme.colors.muted)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Promo entry: shows the applied coupon as a chip, or a field plus a link to all offers. */
@Composable
private fun CouponBox(state: ReviewUiState, onOffers: () -> Unit, viewModel: ReviewViewModel) {
    val quote = state.summary.quote
    NovaCard {
        AnimatedContent(targetState = quote.promoApplied, label = "coupon") { applied ->
            if (applied) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(NovaIcons.Tag, contentDescription = null, tint = NovaTheme.colors.success)
                    Column(Modifier.weight(1f).padding(horizontal = NovaSpace.sm)) {
                        Text(quote.promoLabel.orEmpty(), style = MaterialTheme.typography.titleMedium, color = NovaTheme.colors.success)
                        Text(
                            if (quote.discount > 0) "You save ${formatRupees(quote.discount)}" else "Delivery fee waived",
                            style = MaterialTheme.typography.bodySmall,
                            color = NovaTheme.colors.muted,
                        )
                    }
                    NovaIconButton(NovaIcons.Close, "Remove coupon", viewModel::clearPromo)
                }
            } else {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NovaSpace.sm)) {
                        NovaTextField(state.summary.draft.promoInput, viewModel::onPromo, "Coupon code", modifier = Modifier.weight(1f))
                        NovaButton("Apply", viewModel::applyPromo, style = NovaButtonStyle.Secondary, modifier = Modifier.weight(0.5f))
                    }
                    quote.promoMessage?.let { Text(it, color = NovaTheme.colors.danger, style = MaterialTheme.typography.bodySmall) }
                    Text(
                        "VIEW ALL OFFERS",
                        modifier = Modifier.padding(top = NovaSpace.xs).clip(NovaShape.pill).clickable(onClick = onOffers).padding(vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = NovaTheme.colors.accent,
                    )
                }
            }
        }
    }
}

/** Order placed: self-drawing checkmark, confetti and a staggered summary. */
@Composable
fun ConfirmationScreen(onContinue: () -> Unit, onViewOrder: (String) -> Unit, viewModel: ConfirmationViewModel) {
    val state by viewModel.state.collectAsState()
    val order = state.order
    var confetti by remember { mutableStateOf(0) }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        confetti = 1
        glow.animateTo(1f, tween(900))
    }
    Box(Modifier.fillMaxSize().testTag(NovaTags.Confirmation)) {
        Column(
            Modifier.fillMaxSize().padding(NovaSpace.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedCheckmark(size = 112.dp)
            Text("Order confirmed", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = NovaSpace.lg).enterRise(3))
            Text(
                "Thank you! A simulated payment was approved — reference ${order?.paymentReference ?: "SIM"}.",
                color = NovaTheme.colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = NovaSpace.sm).enterRise(4),
            )
            NovaCard(Modifier.padding(top = NovaSpace.lg).enterRise(5).graphicsLayer { alpha = 0.4f + 0.6f * glow.value }) {
                SummaryLine("Order", order?.id.orEmpty(), emphasis = true)
                SummaryLine("Items", "${order?.items?.sumOf { it.quantity } ?: 0}")
                SummaryLine("Total paid", order?.let { formatRupees(it.total) }.orEmpty())
                SummaryLine("Delivery", order?.deliveryName.orEmpty())
            }
            NovaButton("Track order", { order?.let { onViewOrder(it.id) } }, style = NovaButtonStyle.Secondary, icon = NovaIcons.Truck, modifier = Modifier.padding(top = NovaSpace.xl).enterRise(6), testTag = NovaTags.ViewOrder)
            NovaButton("Continue shopping", onContinue, modifier = Modifier.padding(top = NovaSpace.sm).enterRise(7))
        }
        ConfettiBurst(confetti, Modifier.fillMaxSize())
    }
}
