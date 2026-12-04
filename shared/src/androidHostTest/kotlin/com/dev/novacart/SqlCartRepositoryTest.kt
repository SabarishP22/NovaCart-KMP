package com.dev.novacart

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.data.repository.SqlCartRepository
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class SqlCartRepositoryTest {
    @Test
    fun cartLinesRoundTripThroughSqlite() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        NovaDatabase.Schema.create(driver)
        val database = NovaDatabase(driver)
        val catalog = object : CatalogRepository {
            override val catalog = MutableStateFlow(
                CatalogState(loading = false, products = MockCatalog.products, categories = MockCatalog.categories),
            )
            override suspend fun refresh() = Unit
            override fun product(id: String) = MockCatalog.products.firstOrNull { it.id == id }
        }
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
}
