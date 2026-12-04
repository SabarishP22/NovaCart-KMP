package com.dev.novacart.domain.usecase

import com.dev.novacart.core.util.newId
import com.dev.novacart.domain.logic.CheckoutValidator
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AddressErrors
import com.dev.novacart.domain.model.AppNotification
import com.dev.novacart.domain.model.AuthResult
import com.dev.novacart.domain.model.NotificationItem
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.SessionState
import com.dev.novacart.domain.model.ThemeMode
import com.dev.novacart.domain.model.UserPreferences
import com.dev.novacart.domain.model.UserProfile
import com.dev.novacart.domain.repository.AccountRepository
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.repository.DemoContentSeeder
import com.dev.novacart.domain.repository.PreferencesRepository
import com.dev.novacart.domain.repository.PromotionRepository
import com.dev.novacart.domain.repository.ReviewRepository
import com.dev.novacart.domain.repository.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Decides whether to show onboarding, sign-in or the shop. */
class ObserveSessionUseCase(private val account: AccountRepository) {
    /** Emits the current [SessionState]. */
    operator fun invoke(): Flow<SessionState> = combine(account.profile, account.onboardingComplete) { profile, onboarded ->
        SessionState(ready = true, onboardingComplete = onboarded, signedIn = profile != null)
    }

    /** Marks onboarding as complete. */
    suspend fun completeOnboarding() = account.completeOnboarding()
}

/** The signed-in profile. */
class ObserveProfileUseCase(private val account: AccountRepository) {
    /** Emits the profile, or null when signed out. */
    operator fun invoke(): StateFlow<UserProfile?> = account.profile
}

/** Email and password sign-in, demo sign-in and guest entry. */
class SignInUseCase(
    private val account: AccountRepository,
    private val seeder: DemoContentSeeder,
) {
    /** Signs in and seeds demo content when the demo account is used. */
    suspend operator fun invoke(email: String, password: String): AuthResult {
        val result = account.signIn(email, password)
        if (result is AuthResult.Success) seeder.seedIfDemo()
        return result
    }

    /** Starts a guest session. */
    suspend fun asGuest() = account.continueAsGuest()
}

/** Creates a local account. */
class SignUpUseCase(private val account: AccountRepository) {
    /** Validates and creates the account. */
    suspend operator fun invoke(name: String, email: String, password: String): AuthResult =
        account.signUp(name, email, password)

    /** Strength score 0–4 for the password meter. */
    fun strength(password: String): Int = CheckoutValidator.passwordStrength(password)
}

/** Simulated password reset. */
class ResetPasswordUseCase(private val account: AccountRepository) {
    /** Requests a reset link for [email]. */
    suspend operator fun invoke(email: String): AuthResult = account.requestPasswordReset(email)
}

/** Profile edits and sign-out. */
class ManageProfileUseCase(
    private val account: AccountRepository,
    private val checkout: CheckoutSession,
) {
    /** Saves [name] and [phone]. */
    suspend fun update(name: String, phone: String): AuthResult = account.updateProfile(name, phone)

    /** Signs out and discards any half-finished checkout. */
    suspend fun signOut() {
        checkout.reset()
        account.signOut()
    }
}

/** Saved addresses with validation. */
class ManageAddressesUseCase(
    private val addresses: AddressRepository,
    private val checkout: CheckoutSession,
) {
    /** Emits saved addresses, default first. */
    operator fun invoke(): StateFlow<List<Address>> = addresses.addresses

    /** Returns the address with [id], if any. */
    fun find(id: String): Address? = addresses.addresses.value.firstOrNull { it.id == id }

    /** Validates and saves; returns the errors (valid when every field is null). */
    suspend fun save(address: Address, selectForCheckout: Boolean): AddressErrors {
        val errors = CheckoutValidator.validateAddress(address)
        if (!errors.valid) return errors
        val normalized = address.copy(isDefault = address.isDefault || addresses.addresses.value.isEmpty())
        addresses.save(normalized)
        if (selectForCheckout) checkout.selectAddress(normalized.id)
        return errors
    }

    /** Deletes an address. */
    suspend fun delete(id: String) = addresses.delete(id)

    /** Makes [id] the default address. */
    suspend fun makeDefault(id: String) {
        val address = find(id) ?: return
        addresses.save(address.copy(isDefault = true))
    }
}

/** Theme, alerts and recent searches. */
class PreferencesUseCase(private val preferences: PreferencesRepository) {
    /** Emits stored preferences. */
    operator fun invoke(): StateFlow<UserPreferences> = preferences.preferences

    /** Persists the theme. */
    suspend fun setTheme(mode: ThemeMode) = preferences.setTheme(mode)

    /** Persists notification toggles. */
    suspend fun setNotifications(enabled: Boolean, orders: Boolean, offers: Boolean) =
        preferences.setNotifications(enabled, orders, offers)

    /** Remembers a search term. */
    suspend fun addRecentSearch(query: String) = preferences.addRecentSearch(query)

    /** Forgets every recent search. */
    suspend fun clearRecentSearches() = preferences.clearRecentSearches()
}

/** The notification inbox filtered by the shopper's alert settings. */
class NotificationsUseCase(
    private val promotions: PromotionRepository,
    private val preferences: PreferencesRepository,
) {
    /** Emits visible notifications with their read state. */
    operator fun invoke(): Flow<List<NotificationItem>> = preferences.preferences.map { prefs ->
        promotions.notifications()
            .filter { item -> visible(item, prefs) }
            .map { NotificationItem(it, it.id in prefs.readNotificationIds) }
    }

    /** Emits how many visible notifications are unread, for the profile badge. */
    fun unreadCount(): Flow<Int> = invoke().map { items -> items.count { !it.read } }

    /** Marks one notification as read. */
    suspend fun markRead(id: String) = preferences.markNotificationRead(id)

    /** Marks everything as read. */
    suspend fun markAllRead() = preferences.markAllNotificationsRead(promotions.notifications().map { it.id })

    /** Applies the order-update and offer toggles. */
    private fun visible(item: AppNotification, prefs: UserPreferences): Boolean = when (item.kind) {
        "offer" -> prefs.offers
        "order" -> prefs.orderUpdates
        else -> prefs.notificationsEnabled
    }
}

/** Saves a local support message and returns its reference. */
class SubmitSupportTicketUseCase(private val preferences: PreferencesRepository) {
    /** Returns the ticket reference, or null when [message] is too short. */
    suspend operator fun invoke(message: String): String? {
        if (message.trim().length < 8) return null
        val reference = newId("help").replace("help_", "NC-HELP-")
        preferences.addSupportTicket(reference)
        return reference
    }
}

/** Validates and stores a product review. */
class SubmitReviewUseCase(
    private val reviews: ReviewRepository,
    private val account: AccountRepository,
    private val time: TimeSource,
) {
    /** Returns null on success or a validation message. */
    suspend operator fun invoke(productId: String, rating: Int, title: String, body: String): String? {
        CheckoutValidator.validateReview(rating, title, body)?.let { return it }
        val profile = account.profile.value
        val now = time.now()
        reviews.submit(
            ProductReview(
                author = profile?.takeIf { !it.guest }?.name ?: "Guest shopper",
                rating = rating,
                title = title.trim(),
                body = body.trim(),
                id = "rev_$now",
                productId = productId,
                createdAt = now,
                verified = profile?.guest == false,
            ),
        )
        return null
    }
}
