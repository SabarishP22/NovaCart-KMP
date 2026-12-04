package com.dev.novacart.domain.model

import kotlinx.serialization.Serializable

/** App appearance: follow the device, or force light or dark. */
@Serializable
enum class ThemeMode { System, Light, Dark }

/** The signed-in person. Guests get a profile too, flagged with [guest]. */
@Serializable
data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val guest: Boolean,
)

/** Device-level preferences persisted as one JSON document. */
@Serializable
data class UserPreferences(
    val theme: ThemeMode = ThemeMode.System,
    val notificationsEnabled: Boolean = true,
    val orderUpdates: Boolean = true,
    val offers: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val readNotificationIds: List<String> = emptyList(),
    val supportTickets: List<String> = emptyList(),
)

/** A local account record. In a real build the password would never live on device. */
@Serializable
data class StoredAccount(
    val profile: UserProfile,
    val password: String,
)

/** Result of any authentication call. */
sealed interface AuthResult {
    /** The call succeeded. */
    data object Success : AuthResult

    /** The call failed with a shopper-facing [message]. */
    data class Failure(val message: String) : AuthResult
}

/** Which top-level flow the app should show. */
data class SessionState(
    val ready: Boolean = false,
    val onboardingComplete: Boolean = false,
    val signedIn: Boolean = false,
)
