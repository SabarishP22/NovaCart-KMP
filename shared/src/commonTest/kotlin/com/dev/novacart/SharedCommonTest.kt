package com.dev.novacart

import com.dev.novacart.core.util.countdownParts
import com.dev.novacart.core.util.formatRupees
import com.dev.novacart.core.util.twoDigits
import com.dev.novacart.core.designsystem.formatRating
import kotlin.test.Test
import kotlin.test.assertEquals

/** Formatting helpers shared by every screen. */
class SharedCommonTest {
    /** Paise are shown as grouped rupees. */
    @Test
    fun rupeesAreGroupedFromMinorUnits() {
        assertEquals("₹4,290", formatRupees(429_000))
        assertEquals("₹0", formatRupees(0))
        assertEquals("−₹500", formatRupees(-50_000))
    }

    /** Countdown splits millis into H/M/S and pads digits. */
    @Test
    fun countdownAndPadding() {
        assertEquals(Triple(1, 2, 3), countdownParts(3_723_000))
        assertEquals(Triple(0, 0, 0), countdownParts(-5))
        assertEquals("07", twoDigits(7))
    }

    /** Ratings always show one decimal. */
    @Test
    fun ratingsShowOneDecimal() {
        assertEquals("4.6", formatRating(4.6))
        assertEquals("5.0", formatRating(5.0))
    }
}
