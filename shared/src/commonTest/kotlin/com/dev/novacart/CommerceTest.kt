package com.dev.novacart

import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CartBook
import com.dev.novacart.domain.logic.CartCalculator
import com.dev.novacart.domain.logic.CatalogFilters
import com.dev.novacart.domain.logic.CheckoutValidator
import com.dev.novacart.domain.logic.DeliveryCatalog
import com.dev.novacart.domain.logic.WishlistBook
import com.dev.novacart.domain.logic.resolveLines
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.Order
import com.dev.novacart.domain.model.PaymentRequest
import com.dev.novacart.domain.model.PaymentResult
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.model.PlaceOrderResult
import com.dev.novacart.domain.model.SortOption
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogState
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PaymentGateway
import com.dev.novacart.domain.usecase.PlaceOrder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest

class CommerceTest {
    private val shirt = MockCatalog.products.first { it.id == "overshirt" }
    private val inkMedium = shirt.variants.first { it.color == "Ink" && it.size == "M" }

    @Test
    fun cartQuantityRespectsStockAndRemovesAtZero() {
        var lines = emptyList<PersistedCartLine>()
        val added = CartBook.add(lines, shirt.id, inkMedium.id, 2, inkMedium.stock)
        assertIs<CartUpdate.Updated>(added.second)
        lines = added.first
        assertEquals(2, lines.single().quantity)
        val tooMany = CartBook.add(lines, shirt.id, inkMedium.id, 20, inkMedium.stock)
        assertIs<CartUpdate.InsufficientStock>(tooMany.second)
        assertEquals(lines, tooMany.first)
        val cleared = CartBook.setQuantity(lines, lines.single().lineId, 0, inkMedium.stock)
        assertTrue(cleared.first.isEmpty())
    }

    @Test
    fun wishlistTogglesMembership() {
        val added = WishlistBook.toggle(emptySet(), shirt.id)
        assertEquals(setOf(shirt.id), added)
        assertEquals(emptySet(), WishlistBook.toggle(added, shirt.id))
    }

    @Test
    fun searchFilterAndSortUseTheCatalog() {
        val products = MockCatalog.products
        val categories = MockCatalog.categories
        val linen = CatalogFilters.apply(products, categories, CatalogQuery(text = "linen"))
        assertTrue(linen.any { it.id == "linen-shirt" })
        val shoes = CatalogFilters.apply(
            products,
            categories,
            CatalogQuery(categoryId = "footwear", sort = SortOption.PriceLow, inStockOnly = true),
        )
        assertTrue(shoes.all { it.categoryId == "footwear" })
        assertEquals(shoes, shoes.sortedBy { it.price })
        assertTrue(CatalogFilters.suggestions(products, "watch").any { it.id == "minimal-watch" })
    }

    @Test
    fun quoteAppliesPromoAndFreeDeliveryThreshold() {
        val standard = DeliveryCatalog.byId("standard")
        val small = CartCalculator.quote(200_000, standard, "NOVA10")
        assertEquals(20_000, small.discount)
        assertEquals(14_900, small.delivery)
        assertEquals(194_900, small.total)
        val large = CartCalculator.quote(600_000, standard, "")
        assertTrue(large.freeDelivery)
        assertEquals(0, large.delivery)
        val welcome = CartCalculator.quote(100_000, standard, "WELCOME")
        assertEquals("WELCOME needs a ₹2,000 subtotal.", welcome.promoMessage)
        assertEquals("That code isn’t active.", CartCalculator.quote(300_000, standard, "NOPE").promoMessage)
    }

    @Test
    fun addressValidationExplainsEachField() {
        val errors = CheckoutValidator.validateAddress(
            Address("a", "Home", "A", "123", "Rd", "", "K", "K", "12", true),
        )
        assertTrue(errors.fullName != null)
        assertTrue(errors.phone != null)
        assertTrue(errors.postalCode != null)
        val valid = CheckoutValidator.validateAddress(
            Address("a", "Home", "Avery Lane", "9847012345", "14 Palm Avenue", "", "Kochi", "Kerala", "682001", true),
        )
        assertTrue(valid.valid)
    }

