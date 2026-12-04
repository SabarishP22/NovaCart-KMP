package com.dev.novacart.data.repository

import com.dev.novacart.core.util.newId
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CartBook
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.logic.WishlistBook
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.AuthResult
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.OrderItem
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.model.StoredAccount
import com.dev.novacart.domain.model.ThemeMode
import com.dev.novacart.domain.model.UserPreferences
import com.dev.novacart.domain.model.UserProfile
import com.dev.novacart.domain.repository.AccountRepository
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRemoteDataSource
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogSnapshot
import com.dev.novacart.domain.repository.CatalogState
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PreferencesRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MockCatalogRemoteDataSource : CatalogRemoteDataSource {
    override suspend fun fetchCatalog(): CatalogSnapshot {
        delay(180)
        return CatalogSnapshot(MockCatalog.categories, MockCatalog.products)
    }
}

class CatalogRepositoryImpl(
    private val remote: CatalogRemoteDataSource,
) : CatalogRepository {
    private val _catalog = MutableStateFlow(CatalogState())
    override val catalog: StateFlow<CatalogState> = _catalog.asStateFlow()

    override suspend fun refresh() {
        _catalog.update { it.copy(loading = true, error = null) }
        try {
            val snapshot = remote.fetchCatalog()
            _catalog.value = CatalogState(
                loading = false,
                categories = snapshot.categories,
                products = snapshot.products,
            )
        } catch (_: Throwable) {
            _catalog.update { it.copy(loading = false, error = "We couldn’t load the collection. Check your connection and try again.") }
        }
    }

    override fun product(id: String): com.dev.novacart.domain.model.Product? =
        _catalog.value.products.firstOrNull { it.id == id }
}

class SqlCartRepository(
    private val database: NovaDatabase,
    private val catalog: CatalogRepository,
) : CartRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _lines = MutableStateFlow(read())
    override val lines: StateFlow<List<PersistedCartLine>> = _lines.asStateFlow()

    override suspend fun add(productId: String, variantId: String, quantity: Int): CartUpdate = mutex.withLock {
        withContext(Dispatchers.Default) {
            val product = catalog.product(productId) ?: return@withContext CartUpdate.Unavailable
            val variant = product.variant(variantId) ?: return@withContext CartUpdate.Unavailable
            val (next, result) = CartBook.add(_lines.value, productId, variantId, quantity, variant.stock)
            if (result is CartUpdate.Updated) persist(next)
            result
        }
    }

    override suspend fun setQuantity(lineId: String, quantity: Int): CartUpdate = mutex.withLock {
        withContext(Dispatchers.Default) {
            val line = _lines.value.firstOrNull { it.lineId == lineId } ?: return@withContext CartUpdate.Unavailable
            val product = catalog.product(line.productId) ?: return@withContext CartUpdate.Unavailable
            val variant = product.variant(line.variantId) ?: return@withContext CartUpdate.Unavailable
            val (next, result) = CartBook.setQuantity(_lines.value, lineId, quantity, variant.stock)
            if (result is CartUpdate.Updated) persist(next)
            result
        }
    }

    override suspend fun clear() = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.clearCart()
            _lines.value = emptyList()
        }
    }

    private fun persist(lines: List<PersistedCartLine>) {
        queries.transaction {
            queries.clearCart()
            lines.forEach { line ->
                queries.upsertCart(line.lineId, line.productId, line.variantId, line.quantity.toLong())
            }
        }
        _lines.value = lines
    }

    private fun read(): List<PersistedCartLine> = queries.selectCart().executeAsList().map { row ->
        PersistedCartLine(row.lineId, row.productId, row.variantId, row.quantity.toInt())
    }
}

class SqlWishlistRepository(
    database: NovaDatabase,
) : WishlistRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _ids = MutableStateFlow(read())
    override val productIds: StateFlow<Set<String>> = _ids.asStateFlow()

    override suspend fun toggle(productId: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val next = WishlistBook.toggle(_ids.value, productId)
            if (productId in next) {
                queries.upsertWishlist(productId, Clock.System.now().toEpochMilliseconds())
            } else {
                queries.deleteWishlist(productId)
            }
            _ids.value = next
        }
    }

    private fun read(): Set<String> = queries.selectWishlist().executeAsList().map { it.productId }.toSet()
}

