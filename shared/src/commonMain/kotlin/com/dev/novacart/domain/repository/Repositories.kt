package com.dev.novacart.domain.repository

import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AppNotification
import com.dev.novacart.domain.model.AuthResult
import com.dev.novacart.domain.model.Banner
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Category
import com.dev.novacart.domain.model.Coupon
import com.dev.novacart.domain.model.FlashSale
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.PaymentRequest
import com.dev.novacart.domain.model.PaymentResult
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.ThemeMode
import com.dev.novacart.domain.model.UserPreferences
import com.dev.novacart.domain.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

/*
 * Repository contracts. The domain layer depends only on these interfaces;
 * the data layer supplies SQLDelight and mock implementations through Koin.
 */

/** Raw catalog payload returned by a remote source. */
data class CatalogSnapshot(
    val categories: List<Category>,
    val products: List<Product>,
)

/** Observable catalog with loading and error state for the UI. */
data class CatalogState(
    val loading: Boolean = true,
    val error: String? = null,
    val categories: List<Category> = emptyList(),
    val products: List<Product> = emptyList(),
)

/** Network seam for the catalog. Swap the mock for a Ktor implementation when an API exists. */
interface CatalogRemoteDataSource {
    /** Fetches the full catalog. Throws on network failure. */
    suspend fun fetchCatalog(): CatalogSnapshot
}

/** Single source of truth for categories and products. */
interface CatalogRepository {
    val catalog: StateFlow<CatalogState>

    /** Reloads the catalog from the remote source, keeping stale data visible while loading. */
    suspend fun refresh()

    /** Returns a product by id from the in-memory snapshot. */
    fun product(id: String): Product?
}

/** Product ids the shopper has hearted. */
interface WishlistRepository {
    val productIds: StateFlow<Set<String>>

    /** Adds the product when absent, removes it when present. */
    suspend fun toggle(productId: String)
}

/** The bag plus the "saved for later" shelf underneath it. */
interface CartRepository {
    val lines: StateFlow<List<PersistedCartLine>>
    val savedForLater: StateFlow<List<PersistedCartLine>>

    /** Adds [quantity] units of a variant, respecting stock. */
    suspend fun add(productId: String, variantId: String, quantity: Int = 1): CartUpdate

    /** Sets an exact quantity; zero removes the line. */
    suspend fun setQuantity(lineId: String, quantity: Int): CartUpdate

    /** Removes a line from the bag. */
    suspend fun remove(lineId: String)

    /** Moves a bag line to the saved-for-later shelf. */
    suspend fun saveForLater(lineId: String)

    /** Moves a saved line back into the bag with quantity 1. */
    suspend fun moveToCart(lineId: String): CartUpdate

    /** Deletes a line from the saved-for-later shelf. */
    suspend fun removeSaved(lineId: String)

    /** Empties the bag (saved items are kept). */
    suspend fun clear()
}

/** Saved delivery addresses. */
interface AddressRepository {
    val addresses: StateFlow<List<Address>>

    /** Inserts or updates an address and keeps exactly one default. */
    suspend fun save(address: Address)

    /** Deletes an address and promotes another to default if needed. */
    suspend fun delete(id: String)
}

/** Placed orders, newest first. */
interface OrderRepository {
    val orders: StateFlow<List<Order>>

    /** Stores a new order. Saving the same id twice is ignored. */
    suspend fun save(order: Order)

    /** Replaces an existing order, e.g. after cancellation. */
    suspend fun update(order: Order)

    /** Returns an order by id from memory. */
    fun find(id: String): Order?
}

/** Local account store and session. */
interface AccountRepository {
    val profile: StateFlow<UserProfile?>
    val onboardingComplete: StateFlow<Boolean>

    /** Signs in with email and password. */
    suspend fun signIn(email: String, password: String): AuthResult

    /** Creates a local account and signs in. */
    suspend fun signUp(name: String, email: String, password: String): AuthResult

    /** Starts a guest session. */
    suspend fun continueAsGuest()

    /** Simulates a password reset request. */
    suspend fun requestPasswordReset(email: String): AuthResult

    /** Ends the session. */
    suspend fun signOut()

    /** Updates name and phone on the current profile. */
    suspend fun updateProfile(name: String, phone: String): AuthResult

    /** Marks onboarding as seen. */
    suspend fun completeOnboarding()
}

/** Theme, notification toggles, recent searches and other small preferences. */
interface PreferencesRepository {
    val preferences: StateFlow<UserPreferences>

    /** Persists the theme choice. */
    suspend fun setTheme(mode: ThemeMode)

    /** Persists notification toggles. */
    suspend fun setNotifications(enabled: Boolean, orderUpdates: Boolean, offers: Boolean)

    /** Pushes a search term to the front of the recent list. */
    suspend fun addRecentSearch(query: String)

    /** Clears the recent search list. */
    suspend fun clearRecentSearches()

    /** Marks one notification as read. */
    suspend fun markNotificationRead(id: String)

    /** Marks several notifications as read. */
    suspend fun markAllNotificationsRead(ids: List<String>)

    /** Records a local support ticket reference. */
    suspend fun addSupportTicket(reference: String)
}

/** Reviews written by the shopper on this device. */
interface ReviewRepository {
    val userReviews: StateFlow<List<ProductReview>>

    /** Stores a new review. */
    suspend fun submit(review: ProductReview)
}

/** Products the shopper opened recently, newest first. */
interface RecentlyViewedRepository {
    val productIds: StateFlow<List<String>>

    /** Moves [productId] to the front of the history. */
    suspend fun record(productId: String)

    /** Clears the history. */
    suspend fun clear()
}

/** Merchandising content: banners, flash sale, coupons and inbox. */
interface PromotionRepository {
    /** Hero carousel slides. */
    fun banners(): List<Banner>

    /** The current flash sale window relative to [now]. */
    fun flashSale(now: Long): FlashSale

    /** Coupons the shopper can apply. */
    fun coupons(): List<Coupon>

    /** Inbox messages. */
    fun notifications(): List<AppNotification>
}

/** Payment provider seam. */
interface PaymentGateway {
    /** Authorises a charge. */
    suspend fun authorize(request: PaymentRequest): PaymentResult
}
