package com.dev.novacart.data.payment

import com.dev.novacart.domain.model.PaymentRequest
import com.dev.novacart.domain.model.PaymentResult
import com.dev.novacart.domain.repository.PaymentGateway
import kotlinx.coroutines.delay

/**
 * Stand-in for a real payment provider (Razorpay, Stripe, …). It never sees card data,
 * waits briefly to mimic a network round-trip, and always approves with a `SIM-` reference.
 */
class SimulatedPaymentGateway : PaymentGateway {
    /** Approves [request] after a short delay. */
    override suspend fun authorize(request: PaymentRequest): PaymentResult {
        delay(900)
        return PaymentResult.SimulatedApproval(reference = "SIM-${request.orderId.substringAfter('-')}")
    }
}