    @Test
    fun shoppingJourneyPlacesASimulatedOrderAndClearsTheBag() = runTest {
        val catalog = FakeCatalog()
        val cart = FakeCart(catalog)
        val addresses = FakeAddresses()
        val orders = FakeOrders()
        val checkout = CheckoutSession()
        val place = PlaceOrder(cart, catalog, addresses, orders, checkout, ImmediatePayment(), clock = { 1_700_000_000_000 })
        val variant = shirt.variants.first { it.stock > 0 }
        assertIs<CartUpdate.Updated>(cart.add(shirt.id, variant.id, 1))
        assertIs<CartUpdate.Updated>(cart.setQuantity(CartBook.lineId(shirt.id, variant.id), 2))
        val address = Address("addr", "Home", "Avery Lane", "9847012345", "14 Palm Avenue", "", "Kochi", "Kerala", "682001", true)
        addresses.save(address)
        checkout.selectAddress(address.id)
        val blocked = place()
        assertIs<PlaceOrderResult.Failure>(blocked)
        checkout.setAcknowledged(true)
        val result = place()
        val success = assertIs<PlaceOrderResult.Success>(result)
        assertEquals(2, success.order.items.single().quantity)
        assertTrue(success.order.simulated)
        assertTrue(success.order.paymentReference.startsWith("SIM-"))
        assertTrue(cart.lines.value.isEmpty())
        assertEquals(success.order.id, orders.find(success.order.id)?.id)
        assertNull(checkout.draft.value.addressId)
    }
}

private class ImmediatePayment : PaymentGateway {
    override suspend fun authorize(request: PaymentRequest) = PaymentResult.SimulatedApproval("SIM-${request.orderId.substringAfter('-')}")
}

private class FakeCatalog : CatalogRepository {
    override val catalog = MutableStateFlow(CatalogState(loading = false, categories = MockCatalog.categories, products = MockCatalog.products))
    override suspend fun refresh() = Unit
    override fun product(id: String) = catalog.value.products.firstOrNull { it.id == id }
}

private class FakeCart(private val catalog: CatalogRepository) : CartRepository {
    private val _lines = MutableStateFlow<List<PersistedCartLine>>(emptyList())
    override val lines: StateFlow<List<PersistedCartLine>> = _lines
    override suspend fun add(productId: String, variantId: String, quantity: Int): CartUpdate {
        val product = catalog.product(productId) ?: return CartUpdate.Unavailable
        val variant = product.variant(variantId) ?: return CartUpdate.Unavailable
        val (next, result) = CartBook.add(_lines.value, productId, variantId, quantity, variant.stock)
        if (result is CartUpdate.Updated) _lines.value = next
        return result
    }
    override suspend fun setQuantity(lineId: String, quantity: Int): CartUpdate {
        val line = _lines.value.firstOrNull { it.lineId == lineId } ?: return CartUpdate.Unavailable
        val product = catalog.product(line.productId) ?: return CartUpdate.Unavailable
        val variant = product.variant(line.variantId) ?: return CartUpdate.Unavailable
        val (next, result) = CartBook.setQuantity(_lines.value, lineId, quantity, variant.stock)
        if (result is CartUpdate.Updated) _lines.value = next
        return result
    }
    override suspend fun clear() { _lines.value = emptyList() }
}

private class FakeAddresses : AddressRepository {
    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    override val addresses = _addresses
    override suspend fun save(address: Address) { _addresses.value = _addresses.value.filterNot { it.id == address.id } + address }
    override suspend fun delete(id: String) { _addresses.value = _addresses.value.filterNot { it.id == id } }
}

private class FakeOrders : OrderRepository {
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    override val orders = _orders
    override suspend fun save(order: Order) { _orders.value = listOf(order) + _orders.value }
    override fun find(id: String) = _orders.value.firstOrNull { it.id == id }
}

@Suppress("unused")
private fun resolved() = resolveLines(emptyList(), MockCatalog.products)
