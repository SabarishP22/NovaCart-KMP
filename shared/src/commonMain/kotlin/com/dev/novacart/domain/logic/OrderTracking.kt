package com.dev.novacart.domain.logic

import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.TrackingStep

/**
 * Mock fulfilment. A real build would read status from a carrier; here an order
 * advances one stage every [STAGE_MILLIS] after it was placed so tracking feels live.
 */
object OrderTracking {
    const val STAGE_MILLIS: Long = 3 * 60 * 1000L

    private val stages = listOf(
        OrderStatus.Confirmed to ("Confirmed" to "We’ve received your order."),
        OrderStatus.Packed to ("Packed" to "The pieces are being prepared."),
        OrderStatus.Shipped to ("Shipped" to "Handed to the delivery partner."),
        OrderStatus.OutForDelivery to ("Out for delivery" to "On the way to your address."),
        OrderStatus.Delivered to ("Delivered" to "Signed for and complete."),
    )

    /** The status the shopper should see at [now], derived from the stored status and elapsed time. */
    fun effectiveStatus(order: Order, now: Long): OrderStatus {
        if (order.status == OrderStatus.Cancelled) return OrderStatus.Cancelled
        val stored = stages.indexOfFirst { it.first == order.status }.coerceAtLeast(0)
        val elapsed = ((now - order.placedAt).coerceAtLeast(0) / STAGE_MILLIS).toInt()
        val index = (stored + elapsed).coerceAtMost(stages.lastIndex)
        return stages[index].first
    }

    /** Orders can be cancelled until they ship. */
    fun canCancel(order: Order, now: Long): Boolean =
        effectiveStatus(order, now) in setOf(OrderStatus.Confirmed, OrderStatus.Packed)

    /** Delivered orders can be reviewed and returned. */
    fun isDelivered(order: Order, now: Long): Boolean = effectiveStatus(order, now) == OrderStatus.Delivered

    /** Builds the tracking timeline. Cancelled orders show a short two-step timeline. */
    fun timeline(order: Order, now: Long): List<TrackingStep> {
        val status = effectiveStatus(order, now)
        if (status == OrderStatus.Cancelled) {
            return listOf(
                TrackingStep(OrderStatus.Confirmed, "Confirmed", "We received your order.", reached = true),
                TrackingStep(OrderStatus.Cancelled, "Cancelled", "Cancelled at your request. Nothing was charged.", reached = true, current = true),
            )
        }
        val current = stages.indexOfFirst { it.first == status }.coerceAtLeast(0)
        return stages.mapIndexed { index, (stage, copy) ->
            TrackingStep(
                status = stage,
                label = copy.first,
                detail = copy.second,
                reached = index <= current,
                current = index == current,
            )
        }
    }

    /** Fraction of the journey completed (0..1), for the progress bar on order cards. */
    fun progress(order: Order, now: Long): Float {
        val status = effectiveStatus(order, now)
        if (status == OrderStatus.Cancelled) return 0f
        val index = stages.indexOfFirst { it.first == status }.coerceAtLeast(0)
        return index.toFloat() / stages.lastIndex
    }

    /** Short label for a status. */
    fun label(status: OrderStatus): String = when (status) {
        OrderStatus.Confirmed -> "Confirmed"
        OrderStatus.Packed -> "Packed"
        OrderStatus.Shipped -> "Shipped"
        OrderStatus.OutForDelivery -> "Out for delivery"
        OrderStatus.Delivered -> "Delivered"
        OrderStatus.Cancelled -> "Cancelled"
    }
}