class SqlAddressRepository(
    private val database: NovaDatabase,
    private val json: Json,
) : AddressRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _addresses = MutableStateFlow(read())
    override val addresses: StateFlow<List<Address>> = _addresses.asStateFlow()

    override suspend fun save(address: Address) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val current = _addresses.value
            val normalized = if (address.isDefault || current.isEmpty()) {
                address.copy(isDefault = true)
            } else {
                address
            }
            val next = current.filterNot { it.id == normalized.id }.let { others ->
                val cleared = if (normalized.isDefault) others.map { it.copy(isDefault = false) } else others
                cleared + normalized
            }
            queries.transaction {
                next.forEach { item -> queries.upsertAddress(item.id, json.encodeToString(item)) }
            }
            _addresses.value = next.sortedByDescending { it.isDefault }
        }
    }

    override suspend fun delete(id: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.deleteAddress(id)
            val remaining = _addresses.value.filterNot { it.id == id }
            if (remaining.isNotEmpty() && remaining.none { it.isDefault }) {
                saveUnlocked(remaining.first().copy(isDefault = true), remaining.drop(1))
            } else {
                _addresses.value = remaining
            }
        }
    }

    private fun saveUnlocked(defaulted: Address, others: List<Address>) {
        val next = listOf(defaulted) + others.map { it.copy(isDefault = false) }
        queries.transaction {
            next.forEach { item -> queries.upsertAddress(item.id, json.encodeToString(item)) }
        }
        _addresses.value = next
    }

    private fun read(): List<Address> = queries.selectAddresses().executeAsList().mapNotNull { row ->
        runCatching { json.decodeFromString<Address>(row.payload) }.getOrNull()
    }.sortedByDescending { it.isDefault }
}

class SqlOrderRepository(
    private val database: NovaDatabase,
    private val json: Json,
) : OrderRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _orders = MutableStateFlow(read())
    override val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    override suspend fun save(order: Order) = mutex.withLock {
        withContext(Dispatchers.Default) {
            if (queries.selectOrder(order.id).executeAsOneOrNull() == null) {
                queries.insertOrder(order.id, order.placedAt, json.encodeToString(order))
            }
            _orders.value = read()
        }
    }

    override fun find(id: String): Order? = _orders.value.firstOrNull { it.id == id }

    private fun read(): List<Order> = queries.selectOrders().executeAsList().mapNotNull { row ->
        runCatching { json.decodeFromString<Order>(row.payload) }.getOrNull()
    }
}

class SqlAccountRepository(
    private val database: NovaDatabase,
    private val json: Json,
) : AccountRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _profile = MutableStateFlow(loadSession())
    private val _onboarding = MutableStateFlow(queries.selectPref("onboarding_complete").executeAsOneOrNull() == "true")
    override val profile: StateFlow<UserProfile?> = _profile.asStateFlow()
    override val onboardingComplete: StateFlow<Boolean> = _onboarding.asStateFlow()

    override suspend fun signIn(email: String, password: String): AuthResult = mutex.withLock {
        val normalized = email.trim().lowercase()
        val emailError = com.dev.novacart.domain.logic.CheckoutValidator.validateEmail(normalized)
        if (emailError != null) return@withLock AuthResult.Failure(emailError)
        if (password.isBlank()) return@withLock AuthResult.Failure("Enter your password.")
        val row = queries.selectAccountByEmail(normalized).executeAsOneOrNull()
        if (row == null && normalized == CommercePolicy.DEMO_EMAIL && password == CommercePolicy.DEMO_PASSWORD) {
            val profile = demoProfile()
            persist(profile, password)
            return@withLock AuthResult.Success
        }
        if (row == null) return@withLock AuthResult.Failure("We couldn’t find an account with that email.")
        val stored = json.decodeFromString<StoredAccount>(row.payload)
        if (stored.password != password) return@withLock AuthResult.Failure("That password doesn’t match.")
        queries.upsertPref("session_user_id", stored.profile.id)
        _profile.value = stored.profile
        AuthResult.Success
    }

    override suspend fun signUp(name: String, email: String, password: String): AuthResult = mutex.withLock {
        val normalized = email.trim().lowercase()
        com.dev.novacart.domain.logic.CheckoutValidator.validateName(name)?.let { return@withLock AuthResult.Failure(it) }
        com.dev.novacart.domain.logic.CheckoutValidator.validateEmail(normalized)?.let { return@withLock AuthResult.Failure(it) }
        com.dev.novacart.domain.logic.CheckoutValidator.validatePassword(password)?.let { return@withLock AuthResult.Failure(it) }
        if (queries.selectAccountByEmail(normalized).executeAsOneOrNull() != null) {
            return@withLock AuthResult.Failure("An account with that email already exists.")
        }
        val profile = UserProfile(
            id = newId("user"),
            name = name.trim(),
            email = normalized,
            phone = "",
            guest = false,
        )
        persist(profile, password)
        AuthResult.Success
    }

    override suspend fun continueAsGuest() = mutex.withLock {
        val profile = UserProfile(id = "guest", name = "Guest", email = "", phone = "", guest = true)
        persist(profile, "")
    }

    override suspend fun requestPasswordReset(email: String): AuthResult {
        val normalized = email.trim().lowercase()
        com.dev.novacart.domain.logic.CheckoutValidator.validateEmail(normalized)?.let { return AuthResult.Failure(it) }
        return AuthResult.Failure(
            "This demo doesn’t send email. Sign in with avery@novacart.app and password studio, or create a new account.",
        )
    }

    override suspend fun signOut() = mutex.withLock {
        queries.upsertPref("session_user_id", "")
        _profile.value = null
    }

    override suspend fun updateProfile(name: String, phone: String): AuthResult = mutex.withLock {
        val current = _profile.value ?: return@withLock AuthResult.Failure("Sign in to update your profile.")
        com.dev.novacart.domain.logic.CheckoutValidator.validateName(name)?.let { return@withLock AuthResult.Failure(it) }
        val digits = phone.filter { it.isDigit() }
        if (digits.isNotEmpty() && digits.length != 10) {
            return@withLock AuthResult.Failure("Enter a 10-digit mobile number.")
        }
        val updated = current.copy(name = name.trim(), phone = digits)
        val existing = queries.selectAccountById(current.id).executeAsOneOrNull()
        if (existing != null) {
            val stored = json.decodeFromString<StoredAccount>(existing.payload)
            queries.upsertAccount(updated.id, updated.email.lowercase(), json.encodeToString(StoredAccount(updated, stored.password)))
        }
        _profile.value = updated
        AuthResult.Success
    }

    override suspend fun completeOnboarding() = mutex.withLock {
        queries.upsertPref("onboarding_complete", "true")
        _onboarding.value = true
    }

    private fun persist(profile: UserProfile, password: String) {
        queries.upsertAccount(profile.id, profile.email.lowercase(), json.encodeToString(StoredAccount(profile, password)))
        queries.upsertPref("session_user_id", profile.id)
        _profile.value = profile
    }

    private fun loadSession(): UserProfile? {
        val id = queries.selectPref("session_user_id").executeAsOneOrNull().orEmpty()
        if (id.isBlank()) return null
        val row = queries.selectAccountById(id).executeAsOneOrNull()
        if (row != null) {
            return runCatching { json.decodeFromString<StoredAccount>(row.payload).profile }.getOrNull()
        }
        return if (id == "guest") {
            UserProfile(id = "guest", name = "Guest", email = "", phone = "", guest = true)
        } else {
            null
        }
    }

    private fun demoProfile() = UserProfile(
        id = "demo-avery",
        name = "Avery Lane",
        email = CommercePolicy.DEMO_EMAIL,
        phone = "9847012345",
        guest = false,
    )
}

