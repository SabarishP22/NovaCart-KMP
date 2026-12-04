package com.dev.novacart.domain.usecase

import com.dev.novacart.domain.logic.CartCalculator
import com.dev.novacart.domain.logic.CheckoutValidator
import com.dev.novacart.domain.logic.DeliveryCatalog
import com.dev.novacart.domain.logic.PaymentCatalog
import com.dev.novacart.domain.logic.resolveLines
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderItem
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.PaymentRequest
import com.dev.novacart.domain.model.PaymentResult
import com.dev.novacart.domain.model.PlaceOrderResult
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PaymentGateway
import kotlin.time.Clock

class PlaceOrder(
    private val cart: CartRepository,
    private val catalog: CatalogRepository,
    private val addresses: AddressRepository,
    private val orders: OrderRepository,
    private val checkout: CheckoutSession,
    private val payments: PaymentGateway,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    suspend operator fun invoke(): PlaceOrderResult {
        val draft = checkout.draft.value
        val resolved = resolveLines(cart.lines.value, catalog.catalog.value.products)
        val address = addresses.addresses.value.firstOrNull { it.id == draft.addressId }
        val stockIssues = CartCalculator.unavailable(resolved)
        val blocker = CheckoutValidator.checkoutReady(
            hasItems = resolved.isNotEmpty(),
            address = address,
            acknowledged = draft.acknowledgeSimulated,
            stockIssues = stockIssues,
        )
        if (blocker != null || address == null) {
            return PlaceOrderResult.Failure(blocker ?: "Choose a delivery address.")
        }
        val delivery = DeliveryCatalog.byId(draft.deliveryId)
        val payment = PaymentCatalog.byId(draft.paymentId)
        val quote = CartCalculator.quote(
            subtotal = CartCalculator.subtotal(resolved),
            delivery = delivery,
            promoCode = draft.appliedPromo,
        )
        val orderId = "NC-${(clock() % 900000) + 100000}"
        val paymentResult = payments.authorize(
            PaymentRequest(orderId = orderId, amount = quote.total, methodId = payment.id),
        )
        return when (paymentResult) {
            is PaymentResult.Declined -> PlaceOrderResult.Failure(paymentResult.message)
            is PaymentResult.SimulatedApproval -> {
                val order = Order(
                    id = orderId,
                    placedAt = clock(),
                    status = OrderStatus.Confirmed,
                    items = resolved.map { line ->
                        OrderItem(
                            productId = line.product.id,
                            variantId = line.variant.id,
                            name = line.product.name,
                            variantLabel = "${line.variant.color} / ${line.variant.size}",
                            imageUrl = line.product.images.firstOrNull().orEmpty(),
                            unitPrice = line.unitPrice,
                            quantity = line.quantity,
                        )
                    },
                    subtotal = quote.subtotal,
                    discount = quote.discount,
                    delivery = quote.delivery,
                    total = quote.total,
                    addressSummary = "${address.fullName}, ${address.line1}, ${address.city} ${address.postalCode}",
                    deliveryName = delivery.name,
                    paymentLabel = payment.label,
                    paymentReference = paymentResult.reference,
                    simulated = true,
                )
                orders.save(order)
                cart.clear()
                checkout.reset()
                PlaceOrderResult.Success(order)
            }
        }
    }
}
