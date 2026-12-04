package com.dev.novacart.feature.orders

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.domain.logic.OrderTracking
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.TrackingStep
import com.dev.novacart.domain.repository.TimeSource
import com.dev.novacart.domain.usecase.CancelOrderUseCase
import com.dev.novacart.domain.usecase.ObserveOrdersUseCase
import com.dev.novacart.domain.usecase.ReorderUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

/** Ticks every [periodMillis] so time-based order status refreshes while a screen is open. */
private fun ticker(time: TimeSource, periodMillis: Long = 15_000): Flow<Long> = flow {
    while (true) {
        emit(time.now())
        delay(periodMillis)
    }
}

/** Order-history filter tabs. */
enum class OrderFilter { All, Active, Delivered, Cancelled }

/** An order paired with its live status and progress. */
data class OrderCard(val order: Order, val status: OrderStatus, val progress: Float)

/** Order history state. */
data class OrdersUiState(
    val loaded: Boolean = false,
    val filter: OrderFilter = OrderFilter.All,
    val orders: List<OrderCard> = emptyList(),
    val counts: Map<OrderFilter, Int> = emptyMap(),
)

/** Order history with status filter tabs. */
class OrdersViewModel(orders: ObserveOrdersUseCase, time: TimeSource) : NovaViewModel() {
    private val filter = MutableStateFlow(OrderFilter.All)

    val state: StateFlow<OrdersUiState> = combine(orders(), filter, ticker(time)) { list, current, now ->
        val cards = list.map { OrderCard(it, OrderTracking.effectiveStatus(it, now), OrderTracking.progress(it, now)) }
        OrdersUiState(
            loaded = true,
            filter = current,
            orders = cards.filter { matches(it.status, current) },
            counts = OrderFilter.entries.associateWith { f -> cards.count { matches(it.status, f) } },
        )
    }.stateInVm(OrdersUiState())

    /** Switches the visible tab. */
    fun setFilter(value: OrderFilter) {
        filter.value = value
    }

    /** True when [status] belongs in [filter]. */
    private fun matches(status: OrderStatus, filter: OrderFilter): Boolean = when (filter) {
        OrderFilter.All -> true
        OrderFilter.Active -> status != OrderStatus.Delivered && status != OrderStatus.Cancelled
        OrderFilter.Delivered -> status == OrderStatus.Delivered
        OrderFilter.Cancelled -> status == OrderStatus.Cancelled
    }
}

/** Order detail state. */
data class OrderDetailUiState(
    val loaded: Boolean = false,
    val order: Order? = null,
    val status: OrderStatus = OrderStatus.Confirmed,
    val steps: List<TrackingStep> = emptyList(),
    val canCancel: Boolean = false,
    val delivered: Boolean = false,
    val working: Boolean = false,
)

/** One order: live status, timeline, cancel and buy-again. Used by both detail and tracking screens. */
class OrderDetailViewModel(
    private val orderId: String,
    orders: ObserveOrdersUseCase,
    time: TimeSource,
    private val cancelOrder: CancelOrderUseCase,
    private val reorder: ReorderUseCase,
) : NovaViewModel() {
    private val working = MutableStateFlow(false)

    val state: StateFlow<OrderDetailUiState> = combine(orders.one(orderId), ticker(time, 5_000), working) { order, now, busy ->
        OrderDetailUiState(
            loaded = true,
            order = order,
            status = order?.let { OrderTracking.effectiveStatus(it, now) } ?: OrderStatus.Confirmed,
            steps = order?.let { OrderTracking.timeline(it, now) }.orEmpty(),
            canCancel = order?.let { OrderTracking.canCancel(it, now) } ?: false,
            delivered = order?.let { OrderTracking.isDelivered(it, now) } ?: false,
            working = busy,
        )
    }.stateInVm(OrderDetailUiState())

    /** Cancels the order if it has not shipped. */
    fun cancel() {
        viewModelScope.launch {
            working.value = true
            val error = cancelOrder(orderId)
            working.value = false
            showMessage(error ?: "Order cancelled. Nothing was charged.")
        }
    }

    /** Adds every item back to the bag. */
    fun buyAgain(onDone: () -> Unit) {
        viewModelScope.launch {
            working.value = true
            val added = reorder(orderId)
            working.value = false
            if (added > 0) {
                showMessage("$added item(s) added to your bag.", "View bag") { onDone() }
            } else {
                showMessage("These pieces are out of stock right now.")
            }
        }
    }
}