class SqlPreferencesRepository(
    private val database: NovaDatabase,
    private val json: Json,
) : PreferencesRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _preferences = MutableStateFlow(read())
    override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    override suspend fun setTheme(mode: ThemeMode) = update { it.copy(theme = mode) }

    override suspend fun setNotifications(enabled: Boolean, orderUpdates: Boolean, offers: Boolean) = update {
        it.copy(notificationsEnabled = enabled, orderUpdates = orderUpdates, offers = offers)
    }

    override suspend fun addRecentSearch(query: String) = update { current ->
        val cleaned = query.trim()
        if (cleaned.isBlank()) current
        else current.copy(recentSearches = (listOf(cleaned) + current.recentSearches.filterNot { it.equals(cleaned, true) }).take(8))
    }

    override suspend fun markNotificationRead(id: String) = update {
        it.copy(readNotificationIds = (it.readNotificationIds + id).distinct())
    }

    override suspend fun markAllNotificationsRead(ids: List<String>) = update {
        it.copy(readNotificationIds = (it.readNotificationIds + ids).distinct())
    }

    override suspend fun addSupportTicket(reference: String) = update {
        it.copy(supportTickets = listOf(reference) + it.supportTickets)
    }

    private suspend fun update(transform: (UserPreferences) -> UserPreferences) = mutex.withLock {
        val next = transform(_preferences.value)
        queries.upsertPref("preferences", json.encodeToString(next))
        _preferences.value = next
    }

    private fun read(): UserPreferences {
        val raw = queries.selectPref("preferences").executeAsOneOrNull() ?: return UserPreferences()
        return runCatching { json.decodeFromString<UserPreferences>(raw) }.getOrDefault(UserPreferences())
    }
}

class DemoSeeder(
    private val addresses: AddressRepository,
    private val orders: OrderRepository,
    private val wishlist: WishlistRepository,
    private val account: AccountRepository,
) {
    suspend fun seedIfDemo() {
        val profile = account.profile.value ?: return
        if (profile.email != CommercePolicy.DEMO_EMAIL) return
        if (addresses.addresses.value.isEmpty()) {
            addresses.save(
                Address(
                    id = "addr_demo_home",
                    label = "Home",
                    fullName = "Avery Lane",
                    phone = "9847012345",
                    line1 = "14 Palm Avenue",
                    line2 = "Fort Kochi",
                    city = "Kochi",
                    state = "Kerala",
                    postalCode = "682001",
                    isDefault = true,
                ),
            )
            addresses.save(
                Address(
                    id = "addr_demo_studio",
                    label = "Studio",
                    fullName = "Avery Lane",
                    phone = "9847012345",
                    line1 = "8 River Road",
                    line2 = "Second floor",
                    city = "Kochi",
                    state = "Kerala",
                    postalCode = "682011",
                    isDefault = false,
                ),
            )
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
                        OrderItem(
                            productId = product.id,
                            variantId = variant.id,
                            name = product.name,
                            variantLabel = "${variant.color} / ${variant.size}",
                            imageUrl = product.images.first(),
                            unitPrice = product.priceFor(variant),
                            quantity = 1,
                        ),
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
