package com.dev.novacart

import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CartBook
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.PaymentRequest
import com.dev.novacart.domain.model.PaymentResult
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogState
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PaymentGateway
import com.dev.novacart.domain.repository.TimeSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** In-memory fakes shared by the domain tests. They reuse the real pure rules (CartBook). */

/** Approves every payment immediately. */
class ImmediatePayment : PaymentGateway {
    /** Returns a SIM- reference derived from the order id. */
    override suspend fun authorize(request: PaymentRequest): PaymentResult =
        PaymentResult.SimulatedApproval("SIM-${request.orderId.substringAfter('-')}")
}

/** A clock the test can move. */
class FakeClock(var now: Long = 1_700_000_000_000) : TimeSource {
    /** Returns the current fake time. */
    override fun now(): Long = now
}

/** Catalog backed by [MockCatalog], already loaded. */
class FakeCatalog : CatalogRepository {
    override val catalog = MutableStateFlow(CatalogState(loading = false, categories = MockCatalog.categories, products = MockCatalog.products))

    /** No-op refresh. */
    override suspend fun refresh() = Unit

    /** Looks up a product. */
    override fun product(id: String) = catalog.value.products.firstOrNull { it.id == id }
}

/** Bag and saved shelf in memory. */
class FakeCart(private val catalog: CatalogRepository) : CartRepository {
    private val _lines = MutableStateFlow<List<PersistedCartLine>>(emptyList())
    private val _saved = MutableStateFlow<List<PersistedCartLine>>(emptyList())
    override val lines: StateFlow<List<PersistedCartLine>> = _lines
    override val savedForLater: StateFlow<List<PersistedCartLine>> = _saved

    /** Adds units using the real CartBook rules. */
    override suspend fun add(productId: String, variantId: String, quantity: Int): CartUpdate {
        val variant = catalog.product(productId)?.variant(variantId) ?: return CartUpdate.Unavailable
        val (next, result) = CartBook.add(_lines.value, productId, variantId, quantity, variant.stock)
        if (result is CartUpdate.Updated) _lines.value = next
        return result
    }

    /** Sets quantity using the real CartBook rules. */
    override suspend fun setQuantity(lineId: String, quantity: Int): CartUpdate {
        val line = _lines.value.firstOrNull { it.lineId == lineId } ?: return CartUpdate.Unavailable
        val variant = catalog.product(line.productId)?.variant(line.variantId) ?: return CartUpdate.Unavailable
        val (next, result) = CartBook.setQuantity(_lines.value, lineId, quantity, variant.stock)
        if (result is CartUpdate.Updated) _lines.value = next
        return result
    }

    /** Removes a line. */
    override suspend fun remove(lineId: String) {
        _lines.value = _lines.value.filterNot { it.lineId == lineId }
    }

    /** Moves a line to the saved shelf. */
    override suspend fun saveForLater(lineId: String) {
        val line = _lines.value.firstOrNull { it.lineId == lineId } ?: return
        _lines.value = _lines.value - line
        _saved.value = _saved.value + line.copy(quantity = 1)
    }

    /** Moves a saved line back to the bag. */
    override suspend fun moveToCart(lineId: String): CartUpdate {
        val saved = _saved.value.firstOrNull { it.lineId == lineId } ?: return CartUpdate.Unavailable
        val result = add(saved.productId, saved.variantId, 1)
        if (result is CartUpdate.Updated) _saved.value = _saved.value - saved
        return result
    }

    /** Deletes a saved line. */
    override suspend fun removeSaved(lineId: String) {
        _saved.value = _saved.value.filterNot { it.lineId == lineId }
    }

    /** Empties the bag. */
    override suspend fun clear() {
        _lines.value = emptyList()
    }
}

/** Addresses in memory. */
class FakeAddresses : AddressRepository {
    override val addresses = MutableStateFlow<List<Address>>(emptyList())

    /** Upserts an address. */
    override suspend fun save(address: Address) {
        addresses.value = addresses.value.filterNot { it.id == address.id } + address
    }

    /** Deletes an address. */
    override suspend fun delete(id: String) {
        addresses.value = addresses.value.filterNot { it.id == id }
    }
}

/** Orders in memory. */
class FakeOrders : OrderRepository {
    override val orders = MutableStateFlow<List<Order>>(emptyList())

    /** Inserts an order. */
    override suspend fun save(order: Order) {
        orders.value = listOf(order) + orders.value
    }

    /** Replaces an order. */
    override suspend fun update(order: Order) {
        orders.value = orders.value.map { if (it.id == order.id) order else it }
    }

    /** Finds an order. */
    override fun find(id: String) = orders.value.firstOrNull { it.id == id }
}

/** A valid Kochi address for checkout tests. */
fun kochiAddress(id: String = "addr") =
    Address(id, "Home", "Avery Lane", "9847012345", "14 Palm Avenue", "", "Kochi", "Kerala", "682001", true)
