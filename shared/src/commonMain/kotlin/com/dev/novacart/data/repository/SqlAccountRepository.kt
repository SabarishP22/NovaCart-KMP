package com.dev.novacart.data.repository

import com.dev.novacart.core.util.newId
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CheckoutValidator
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AuthResult
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderItem
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.StoredAccount
import com.dev.novacart.domain.model.UserProfile
import com.dev.novacart.domain.repository.AccountRepository
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.DemoContentSeeder
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Local account store. This is a stand-in for an identity provider: it keeps the
 * session id in preferences and accounts as JSON rows. Swap it for a token-based
 * implementation when a backend exists; nothing above the repository changes.
 */
class SqlAccountRepository(
    database: NovaDatabase,
    private val json: Json,
) : AccountRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _profile = MutableStateFlow(loadSession())
    private val _onboarding = MutableStateFlow(queries.selectPref(KEY_ONBOARDING).executeAsOneOrNull() == "true")
    override val profile: StateFlow<UserProfile?> = _profile.asStateFlow()
    override val onboardingComplete: StateFlow<Boolean> = _onboarding.asStateFlow()

    /** Signs in, creating the demo account on first use of the demo credentials. */
    override suspend fun signIn(email: String, password: String): AuthResult = mutex.withLock {
        val normalized = email.trim().lowercase()
        CheckoutValidator.validateEmail(normalized)?.let { return@withLock AuthResult.Failure(it) }
        if (password.isBlank()) return@withLock AuthResult.Failure("Enter your password.")
        val row = queries.selectAccountByEmail(normalized).executeAsOneOrNull()
        if (row == null && normalized == CommercePolicy.DEMO_EMAIL && password == CommercePolicy.DEMO_PASSWORD) {
            persist(demoProfile(), password)
            return@withLock AuthResult.Success
        }
        if (row == null) return@withLock AuthResult.Failure("We couldn’t find an account with that email.")
        val stored = json.decodeFromString(StoredAccount.serializer(), row.payload)
        if (stored.password != password) return@withLock AuthResult.Failure("That password doesn’t match.")
        queries.upsertPref(KEY_SESSION, stored.profile.id)
        _profile.value = stored.profile
        AuthResult.Success
    }

    /** Validates and creates a local account, then signs in. */
    override suspend fun signUp(name: String, email: String, password: String): AuthResult = mutex.withLock {
        val normalized = email.trim().lowercase()
        CheckoutValidator.validateName(name)?.let { return@withLock AuthResult.Failure(it) }
        CheckoutValidator.validateEmail(normalized)?.let { return@withLock AuthResult.Failure(it) }
        CheckoutValidator.validatePassword(password)?.let { return@withLock AuthResult.Failure(it) }
        if (queries.selectAccountByEmail(normalized).executeAsOneOrNull() != null) {
            return@withLock AuthResult.Failure("An account with that email already exists.")
        }
        persist(UserProfile(id = newId("user"), name = name.trim(), email = normalized, phone = "", guest = false), password)
        AuthResult.Success
    }

    /** Starts a guest session. */
    override suspend fun continueAsGuest() = mutex.withLock {
        persist(guestProfile(), "")
    }

    /** Validates the email; the demo never sends mail, so it explains how to get in instead. */
    override suspend fun requestPasswordReset(email: String): AuthResult {
        val normalized = email.trim().lowercase()
        CheckoutValidator.validateEmail(normalized)?.let { return AuthResult.Failure(it) }
        return AuthResult.Failure(
            "This demo doesn’t send email. Sign in with ${CommercePolicy.DEMO_EMAIL} and password ${CommercePolicy.DEMO_PASSWORD}, or create a new account.",
        )
    }

    /** Clears the session id. */
    override suspend fun signOut() = mutex.withLock {
        queries.upsertPref(KEY_SESSION, "")
        _profile.value = null
    }

    /** Updates name and phone on the stored account. */
    override suspend fun updateProfile(name: String, phone: String): AuthResult = mutex.withLock {
        val current = _profile.value ?: return@withLock AuthResult.Failure("Sign in to update your profile.")
        CheckoutValidator.validateName(name)?.let { return@withLock AuthResult.Failure(it) }
        val digits = phone.filter { it.isDigit() }
        if (digits.isNotEmpty() && digits.length != 10) return@withLock AuthResult.Failure("Enter a 10-digit mobile number.")
        val updated = current.copy(name = name.trim(), phone = digits)
        queries.selectAccountById(current.id).executeAsOneOrNull()?.let { existing ->
            val stored = json.decodeFromString(StoredAccount.serializer(), existing.payload)
            queries.upsertAccount(updated.id, updated.email.lowercase(), json.encodeToString(StoredAccount.serializer(), StoredAccount(updated, stored.password)))
        }
        _profile.value = updated
        AuthResult.Success
    }

    /** Remembers that onboarding was shown. */
    override suspend fun completeOnboarding() = mutex.withLock {
        queries.upsertPref(KEY_ONBOARDING, "true")
        _onboarding.value = true
    }

    /** Writes the account and session id. */
    private fun persist(profile: UserProfile, password: String) {
        queries.upsertAccount(profile.id, profile.email.lowercase(), json.encodeToString(StoredAccount.serializer(), StoredAccount(profile, password)))
        queries.upsertPref(KEY_SESSION, profile.id)
        _profile.value = profile
    }

    /** Restores the session saved by the last launch. */
    private fun loadSession(): UserProfile? {
        val id = queries.selectPref(KEY_SESSION).executeAsOneOrNull().orEmpty()
        if (id.isBlank()) return null
        val row = queries.selectAccountById(id).executeAsOneOrNull()
        if (row != null) return runCatching { json.decodeFromString(StoredAccount.serializer(), row.payload).profile }.getOrNull()
        return if (id == GUEST_ID) guestProfile() else null
    }

    /** The guest profile. */
    private fun guestProfile() = UserProfile(id = GUEST_ID, name = "Guest", email = "", phone = "", guest = true)

    /** The demo profile used by the "Enter with demo account" button. */
    private fun demoProfile() = UserProfile(
        id = "demo-avery",
        name = "Avery Lane",
        email = CommercePolicy.DEMO_EMAIL,
        phone = "9847012345",
        guest = false,
    )

    private companion object {
        const val KEY_SESSION = "session_user_id"
        const val KEY_ONBOARDING = "onboarding_complete"
        const val GUEST_ID = "guest"
    }
}

