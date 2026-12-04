package com.dev.novacart.data.repository

import com.dev.novacart.core.util.nowMillis
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.ThemeMode
import com.dev.novacart.domain.model.UserPreferences
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PreferencesRepository
import com.dev.novacart.domain.repository.RecentlyViewedRepository
import com.dev.novacart.domain.repository.ReviewRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Saved addresses stored as JSON rows. Exactly one address is ever the default. */
class SqlAddressRepository(
    database: NovaDatabase,
    private val json: Json,
) : AddressRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _addresses = MutableStateFlow(read())
    override val addresses: StateFlow<List<Address>> = _addresses.asStateFlow()

    /** Upserts [address]; when it becomes default every other address loses the flag. */
    override suspend fun save(address: Address) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val current = _addresses.value
            val normalized = if (address.isDefault || current.none { it.id != address.id }) address.copy(isDefault = true) else address
            val others = current.filterNot { it.id == normalized.id }
                .map { if (normalized.isDefault) it.copy(isDefault = false) else it }
            write(others + normalized)
        }
    }

    /** Deletes an address and promotes the next one to default when needed. */
    override suspend fun delete(id: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.deleteAddress(id)
            val remaining = _addresses.value.filterNot { it.id == id }
            val fixed = if (remaining.isNotEmpty() && remaining.none { it.isDefault }) {
                listOf(remaining.first().copy(isDefault = true)) + remaining.drop(1)
            } else {
                remaining
            }
            write(fixed)
        }
    }

    /** Persists [next] in one transaction and publishes it default-first. */
    private fun write(next: List<Address>) {
        queries.transaction {
            next.forEach { item -> queries.upsertAddress(item.id, json.encodeToString(Address.serializer(), item)) }
        }
        _addresses.value = next.sortedByDescending { it.isDefault }
    }

    /** Loads addresses, skipping rows that no longer decode. */
    private fun read(): List<Address> = queries.selectAddresses().executeAsList().mapNotNull { row ->
        runCatching { json.decodeFromString(Address.serializer(), row.payload) }.getOrNull()
    }.sortedByDescending { it.isDefault }
}

/** Orders stored as JSON rows, newest first. */
class SqlOrderRepository(
    database: NovaDatabase,
    private val json: Json,
) : OrderRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _orders = MutableStateFlow(read())
    override val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    /** Inserts [order] unless an order with the same id already exists. */
    override suspend fun save(order: Order) = mutex.withLock {
        withContext(Dispatchers.Default) {
            if (queries.selectOrder(order.id).executeAsOneOrNull() == null) {
                queries.insertOrder(order.id, order.placedAt, json.encodeToString(Order.serializer(), order))
            }
            _orders.value = read()
        }
    }

    /** Replaces the stored payload of an existing order. */
    override suspend fun update(order: Order) = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.updateOrder(json.encodeToString(Order.serializer(), order), order.id)
            _orders.value = read()
        }
    }

    /** Finds an order in memory. */
    override fun find(id: String): Order? = _orders.value.firstOrNull { it.id == id }

    /** Loads orders, skipping rows that no longer decode. */
    private fun read(): List<Order> = queries.selectOrders().executeAsList().mapNotNull { row ->
        runCatching { json.decodeFromString(Order.serializer(), row.payload) }.getOrNull()
    }
}

/** Preferences stored as a single JSON document under one key. */
class SqlPreferencesRepository(
    database: NovaDatabase,
    private val json: Json,
) : PreferencesRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _preferences = MutableStateFlow(read())
    override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    /** Persists the theme. */
    override suspend fun setTheme(mode: ThemeMode) = update { it.copy(theme = mode) }

    /** Persists notification toggles. */
    override suspend fun setNotifications(enabled: Boolean, orderUpdates: Boolean, offers: Boolean) = update {
        it.copy(notificationsEnabled = enabled, orderUpdates = orderUpdates, offers = offers)
    }

    /** Adds a search term to the front of the list, de-duplicated and capped at eight. */
    override suspend fun addRecentSearch(query: String) = update { current ->
        val cleaned = query.trim()
        if (cleaned.isBlank()) {
            current
        } else {
            current.copy(recentSearches = (listOf(cleaned) + current.recentSearches.filterNot { it.equals(cleaned, true) }).take(8))
        }
    }

    /** Clears recent searches. */
    override suspend fun clearRecentSearches() = update { it.copy(recentSearches = emptyList()) }

    /** Marks one notification as read. */
    override suspend fun markNotificationRead(id: String) = update {
        it.copy(readNotificationIds = (it.readNotificationIds + id).distinct())
    }

    /** Marks several notifications as read. */
    override suspend fun markAllNotificationsRead(ids: List<String>) = update {
        it.copy(readNotificationIds = (it.readNotificationIds + ids).distinct())
    }

    /** Stores a support ticket reference. */
    override suspend fun addSupportTicket(reference: String) = update {
        it.copy(supportTickets = listOf(reference) + it.supportTickets)
    }

    /** Applies [transform] and persists the result atomically. */
    private suspend fun update(transform: (UserPreferences) -> UserPreferences) = mutex.withLock {
        val next = transform(_preferences.value)
        queries.upsertPref("preferences", json.encodeToString(UserPreferences.serializer(), next))
        _preferences.value = next
    }

    /** Loads preferences, falling back to defaults when missing or corrupt. */
    private fun read(): UserPreferences {
        val raw = queries.selectPref("preferences").executeAsOneOrNull() ?: return UserPreferences()
        return runCatching { json.decodeFromString(UserPreferences.serializer(), raw) }.getOrDefault(UserPreferences())
    }
}

/** Reviews written on this device. */
class SqlReviewRepository(
    database: NovaDatabase,
    private val json: Json,
) : ReviewRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _reviews = MutableStateFlow(read())
    override val userReviews: StateFlow<List<ProductReview>> = _reviews.asStateFlow()

    /** Stores [review] and republishes the list. */
    override suspend fun submit(review: ProductReview) = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.insertReview(review.id, review.productId, review.createdAt, json.encodeToString(ProductReview.serializer(), review))
            _reviews.value = read()
        }
    }

    /** Loads reviews, newest first. */
    private fun read(): List<ProductReview> = queries.selectReviews().executeAsList().mapNotNull { payload ->
        runCatching { json.decodeFromString(ProductReview.serializer(), payload) }.getOrNull()
    }
}

/** Browsing history capped at [CommercePolicy.RECENTLY_VIEWED_LIMIT] products. */
class SqlRecentlyViewedRepository(
    database: NovaDatabase,
) : RecentlyViewedRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _ids = MutableStateFlow(read())
    override val productIds: StateFlow<List<String>> = _ids.asStateFlow()
    private var lastStamp = 0L

    /** Moves [productId] to the front and trims the oldest entries. Timestamps are strictly increasing. */
    override suspend fun record(productId: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            lastStamp = maxOf(nowMillis(), lastStamp + 1)
            queries.transaction {
                queries.upsertRecentlyViewed(productId, lastStamp)
                queries.trimRecentlyViewed(CommercePolicy.RECENTLY_VIEWED_LIMIT.toLong())
            }
            _ids.value = read()
        }
    }

    /** Clears the history. */
    override suspend fun clear() = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.clearRecentlyViewed()
            _ids.value = emptyList()
        }
    }

    /** Loads ids, newest first. */
    private fun read(): List<String> = queries.selectRecentlyViewed().executeAsList()
}
