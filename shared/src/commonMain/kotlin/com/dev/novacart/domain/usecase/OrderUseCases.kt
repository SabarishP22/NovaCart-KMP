package com.dev.novacart.domain.usecase

import com.dev.novacart.domain.logic.OrderTracking
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

/** Order history and single-order lookups. */
class ObserveOrdersUseCase(private val orders: OrderRepository) {
    /** Emits every order, newest first. */
    operator fun invoke(): StateFlow<List<Order>> = orders.orders

    /** Emits one order, or null when it is not on this device. */
    fun one(orderId: String): Flow<Order?> = orders.orders.map { list -> list.firstOrNull { it.id == orderId } }
}

/** Cancels an order that has not shipped. */
class CancelOrderUseCase(
    private val orders: OrderRepository,
    private val time: TimeSource,
) {
    /** Returns null on success, or a reason the order can't be cancelled. */
    suspend operator fun invoke(orderId: String): String? {
        val order = orders.find(orderId) ?: return "We couldn’t find that order."
        val now = time.now()
        if (!OrderTracking.canCancel(order, now)) return "This order has already shipped."
        orders.update(order.copy(status = OrderStatus.Cancelled, cancelledAt = now))
        return null
    }
}

/** Puts every item from a past order back in the bag. */
class ReorderUseCase(
    private val orders: OrderRepository,
    private val cart: CartRepository,
) {
    /** Returns how many lines were added; lines that are out of stock are skipped. */
    suspend operator fun invoke(orderId: String): Int {
        val order = orders.find(orderId) ?: return 0
        return order.items.count { item ->
            cart.add(item.productId, item.variantId, item.quantity) is CartUpdate.Updated
        }
    }
}
