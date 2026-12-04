package com.dev.novacart.domain.logic

import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AddressErrors

/** Form and checkout validation. Every rule returns a message the UI can show as-is. */
object CheckoutValidator {
    /** Validates every address field and returns per-field errors. */
    fun validateAddress(address: Address): AddressErrors {
        val phone = address.phone.filter { it.isDigit() }
        val pin = address.postalCode.filter { it.isDigit() }
        return AddressErrors(
            fullName = if (address.fullName.trim().length < 2) "Enter the recipient’s name." else null,
            phone = if (phone.length != 10) "Enter a 10-digit mobile number." else null,
            line1 = if (address.line1.trim().length < 4) "Enter a street address." else null,
            city = if (address.city.trim().length < 2) "Enter a city." else null,
            state = if (address.state.trim().length < 2) "Enter a state." else null,
            postalCode = if (pin.length != 6) "Enter a 6-digit PIN code." else null,
        )
    }

    /** Returns an error when [email] is not a plausible address. */
    fun validateEmail(email: String): String? {
        val value = email.trim()
        val valid = value.contains('@') && value.substringAfter('@').contains('.') && !value.contains(' ')
        return if (valid) null else "Enter a valid email address."
    }

    /** Returns an error when [password] is shorter than eight characters. */
    fun validatePassword(password: String): String? =
        if (password.length < 8) "Use at least 8 characters." else null

    /** Returns an error when [name] is shorter than two characters. */
    fun validateName(name: String): String? =
        if (name.trim().length < 2) "Enter your name." else null

    /** Returns a score from 0 to 4 describing how strong [password] is, for the sign-up meter. */
    fun passwordStrength(password: String): Int {
        var score = 0
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        return score
    }

    /** Returns the first blocker before an order can be placed, or null when ready. */
    fun checkoutReady(
        hasItems: Boolean,
        address: Address?,
        acknowledged: Boolean,
        stockIssues: List<String>,
    ): String? = when {
        !hasItems -> "Your bag is empty."
        address == null -> "Choose a delivery address."
        !validateAddress(address).valid -> "Update the delivery address before continuing."
        stockIssues.isNotEmpty() -> stockIssues.first()
        !acknowledged -> "Confirm that this payment is simulated."
        else -> null
    }

    /** Validates a review before it is saved. */
    fun validateReview(rating: Int, title: String, body: String): String? = when {
        rating !in 1..5 -> "Choose a star rating."
        title.trim().length < 3 -> "Add a short headline."
        body.trim().length < 10 -> "Tell other shoppers a little more (10+ characters)."
        else -> null
    }
}
