package com.dev.novacart.core.util

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
private val WEEKDAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/** Formats paise as Indian rupees with thousands separators, e.g. 429000 → "₹4,290". */
fun formatRupees(paise: Long): String {
    val sign = if (paise < 0) "−" else ""
    val rupees = kotlin.math.abs(paise) / 100
    val digits = rupees.toString()
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return "$sign₹$grouped"
}

/** Formats epoch millis as a long date, e.g. "Dec 4, 2026". */
fun formatWhen(epochMillis: Long): String {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${MONTHS[date.month.ordinal]} ${date.day}, ${date.year}"
}

/** Formats epoch millis as a weekday date, e.g. "Tue, 8 Dec". */
fun formatShortDate(epochMillis: Long): String {
    val date = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault())
    return "${WEEKDAYS[date.dayOfWeek.ordinal]}, ${date.day} ${MONTHS[date.month.ordinal]}"
}

/** Splits a duration in millis into hours, minutes and seconds for the flash-sale clock. */
fun countdownParts(remainingMillis: Long): Triple<Int, Int, Int> {
    val totalSeconds = (remainingMillis.coerceAtLeast(0) / 1000).toInt()
    return Triple(totalSeconds / 3600, (totalSeconds % 3600) / 60, totalSeconds % 60)
}

/** Pads a number to two digits, e.g. 7 → "07". */
fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

/** Picks a greeting for the local time of day. */
fun greetingForNow(epochMillis: Long = nowMillis()): String {
    val hour = Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(TimeZone.currentSystemDefault()).hour
    return when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }
}

/** Current wall-clock time in epoch millis. Wrapped so tests and use cases can inject a clock. */
fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

/** Generates a time-based id with a readable [prefix], e.g. "addr_1764834000000". */
fun newId(prefix: String): String = "${prefix}_${nowMillis()}"
