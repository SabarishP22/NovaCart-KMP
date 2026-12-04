package com.dev.novacart.domain.usecase

import com.dev.novacart.domain.logic.CartCalculator
import com.dev.novacart.domain.logic.CheckoutValidator
import com.dev.novacart.domain.logic.DeliveryCatalog
import com.dev.novacart.domain.logic.PaymentCatalog
import com.dev.novacart.domain.logic.resolveLines
import com.dev.novacart.domain.model.CheckoutDraft
import com.dev.novacart.domain.model.CheckoutSummary
import com.dev.novacart.domain.model.CouponOffer
import com.dev.novacart.domain.model.DeliveryOption
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderItem
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.PaymentMethod
import com.dev.novacart.domain.model.PaymentRequest
import com.dev.novacart.domain.model.PaymentResult
import com.dev.novacart.domain.model.PlaceOrderResult
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PaymentGateway
import com.dev.novacart.domain.repository.PromotionRepository
import com.dev.novacart.domain.repository.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

/** Read and update the in-progress checkout draft. */
class CheckoutDraftUseCase(private val session: CheckoutSession) {
    /** The current draft. */
    operator fun invoke(): StateFlow<CheckoutDraft> = session.draft

    /** Delivery speeds to choose from. */
    fun deliveryOptions(): List<DeliveryOption> = DeliveryCatalog.all

    /** Payment methods to choose from. */
    fun paymentMethods(): List<PaymentMethod> = PaymentCatalog.all

    /** Selects the delivery address. */
    fun selectAddress(id: String) = session.selectAddress(id)

    /** Selects a delivery speed. */
    fun selectDelivery(id: String) = session.selectDelivery(id)

    /** Selects a payment method. */
    fun selectPayment(id: String) = session.selectPayment(id)

    /** Records the simulated-payment acknowledgement. */
    fun acknowledge(value: Boolean) = session.setAcknowledged(value)
}

/** Coupon entry and the offers list. */
class ApplyCouponUseCase(private val session: CheckoutSession) {
    /** Applies [code]; the quote will explain if it is not eligible. */
    operator fun invoke(code: String) = session.applyCode(code)

    /** Updates the promo text field. */
    fun onInput(value: String) = session.setPromoInput(value)

    /** Applies whatever is in the text field. */
    fun applyInput() = session.applyPromo()

    /** Removes the applied coupon. */
    fun clear() = session.clearPromo()
}

/** Lists every coupon with eligibility against the current bag subtotal. */
class ObserveCouponsUseCase(
    private val promotions: PromotionRepository,
    private val cart: CartRepository,
    private val catalog: CatalogRepository,
    private val session: CheckoutSession,
) {
    /** Emits coupons sorted so eligible ones come first. */
    operator fun invoke(): Flow<List<CouponOffer>> = combine(cart.lines, catalog.catalog, session.draft) { lines, state, draft ->
        val subtotal = CartCalculator.subtotal(resolveLines(lines, state.products))
        promotions.coupons().map { coupon ->
            CouponOffer(
                coupon = coupon,
                eligible = subtotal >= coupon.minSubtotal,
                shortfall = (coupon.minSubtotal - subtotal).coerceAtLeast(0),
                applied = draft.appliedPromo == coupon.code,
            )
        }.sortedByDescending { it.eligible }
    }
}

/** Prices the order exactly as it will be charged, for the review step. */
class ObserveCheckoutSummaryUseCase(
    private val session: CheckoutSession,
    private val cart: CartRepository,
    private val catalog: CatalogRepository,
    private val addresses: AddressRepository,
) {
    /** Emits a [CheckoutSummary] whenever any input changes. */
    operator fun invoke(): Flow<CheckoutSummary> =
        combine(session.draft, cart.lines, catalog.catalog, addresses.addresses) { draft, lines, state, list ->
            val resolved = resolveLines(lines, state.products)
            val delivery = DeliveryCatalog.byId(draft.deliveryId)
            CheckoutSummary(
                draft = draft,
                lines = resolved,
                quote = CartCalculator.quote(CartCalculator.subtotal(resolved), delivery, draft.appliedPromo),
                address = list.firstOrNull { it.id == draft.addressId },
                delivery = delivery,
                payment = PaymentCatalog.byId(draft.paymentId),
                itemCount = resolved.sumOf { it.quantity },
            )
        }
}

/**
 * Validates the draft, authorises the simulated payment, stores the order,
 * empties the bag and resets checkout. Every rule lives here, not in the UI.
 */
class PlaceOrderUseCase(
    private val cart: CartRepository,
    private val catalog: CatalogRepository,
    private val addresses: AddressRepository,
    private val orders: OrderRepository,
    private val checkout: CheckoutSession,
    private val payments: PaymentGateway,
    private val time: TimeSource,
) {
    /** Places the order and returns either the stored order or the first blocking reason. */
    suspend operator fun invoke(): PlaceOrderResult {
        val draft = checkout.draft.value
        val resolved = resolveLines(cart.lines.value, catalog.catalog.value.products)
        val address = addresses.addresses.value.firstOrNull { it.id == draft.addressId }
        val blocker = CheckoutValidator.checkoutReady(
            hasItems = resolved.isNotEmpty(),
            address = address,
            acknowledged = draft.acknowledgeSimulated,
            stockIssues = CartCalculator.unavailable(resolved),
        )
        if (blocker != null || address == null) {
            return PlaceOrderResult.Failure(blocker ?: "Choose a delivery address.")
        }
        val delivery = DeliveryCatalog.byId(draft.deliveryId)
        val payment = PaymentCatalog.byId(draft.paymentId)
        val quote = CartCalculator.quote(CartCalculator.subtotal(resolved), delivery, draft.appliedPromo)
        val now = time.now()
        val orderId = "NC-${(now % 900000) + 100000}"
        val result = payments.authorize(PaymentRequest(orderId = orderId, amount = quote.total, methodId = payment.id))
        return when (result) {
            is PaymentResult.Declined -> PlaceOrderResult.Failure(result.message)
            is PaymentResult.SimulatedApproval -> {
                val order = Order(
                    id = orderId,
                    placedAt = now,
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
                    addressSummary = address.summary,
                    deliveryName = delivery.name,
                    paymentLabel = payment.label,
                    paymentReference = result.reference,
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
