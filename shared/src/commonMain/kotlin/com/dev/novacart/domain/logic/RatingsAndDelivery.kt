package com.dev.novacart.domain.logic

import com.dev.novacart.core.util.formatShortDate
import com.dev.novacart.domain.model.DeliveryEstimate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.RatingSummary
import kotlin.math.exp
import kotlin.math.roundToInt

/** Builds rating summaries for the reviews panel. */
object RatingMath {
    /**
     * Combines the catalog's aggregate rating with reviews written on this device.
     * The catalog only ships an average and a count, so the histogram is modelled
     * as a bell curve around the average and then corrected to sum to the count.
     */
    fun summary(product: Product, userReviews: List<ProductReview>): RatingSummary {
        val baseCount = product.reviewCount.coerceAtLeast(0)
        val weights = (1..5).associateWith { star ->
            val distance = star - product.rating
            exp(-(distance * distance) / 0.9)
        }
        val totalWeight = weights.values.sum().takeIf { it > 0 } ?: 1.0
        val distribution = weights.mapValues { (_, w) -> ((w / totalWeight) * baseCount).roundToInt() }.toMutableMap()
        val drift = baseCount - distribution.values.sum()
        val anchor = product.rating.roundToInt().coerceIn(1, 5)
        distribution[anchor] = ((distribution[anchor] ?: 0) + drift).coerceAtLeast(0)
        userReviews.forEach { review ->
            val star = review.rating.coerceIn(1, 5)
            distribution[star] = (distribution[star] ?: 0) + 1
        }
        val count = baseCount + userReviews.size
        val average = if (count == 0) 0.0 else {
            (product.rating * baseCount + userReviews.sumOf { it.rating }) / count
        }
        return RatingSummary(average = (average * 10).roundToInt() / 10.0, count = count, distribution = distribution)
    }
}

/** PIN-code serviceability rules for the "Check delivery" field on the product page. */
object DeliveryEstimator {
    /**
     * Estimates delivery for an Indian PIN code from the Kochi warehouse.
     * The first digit is the postal zone; nearer zones arrive sooner.
     */
    fun estimate(pin: String, now: Long): DeliveryEstimate {
        val digits = pin.filter { it.isDigit() }
        if (digits.length != 6) return DeliveryEstimate.Unavailable("Enter a 6-digit PIN code.")
        val days = when (digits.first()) {
            '6' -> 2
            '5', '4' -> 3
            '1', '2', '3' -> 4
            '7', '8' -> 5
            else -> return DeliveryEstimate.Unavailable("We don’t deliver to $digits yet.")
        }
        val arrival = now + days * 24L * 60 * 60 * 1000
        return DeliveryEstimate.Available(
            dateLabel = formatShortDate(arrival),
            days = days,
            codAvailable = digits.first() !in setOf('7', '8'),
        )
    }
}