/** Seeds the demo account with two addresses, a delivered order and two wishlist items. */
class DemoSeeder(
    private val addresses: AddressRepository,
    private val orders: OrderRepository,
    private val wishlist: WishlistRepository,
    private val account: AccountRepository,
) : DemoContentSeeder {
    /** Seeds only for the demo account and only where data is missing, so it is safe to call repeatedly. */
    override suspend fun seedIfDemo() {
        val profile = account.profile.value ?: return
        if (profile.email != CommercePolicy.DEMO_EMAIL) return
        if (addresses.addresses.value.isEmpty()) {
            addresses.save(Address("addr_demo_home", "Home", "Avery Lane", "9847012345", "14 Palm Avenue", "Fort Kochi", "Kochi", "Kerala", "682001", true))
            addresses.save(Address("addr_demo_studio", "Studio", "Avery Lane", "9847012345", "8 River Road", "Second floor", "Kochi", "Kerala", "682011", false))
        }
        if (orders.find("NC-10428") == null) {
            val product = MockCatalog.products.first()
            val variant = product.variants.first { it.stock > 0 }
            orders.save(
                Order(
                    id = "NC-10428",
                    placedAt = 1_761_000_000_000,
                    status = OrderStatus.Delivered,
                    items = listOf(
                        OrderItem(product.id, variant.id, product.name, "${variant.color} / ${variant.size}", product.images.first(), product.priceFor(variant), 1),
                    ),
                    subtotal = product.price,
                    discount = 0,
                    delivery = 0,
                    total = product.price,
                    addressSummary = "Avery Lane, 14 Palm Avenue, Kochi 682001",
                    deliveryName = "Standard",
                    paymentLabel = "Demo card",
                    paymentReference = "SIM-10428",
                    simulated = true,
                ),
            )
        }
        if (wishlist.productIds.value.isEmpty()) {
            wishlist.toggle("linen-shirt")
            wishlist.toggle("minimal-watch")
        }
    }
}
