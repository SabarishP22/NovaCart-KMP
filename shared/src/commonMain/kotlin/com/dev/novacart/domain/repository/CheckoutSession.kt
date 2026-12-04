package com.dev.novacart.domain.repository

import com.dev.novacart.domain.model.CheckoutDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-memory holder for the checkout draft. It is a Koin singleton so the four
 * checkout screens (address → delivery → payment → review) share one draft.
 */
class CheckoutSession {
    private val _draft = MutableStateFlow(CheckoutDraft())
    val draft: StateFlow<CheckoutDraft> = _draft.asStateFlow()

    /** Selects the delivery address. */
    fun selectAddress(id: String) = _draft.update { it.copy(addressId = id) }

    /** Selects the delivery speed. */
    fun selectDelivery(id: String) = _draft.update { it.copy(deliveryId = id) }

    /** Selects the payment method. */
    fun selectPayment(id: String) = _draft.update { it.copy(paymentId = id) }

    /** Stores what the shopper is typing in the promo field. */
    fun setPromoInput(value: String) = _draft.update { it.copy(promoInput = value) }

    /** Applies whatever is in the promo field. */
    fun applyPromo() = _draft.update { it.copy(appliedPromo = it.promoInput.trim().uppercase()) }

    /** Applies [code] directly, e.g. from the offers screen. */
    fun applyCode(code: String) = _draft.update { it.copy(promoInput = code, appliedPromo = code.trim().uppercase()) }

    /** Removes the applied promo. */
    fun clearPromo() = _draft.update { it.copy(promoInput = "", appliedPromo = "") }

    /** Records the simulated-payment acknowledgement. */
    fun setAcknowledged(value: Boolean) = _draft.update { it.copy(acknowledgeSimulated = value) }

    /** Resets the draft after a successful order. */
    fun reset() {
        _draft.value = CheckoutDraft()
    }
}
