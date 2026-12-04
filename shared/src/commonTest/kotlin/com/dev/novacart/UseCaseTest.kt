package com.dev.novacart

import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CartBook
import com.dev.novacart.domain.logic.OrderTracking
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.OrderStatus
import com.dev.novacart.domain.model.PlaceOrderResult
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.usecase.AddToCartUseCase
import com.dev.novacart.domain.usecase.CancelOrderUseCase
import com.dev.novacart.domain.usecase.ObserveCartUseCase
import com.dev.novacart.domain.usecase.PlaceOrderUseCase
import com.dev.novacart.domain.usecase.ReorderUseCase
import com.dev.novacart.domain.usecase.SaveForLaterUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

/** Use cases exercised end to end against in-memory fakes. */
class UseCaseTest {
    private val shirt = MockCatalog.products.first { it.id == "overshirt" }
    private val variant = shirt.variants.first { it.stock > 0 }

    /** Full journey: add, adjust, checkout blocked until acknowledged, then order placed and bag emptied. */
    @Test
    fun shoppingJourneyPlacesAnOrderWithACoupon() = runTest {
        val catalog = FakeCatalog()
        val cart = FakeCart(catalog)
        val addresses = FakeAddresses()
        val orders = FakeOrders()
        val session = CheckoutSession()
        val place = PlaceOrderUseCase(cart, catalog, addresses, orders, session, ImmediatePayment(), FakeClock())
        assertIs<CartUpdate.Updated>(AddToCartUseCase(cart)(shirt.id, variant.id))
        assertIs<CartUpdate.Updated>(cart.setQuantity(CartBook.lineId(shirt.id, variant.id), 2))
        addresses.save(kochiAddress())
        session.selectAddress("addr")
        session.applyCode("nova10")
        assertIs<PlaceOrderResult.Failure>(place())
        session.setAcknowledged(true)
        val order = assertIs<PlaceOrderResult.Success>(place()).order
        assertEquals(2, order.items.single().quantity)
        assertEquals(shirt.price * 2 / 10, order.discount)
        assertTrue(order.paymentReference.startsWith("SIM-"))
        assertTrue(cart.lines.value.isEmpty())
        assertNull(session.draft.value.addressId)
    }

    /** Saved-for-later moves out of the bag total and back again. */
    @Test
    fun saveForLaterRoundTrip() = runTest {
        val catalog = FakeCatalog()
        val cart = FakeCart(catalog)
        cart.add(shirt.id, variant.id, 1)
        val lineId = cart.lines.value.single().lineId
        val saveForLater = SaveForLaterUseCase(cart)
        saveForLater(lineId)
        val summary = ObserveCartUseCase(cart, catalog)().first()
        assertTrue(summary.lines.isEmpty())
        assertEquals(1, summary.savedForLater.size)
        assertEquals(0, summary.quote.total)
        assertIs<CartUpdate.Updated>(saveForLater.moveToBag(lineId))
        assertEquals(1, cart.lines.value.size)
    }

    /** Orders can be cancelled until they ship; afterwards the use case refuses. */
    @Test
    fun cancelOnlyBeforeShipping() = runTest {
        val clock = FakeClock()
        val catalog = FakeCatalog()
        val cart = FakeCart(catalog)
        val addresses = FakeAddresses()
        val orders = FakeOrders()
        val session = CheckoutSession()
        cart.add(shirt.id, variant.id, 1)
        addresses.save(kochiAddress())
        session.selectAddress("addr")
        session.setAcknowledged(true)
        val placed = assertIs<PlaceOrderResult.Success>(PlaceOrderUseCase(cart, catalog, addresses, orders, session, ImmediatePayment(), clock)()).order
        clock.now += OrderTracking.STAGE_MILLIS * 3
        assertEquals(OrderStatus.OutForDelivery, OrderTracking.effectiveStatus(placed, clock.now))
        assertNotNull(CancelOrderUseCase(orders, clock)(placed.id))
        clock.now = placed.placedAt
        assertNull(CancelOrderUseCase(orders, clock)(placed.id))
        assertEquals(OrderStatus.Cancelled, orders.find(placed.id)?.status)
        assertEquals(OrderStatus.Cancelled, OrderTracking.timeline(orders.find(placed.id)!!, clock.now).last().status)
    }

    /** Buy again puts every in-stock item back in the bag. */
    @Test
    fun reorderRefillsTheBag() = runTest {
        val catalog = FakeCatalog()
        val cart = FakeCart(catalog)
        val addresses = FakeAddresses()
        val orders = FakeOrders()
        val session = CheckoutSession()
        cart.add(shirt.id, variant.id, 2)
        addresses.save(kochiAddress())
        session.selectAddress("addr")
        session.setAcknowledged(true)
        val placed = assertIs<PlaceOrderResult.Success>(PlaceOrderUseCase(cart, catalog, addresses, orders, session, ImmediatePayment(), FakeClock())()).order
        assertTrue(cart.lines.value.isEmpty())
        assertEquals(1, ReorderUseCase(orders, cart)(placed.id))
        assertEquals(2, cart.lines.value.single().quantity)
    }
}
