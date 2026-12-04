package com.dev.novacart.domain.model

import kotlinx.serialization.Serializable

/** The payment rails the simulated gateway understands. */
@Serializable
enum class PaymentKind { SimulatedCard, SimulatedUpi, SimulatedWallet, SimulatedNetBanking, SimulatedCod }

/** A shipping speed with its price in paise. */
data class DeliveryOption(
    val id: String,
    val name: String,
    val detail: String,
    val price: Long,
    val days: Int,
)

/** A payment method offered at checkout. None of them collect real card data. */
data class PaymentMethod(
    val id: String,
    val label: String,
    val detail: String,
    val kind: PaymentKind,
)

/** A saved delivery address. */
@Serializable
data class Address(
    val id: String,
    val label: String,
    val fullName: String,
    val phone: String,
    val line1: String,
    val line2: String,
    val city: String,
    val state: String,
    val postalCode: String,
    val isDefault: Boolean,
) {
    /** One-line form used on review, order and confirmation screens. */
    val summary: String get() = "$fullName, $line1, $city $postalCode"
}

/** In-progress checkout choices held in memory between the four checkout steps. */
data class CheckoutDraft(
    val addressId: String? = null,
    val deliveryId: String = "standard",
    val paymentId: String = "sim_card",
    val promoInput: String = "",
    val appliedPromo: String = "",
    val acknowledgeSimulated: Boolean = false,
)

/** Per-field validation messages for the address form. A null field is valid. */
data class AddressErrors(
    val fullName: String? = null,
    val phone: String? = null,
    val line1: String? = null,
    val city: String? = null,
    val state: String? = null,
    val postalCode: String? = null,
) {
    /** True when every field passed validation. */
    val valid: Boolean
        get() = listOf(fullName, phone, line1, city, state, postalCode).all { it == null }
}

/** Result of the PIN-code serviceability check on the product page. */
sealed interface DeliveryEstimate {
    /** The PIN code is served; [dateLabel] is a human date and [codAvailable] says if cash on delivery works. */
    data class Available(val dateLabel: String, val days: Int, val codAvailable: Boolean) : DeliveryEstimate

    /** The PIN code is malformed or outside the delivery network. */
    data class Unavailable(val message: String) : DeliveryEstimate
}

/** What the payment gateway is asked to authorise. */
data class PaymentRequest(
    val orderId: String,
    val amount: Long,
    val methodId: String,
)

/** Gateway response. Only simulated approvals exist in this build. */
sealed interface PaymentResult {
    /** The simulated charge was approved with [reference]. */
    data class SimulatedApproval(val reference: String) : PaymentResult

    /** The charge was declined with a shopper-facing [message]. */
    data class Declined(val message: String) : PaymentResult
}

/** Outcome of placing an order. */
sealed interface PlaceOrderResult {
    /** The order was paid and stored. */
    data class Success(val order: Order) : PlaceOrderResult

    /** The order was blocked; [message] tells the shopper what to fix. */
    data class Failure(val message: String) : PlaceOrderResult
}
