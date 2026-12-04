package com.dev.novacart.domain.model

import kotlinx.serialization.Serializable

/** Lifecycle of an order. [Cancelled] is terminal and leaves the normal timeline. */
@Serializable
enum class OrderStatus { Confirmed, Packed, Shipped, OutForDelivery, Delivered, Cancelled }

/** A frozen copy of a cart line at the moment of purchase. */
@Serializable
data class OrderItem(
    val productId: String,
    val variantId: String,
    val name: String,
    val variantLabel: String,
    val imageUrl: String,
    val unitPrice: Long,
    val quantity: Int,
)

/** A placed order. Stored as JSON so new optional fields never break older rows. */
@Serializable
data class Order(
    val id: String,
    val placedAt: Long,
    val status: OrderStatus,
    val items: List<OrderItem>,
    val subtotal: Long,
    val discount: Long,
    val delivery: Long,
    val total: Long,
    val addressSummary: String,
    val deliveryName: String,
    val paymentLabel: String,
    val paymentReference: String,
    val simulated: Boolean = true,
    val cancelledAt: Long? = null,
)

/** One row of the tracking timeline. */
data class TrackingStep(
    val status: OrderStatus,
    val label: String,
    val detail: String,
    val reached: Boolean,
    val current: Boolean = false,
)
