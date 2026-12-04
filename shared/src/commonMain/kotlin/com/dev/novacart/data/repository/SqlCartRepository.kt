package com.dev.novacart.data.repository

import com.dev.novacart.core.util.nowMillis
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.domain.logic.CartBook
import com.dev.novacart.domain.logic.WishlistBook
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.WishlistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Bag and saved-for-later shelf backed by SQLDelight. Writes are serialised with a
 * [Mutex] and the in-memory [StateFlow]s are updated only after the database commits.
 */
class SqlCartRepository(
    database: NovaDatabase,
    private val catalog: CatalogRepository,
) : CartRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _lines = MutableStateFlow(readCart())
    private val _saved = MutableStateFlow(readSaved())
    override val lines: StateFlow<List<PersistedCartLine>> = _lines.asStateFlow()
    override val savedForLater: StateFlow<List<PersistedCartLine>> = _saved.asStateFlow()

    /** Adds units of a variant after checking live stock. */
    override suspend fun add(productId: String, variantId: String, quantity: Int): CartUpdate = mutex.withLock {
        withContext(Dispatchers.Default) {
            val variant = catalog.product(productId)?.variant(variantId) ?: return@withContext CartUpdate.Unavailable
            val (next, result) = CartBook.add(_lines.value, productId, variantId, quantity, variant.stock)
            if (result is CartUpdate.Updated) persistCart(next)
            result
        }
    }

    /** Sets an exact quantity after checking live stock. */
    override suspend fun setQuantity(lineId: String, quantity: Int): CartUpdate = mutex.withLock {
        withContext(Dispatchers.Default) {
            val line = _lines.value.firstOrNull { it.lineId == lineId } ?: return@withContext CartUpdate.Unavailable
            val variant = catalog.product(line.productId)?.variant(line.variantId) ?: return@withContext CartUpdate.Unavailable
            val (next, result) = CartBook.setQuantity(_lines.value, lineId, quantity, variant.stock)
            if (result is CartUpdate.Updated) persistCart(next)
            result
        }
    }

    /** Deletes a bag line. */
    override suspend fun remove(lineId: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.deleteCartLine(lineId)
            _lines.value = _lines.value.filterNot { it.lineId == lineId }
        }
    }

    /** Moves a bag line to the saved shelf in one transaction. */
    override suspend fun saveForLater(lineId: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val line = _lines.value.firstOrNull { it.lineId == lineId } ?: return@withContext
            queries.transaction {
                queries.deleteCartLine(lineId)
                queries.upsertSaved(line.lineId, line.productId, line.variantId, nowMillis())
            }
            _lines.value = _lines.value.filterNot { it.lineId == lineId }
            _saved.value = readSaved()
        }
    }

    /** Moves a saved line back into the bag with quantity 1, if stock allows. */
    override suspend fun moveToCart(lineId: String): CartUpdate = mutex.withLock {
        withContext(Dispatchers.Default) {
            val saved = _saved.value.firstOrNull { it.lineId == lineId } ?: return@withContext CartUpdate.Unavailable
            val variant = catalog.product(saved.productId)?.variant(saved.variantId) ?: return@withContext CartUpdate.Unavailable
            val (next, result) = CartBook.add(_lines.value, saved.productId, saved.variantId, 1, variant.stock)
            if (result is CartUpdate.Updated) {
                queries.transaction {
                    queries.deleteSaved(lineId)
                    writeCart(next)
                }
                _lines.value = next
                _saved.value = _saved.value.filterNot { it.lineId == lineId }
            }
            result
        }
    }

    /** Deletes a saved line. */
    override suspend fun removeSaved(lineId: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.deleteSaved(lineId)
            _saved.value = _saved.value.filterNot { it.lineId == lineId }
        }
    }

    /** Empties the bag. */
    override suspend fun clear() = mutex.withLock {
        withContext(Dispatchers.Default) {
            queries.clearCart()
            _lines.value = emptyList()
        }
    }

    /** Rewrites the bag table and publishes the new lines. */
    private fun persistCart(lines: List<PersistedCartLine>) {
        queries.transaction { writeCart(lines) }
        _lines.value = lines
    }

    /** Replaces every bag row; call inside a transaction. */
    private fun writeCart(lines: List<PersistedCartLine>) {
        queries.clearCart()
        lines.forEach { line ->
            queries.upsertCart(line.lineId, line.productId, line.variantId, line.quantity.toLong())
        }
    }

    /** Loads bag rows from disk. */
    private fun readCart(): List<PersistedCartLine> = queries.selectCart().executeAsList().map { row ->
        PersistedCartLine(row.lineId, row.productId, row.variantId, row.quantity.toInt())
    }

    /** Loads saved rows from disk. */
    private fun readSaved(): List<PersistedCartLine> = queries.selectSaved().executeAsList().map { row ->
        PersistedCartLine(row.lineId, row.productId, row.variantId, 1)
    }
}

/** Wishlist backed by SQLDelight. */
class SqlWishlistRepository(
    database: NovaDatabase,
) : WishlistRepository {
    private val queries = database.novaDatabaseQueries
    private val mutex = Mutex()
    private val _ids = MutableStateFlow(read())
    override val productIds: StateFlow<Set<String>> = _ids.asStateFlow()

    /** Adds or removes [productId]. */
    override suspend fun toggle(productId: String) = mutex.withLock {
        withContext(Dispatchers.Default) {
            val next = WishlistBook.toggle(_ids.value, productId)
            if (productId in next) {
                queries.upsertWishlist(productId, nowMillis())
            } else {
                queries.deleteWishlist(productId)
            }
            _ids.value = next
        }
    }

    /** Loads saved ids from disk. */
    private fun read(): Set<String> = queries.selectWishlist().executeAsList().map { it.productId }.toSet()
}
