package com.dev.novacart.feature.cart

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.designsystem.EmptyState
import com.dev.novacart.core.designsystem.HeartButton
import com.dev.novacart.core.designsystem.NovaButton
import com.dev.novacart.core.designsystem.NovaIconButton
import com.dev.novacart.core.designsystem.NovaIcons
import com.dev.novacart.core.designsystem.NovaShape
import com.dev.novacart.core.designsystem.NovaSpace
import com.dev.novacart.core.designsystem.NovaTags
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.designsystem.ProductImage
import com.dev.novacart.core.designsystem.QuantitySelector
import com.dev.novacart.core.designsystem.SummaryLine
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.domain.logic.CartCalculator
import com.dev.novacart.domain.logic.DeliveryCatalog
import com.dev.novacart.domain.logic.resolveLines
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.ResolvedCartLine
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartUi(
    val lines: List<ResolvedCartLine> = emptyList(),
    val subtotal: Long = 0,
    val delivery: Long = 0,
    val total: Long = 0,
    val freeDelivery: Boolean = false,
    val issues: List<String> = emptyList(),
    val wishlist: Set<String> = emptySet(),
    val notice: String? = null,
)

class CartViewModel(
    catalog: CatalogRepository,
    private val cart: CartRepository,
    private val wishlist: WishlistRepository,
) : ViewModel() {
    private val notice = MutableStateFlow<String?>(null)
    val state = combine(cart.lines, catalog.catalog, wishlist.productIds, notice) { lines, catalogState, saved, note ->
        val resolved = resolveLines(lines, catalogState.products)
        val subtotal = CartCalculator.subtotal(resolved)
        val quote = CartCalculator.quote(subtotal, DeliveryCatalog.byId("standard"), "")
        CartUi(
            lines = resolved,
            subtotal = quote.subtotal,
            delivery = quote.delivery,
            total = quote.total,
            freeDelivery = quote.freeDelivery,
            issues = CartCalculator.unavailable(resolved),
            wishlist = saved,
            notice = note,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CartUi())

    fun setQuantity(line: ResolvedCartLine, quantity: Int) {
        viewModelScope.launch {
            when (val result = cart.setQuantity(line.lineId, quantity)) {
                CartUpdate.Updated -> notice.value = null
                is CartUpdate.InsufficientStock -> notice.value = "Only ${result.available} available."
                CartUpdate.Unavailable -> notice.value = "That piece is no longer available."
            }
        }
    }

    fun toggleWish(productId: String) { viewModelScope.launch { wishlist.toggle(productId) } }
}

@Composable
fun CartScreen(
    onProduct: (String) -> Unit,
    onCheckout: () -> Unit,
    onBrowse: () -> Unit,
    contentPadding: PaddingValues,
    viewModel: CartViewModel,
) {
    val state by viewModel.state.collectAsState()
    if (state.lines.isEmpty()) {
        EmptyState("Your bag is empty", "Add a piece you want to keep close.", "Browse the edit", onBrowse)
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(NovaSpace.sm),
    ) {
        item { Text("Your bag", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(NovaSpace.lg)) }
        items(state.lines, key = { it.lineId }) { line ->
            Row(Modifier.fillMaxWidth().padding(horizontal = NovaSpace.lg), verticalAlignment = Alignment.CenterVertically) {
                ProductImage(
                    line.product.images.firstOrNull(),
                    line.product.name,
                    Modifier.width(88.dp).height(110.dp).clip(NovaShape.sm).clickable { onProduct(line.product.id) },
                )
                Column(Modifier.weight(1f).padding(start = NovaSpace.md)) {
                    Text(line.product.name, style = MaterialTheme.typography.titleMedium)
                    Text("${line.variant.color} / ${line.variant.size}", color = NovaTheme.colors.muted)
                    Text(formatRupees(line.lineTotal), modifier = Modifier.padding(top = 4.dp))
                    QuantitySelector(
                        quantity = line.quantity,
                        onChange = { viewModel.setQuantity(line, it) },
                        modifier = Modifier.padding(top = NovaSpace.xs),
                        plusTag = if (line == state.lines.first()) NovaTags.QuantityPlus else null,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    HeartButton(line.product.id in state.wishlist, { viewModel.toggleWish(line.product.id) })
                    NovaIconButton(NovaIcons.Trash, "Remove ${line.product.name}", { viewModel.setQuantity(line, 0) })
                }
            }
        }
        item {
            Column(Modifier.padding(NovaSpace.lg)) {
                state.notice?.let { Text(it, color = NovaTheme.colors.danger) }
                state.issues.forEach { Text(it, color = NovaTheme.colors.danger) }
                SummaryLine("Subtotal", formatRupees(state.subtotal))
                SummaryLine("Estimated delivery", if (state.freeDelivery) "Free" else formatRupees(state.delivery))
                Text(
                    "Delivery is confirmed at checkout. Standard is free over ₹5,000.",
                    color = NovaTheme.colors.muted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = NovaSpace.sm),
                )
                SummaryLine("Estimated total", formatRupees(state.total), emphasis = true)
                NovaButton(
                    "Continue to checkout",
                    onCheckout,
                    enabled = state.issues.isEmpty(),
                    testTag = NovaTags.Checkout,
                )
            }
        }
    }
}
