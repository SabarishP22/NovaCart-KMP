package com.dev.novacart

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.data.repository.SqlCartRepository
import com.dev.novacart.data.repository.SqlRecentlyViewedRepository
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

/** SQLDelight repositories against a real in-memory SQLite database (JVM driver). */
class SqlRepositoriesTest {
    /** Creates a fresh database with the current schema. */
    private fun database(): NovaDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NovaDatabase.Schema.create(driver)
        return NovaDatabase(driver)
    }

    private val catalog = object : CatalogRepository {
        override val catalog = MutableStateFlow(CatalogState(loading = false, products = MockCatalog.products, categories = MockCatalog.categories))

        /** No-op refresh: the catalog is already loaded. */
        override suspend fun refresh() = Unit

        /** Looks up a product in the mock catalog. */
        override fun product(id: String) = MockCatalog.products.firstOrNull { it.id == id }
    }

    /** Bag lines survive a "restart" (a new repository on the same database). */
    @Test
    fun cartLinesRoundTripThroughSqlite() = runTest {
        val database = database()
        val cart = SqlCartRepository(database, catalog)
        val product = MockCatalog.products.first { it.id == "city-tote" }
        val variant = product.variants.first { it.stock > 0 }
        assertIs<CartUpdate.Updated>(cart.add(product.id, variant.id, 1))
        assertIs<CartUpdate.Updated>(cart.setQuantity("${product.id}:${variant.id}", 3))
        val reloaded = SqlCartRepository(database, catalog)
        assertEquals(3, reloaded.lines.value.single().quantity)
        reloaded.clear()
        assertTrue(SqlCartRepository(database, catalog).lines.value.isEmpty())
    }

    /** Save-for-later moves rows between tables atomically and persists. */
    @Test
    fun savedForLaterPersists() = runTest {
        val database = database()
        val cart = SqlCartRepository(database, catalog)
        val product = MockCatalog.products.first { it.id == "overshirt" }
        val variant = product.variants.first { it.stock > 0 }
        cart.add(product.id, variant.id, 2)
        val lineId = cart.lines.value.single().lineId
        cart.saveForLater(lineId)
        val reloaded = SqlCartRepository(database, catalog)
        assertTrue(reloaded.lines.value.isEmpty())
        assertEquals(lineId, reloaded.savedForLater.value.single().lineId)
        assertIs<CartUpdate.Updated>(reloaded.moveToCart(lineId))
        assertTrue(reloaded.savedForLater.value.isEmpty())
        assertEquals(1, reloaded.lines.value.single().quantity)
    }

    /** History keeps the newest products first and trims to the limit. */
    @Test
    fun recentlyViewedIsCappedAndOrdered() = runTest {
        val history = SqlRecentlyViewedRepository(database())
        MockCatalog.products.forEach { history.record(it.id) }
        assertEquals(CommercePolicy.RECENTLY_VIEWED_LIMIT, history.productIds.value.size)
        history.record(MockCatalog.products.first().id)
        assertEquals(MockCatalog.products.first().id, history.productIds.value.first())
        history.clear()
        assertTrue(history.productIds.value.isEmpty())
    }
}
