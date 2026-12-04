package com.dev.novacart.feature.offers

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaButtonStyle
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ScreenHeader
import com.dev.novacart.core.designsystem.components.AnimatedProgressBar
import com.dev.novacart.core.designsystem.enterRise
import com.dev.novacart.core.presentation.CollectMessages
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.model.CouponOffer
import com.dev.novacart.domain.model.CouponType
import com.dev.novacart.domain.usecase.ApplyCouponUseCase
import com.dev.novacart.domain.usecase.ObserveCouponsUseCase
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Offers screen state. */
data class OffersUiState(val offers: List<CouponOffer> = emptyList())

/** Lists coupons and applies one to the checkout draft. */
class OffersViewModel(
    observeCoupons: ObserveCouponsUseCase,
    private val applyCoupon: ApplyCouponUseCase,
) : NovaViewModel() {
    val state: StateFlow<OffersUiState> = observeCoupons().map { OffersUiState(it) }.stateInVm(OffersUiState())

    /** Applies or removes [offer]'s code. */
    fun toggle(offer: CouponOffer) {
        viewModelScope.launch {
            if (offer.applied) {
                applyCoupon.clear()
                showMessage("${offer.coupon.code} removed.")
            } else {
                applyCoupon(offer.coupon.code)
                showMessage("${offer.coupon.code} will be applied at checkout.")
            }
        }
    }
}

/** Ticket shape: a rounded card with semicircle notches cut into both sides. */
private fun ticketShape(notch: Float, corner: Float): Shape = GenericShape { size, _ ->
    val mid = size.height / 2f
    moveTo(corner, 0f)
    lineTo(size.width - corner, 0f)
    arcTo(Rect(size.width - 2 * corner, 0f, size.width, 2 * corner), 270f, 90f, false)
    lineTo(size.width, mid - notch)
    arcTo(Rect(size.width - notch, mid - notch, size.width + notch, mid + notch), 270f, -180f, false)
    lineTo(size.width, size.height - corner)
    arcTo(Rect(size.width - 2 * corner, size.height - 2 * corner, size.width, size.height), 0f, 90f, false)
    lineTo(corner, size.height)
    arcTo(Rect(0f, size.height - 2 * corner, 2 * corner, size.height), 90f, 90f, false)
    lineTo(0f, mid + notch)
    arcTo(Rect(-notch, mid - notch, notch, mid + notch), 90f, -180f, false)
    lineTo(0f, corner)
    arcTo(Rect(0f, 0f, 2 * corner, 2 * corner), 180f, 90f, false)
    close()
}

/** Coupon tickets. Eligible coupons come first; others show progress toward their minimum. */
@Composable
fun OffersScreen(onBack: () -> Unit, viewModel: OffersViewModel) {
    val state by viewModel.state.collectAsState()
    CollectMessages(viewModel)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Offers & coupons", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(NovaSpace.lg), verticalArrangement = Arrangement.spacedBy(NovaSpace.md)) {
            item {
                Text("Codes apply at checkout. Only one coupon can be used per order.", color = NovaTheme.colors.muted)
            }
            itemsIndexed(state.offers, key = { _, offer -> offer.coupon.code }) { index, offer ->
                CouponTicket(offer, { viewModel.toggle(offer) }, Modifier.animateItem().enterRise(index))
            }
        }
    }
}

/** One coupon ticket with a coloured stub, details and an apply/remove action. */
@Composable
private fun CouponTicket(offer: CouponOffer, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val shape = ticketShape(notch = 28f, corner = 40f)
    val border by animateColorAsState(if (offer.applied) NovaTheme.colors.success else NovaTheme.colors.line, label = "ticket")
    val lift by animateFloatAsState(if (offer.applied && !NovaTheme.motion.reduced) 1.02f else 1f, label = "ticket-lift")
    val coupon = offer.coupon
    Row(
        modifier
            .graphicsLayer { scaleX = lift; scaleY = lift; alpha = if (offer.eligible) 1f else 0.85f }
            .fillMaxWidth()
            .height(150.dp)
            .clip(shape)
            .background(NovaTheme.colors.surface)
            .border(if (offer.applied) 2.dp else 1.dp, border, shape),
    ) {
        Box(
            Modifier.width(96.dp).fillMaxHeight().background(if (offer.eligible) NovaTheme.colors.sale else NovaTheme.colors.muted),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when (coupon.type) {
                        CouponType.Percent -> "${coupon.value}%"
                        CouponType.Flat -> formatRupees(coupon.value)
                        CouponType.FreeDelivery -> "FREE"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Text(if (coupon.type == CouponType.FreeDelivery) "DELIVERY" else "OFF", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            }
        }
        Column(Modifier.weight(1f).padding(NovaSpace.md), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    coupon.code,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.border(1.dp, NovaTheme.colors.line, androidx.compose.foundation.shape.RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                )
                if (offer.applied) {
                    Icon(NovaIcons.Check, contentDescription = "Applied", tint = NovaTheme.colors.success, modifier = Modifier.padding(start = NovaSpace.xs))
                }
            }
            Text(coupon.description, style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.muted, maxLines = 2)
            if (offer.eligible) {
                NovaButton(
                    if (offer.applied) "Remove" else "Apply",
                    onToggle,
                    style = if (offer.applied) NovaButtonStyle.Ghost else NovaButtonStyle.Secondary,
                )
            } else {
                Column {
                    Text("Add ${formatRupees(offer.shortfall)} more to unlock", style = MaterialTheme.typography.bodySmall, color = NovaTheme.colors.sale)
                    val target = coupon.minSubtotal.coerceAtLeast(1)
                    AnimatedProgressBar(((target - offer.shortfall).toFloat() / target), Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}
