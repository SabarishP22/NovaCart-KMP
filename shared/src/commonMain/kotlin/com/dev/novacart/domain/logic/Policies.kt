package com.dev.novacart.domain.logic

import com.dev.novacart.domain.model.Coupon
import com.dev.novacart.domain.model.CouponType
import com.dev.novacart.domain.model.DeliveryOption
import com.dev.novacart.domain.model.PaymentKind
import com.dev.novacart.domain.model.PaymentMethod

/** Store-wide business constants. Money values are in paise. */
object CommercePolicy {
    const val FREE_DELIVERY_THRESHOLD: Long = 500_000L
    const val MAX_QUANTITY_PER_LINE: Int = 10
    const val DEMO_EMAIL: String = "avery@novacart.app"
    const val DEMO_PASSWORD: String = "studio"
    const val RECENTLY_VIEWED_LIMIT: Int = 12
}

/** Shipping speeds offered at checkout. */
object DeliveryCatalog {
    val all: List<DeliveryOption> = listOf(
        DeliveryOption("standard", "Standard", "Arrives in 4–6 days", 14_900L, days = 5),
        DeliveryOption("express", "Express", "Arrives in 2–3 days", 24_900L, days = 2),
        DeliveryOption("overnight", "Overnight", "Arrives tomorrow", 39_900L, days = 1),
    )

    /** Returns the option with [id], falling back to Standard for unknown ids. */
    fun byId(id: String): DeliveryOption = all.firstOrNull { it.id == id } ?: all.first()
}

/** Payment methods offered at checkout. All of them are simulated. */
object PaymentCatalog {
    val all: List<PaymentMethod> = listOf(
        PaymentMethod("sim_card", "Demo card", "Simulated ···· 4242", PaymentKind.SimulatedCard),
        PaymentMethod("sim_upi", "Demo UPI", "Simulated · avery@novacart", PaymentKind.SimulatedUpi),
        PaymentMethod("sim_wallet", "NovaPay wallet", "Simulated balance · ₹12,500", PaymentKind.SimulatedWallet),
        PaymentMethod("sim_netbanking", "Net banking", "Simulated bank redirect", PaymentKind.SimulatedNetBanking),
        PaymentMethod("sim_cod", "Pay on delivery", "Simulated cash collection", PaymentKind.SimulatedCod),
    )

    /** Returns the method with [id], falling back to the demo card for unknown ids. */
    fun byId(id: String): PaymentMethod = all.firstOrNull { it.id == id } ?: all.first()
}

/** The live coupon book. The offers screen lists these and the cart calculator enforces them. */
object CouponBook {
    val all: List<Coupon> = listOf(
        Coupon("NOVA10", "10% off", "10% off everything in your bag.", CouponType.Percent, 10),
        Coupon("WELCOME", "₹500 off", "₹500 off your first order over ₹2,000.", CouponType.Flat, 50_000, minSubtotal = 200_000),
        Coupon("FLAT750", "₹750 off", "₹750 off orders over ₹7,500.", CouponType.Flat, 75_000, minSubtotal = 750_000),
        Coupon("STYLE20", "20% off", "20% off orders over ₹10,000, up to ₹3,000.", CouponType.Percent, 20, minSubtotal = 1_000_000, maxDiscount = 300_000),
        Coupon("FREESHIP", "Free delivery", "Waives the delivery fee on any speed.", CouponType.FreeDelivery, 0),
    )

    /** Finds a coupon by code, ignoring case and surrounding whitespace. */
    fun find(code: String, coupons: List<Coupon> = all): Coupon? {
        val normalized = code.trim().uppercase()
        return coupons.firstOrNull { it.code == normalized }
    }
}
