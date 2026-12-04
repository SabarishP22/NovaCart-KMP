package com.dev.novacart.domain.repository

/** Injectable clock so time-based rules (tracking, flash sales) are testable. */
fun interface TimeSource {
    /** Returns the current time in epoch millis. */
    fun now(): Long
}

/** Seeds the demo account with addresses, an order and wishlist items. Implemented in the data layer. */
fun interface DemoContentSeeder {
    /** Seeds content only when the demo account is signed in and data is missing. */
    suspend fun seedIfDemo()
}
