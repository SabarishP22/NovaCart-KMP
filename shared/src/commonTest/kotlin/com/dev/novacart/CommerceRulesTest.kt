package com.dev.novacart

import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CartBook
import com.dev.novacart.domain.logic.CartCalculator
import com.dev.novacart.domain.logic.CatalogFilters
import com.dev.novacart.domain.logic.CheckoutValidator
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.logic.DeliveryCatalog
import com.dev.novacart.domain.logic.DeliveryEstimator
import com.dev.novacart.domain.logic.RatingMath
import com.dev.novacart.domain.logic.WishlistBook
import com.dev.novacart.domain.model.Address
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.CatalogQuery
import com.dev.novacart.domain.model.DeliveryEstimate
import com.dev.novacart.domain.model.PersistedCartLine
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.SortOption
import com.dev.novacart.navigation.DeepLinkBus
import com.dev.novacart.navigation.ListingRoute
import com.dev.novacart.navigation.OffersRoute
import com.dev.novacart.navigation.ProductRoute
import com.dev.novacart.navigation.SearchResultsRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pure business rules: no coroutines, no fakes. */
class CommerceRulesTest {
    private val shirt = MockCatalog.products.first { it.id == "overshirt" }
    private val inkMedium = shirt.variants.first { it.color == "Ink" && it.size == "M" }

    /** Quantity can't exceed stock or the per-line cap, and zero removes the line. */
    @Test
    fun cartQuantityRespectsStockCapAndRemovesAtZero() {
        var lines = emptyList<PersistedCartLine>()
        val added = CartBook.add(lines, shirt.id, inkMedium.id, 2, inkMedium.stock)
        assertIs<CartUpdate.Updated>(added.second)
        lines = added.first
        assertEquals(2, lines.single().quantity)
        assertIs<CartUpdate.InsufficientStock>(CartBook.add(lines, shirt.id, inkMedium.id, 20, inkMedium.stock).second)
        assertIs<CartUpdate.InsufficientStock>(CartBook.setQuantity(lines, lines.single().lineId, CommercePolicy.MAX_QUANTITY_PER_LINE + 1, 50).second)
        assertTrue(CartBook.setQuantity(lines, lines.single().lineId, 0, inkMedium.stock).first.isEmpty())
    }

    /** Toggling twice returns to the original set. */
    @Test
    fun wishlistTogglesMembership() {
        val added = WishlistBook.toggle(emptySet(), shirt.id)
        assertEquals(setOf(shirt.id), added)
        assertEquals(emptySet(), WishlistBook.toggle(added, shirt.id))
    }

    /** Text, category, stock, sale and rating filters combine; sorts are applied. */
    @Test
    fun searchFilterAndSortUseTheCatalog() {
        val products = MockCatalog.products
        val categories = MockCatalog.categories
        assertTrue(CatalogFilters.apply(products, categories, CatalogQuery(text = "linen")).any { it.id == "linen-shirt" })
        val shoes = CatalogFilters.apply(products, categories, CatalogQuery(categoryId = "footwear", sort = SortOption.PriceLow, inStockOnly = true))
        assertTrue(shoes.all { it.categoryId == "footwear" })
        assertEquals(shoes, shoes.sortedBy { it.price })
        val sale = CatalogFilters.apply(products, categories, CatalogQuery(onSaleOnly = true, sort = SortOption.Discount))
        assertTrue(sale.isNotEmpty() && sale.all { it.discountPercent > 0 })
        assertEquals(sale, sale.sortedByDescending { it.discountPercent })
        assertTrue(CatalogFilters.apply(products, categories, CatalogQuery(minRating = 4.7)).all { it.rating >= 4.7 })
        assertTrue(CatalogFilters.suggestions(products, "watch").any { it.id == "minimal-watch" })
        assertTrue(CatalogFilters.suggestions(products, "w").isEmpty())
        assertEquals(2, CatalogQuery(colors = setOf("Ink"), inStockOnly = true).activeFilterCount)
    }

    /** Coupons: percent, flat with minimum, capped percent, free delivery and unknown codes. */
    @Test
    fun quoteAppliesCouponsAndFreeDeliveryThreshold() {
        val standard = DeliveryCatalog.byId("standard")
        val express = DeliveryCatalog.byId("express")
        val small = CartCalculator.quote(200_000, standard, "NOVA10")
        assertEquals(20_000, small.discount)
        assertEquals(14_900, small.delivery)
        assertEquals(194_900, small.total)
        assertEquals(CommercePolicy.FREE_DELIVERY_THRESHOLD - 180_000, small.amountToFreeDelivery)
        val large = CartCalculator.quote(600_000, standard, "")
        assertTrue(large.freeDelivery)
        assertEquals(0, large.delivery)
        assertEquals("WELCOME needs a ₹2,000 subtotal.", CartCalculator.quote(100_000, standard, "WELCOME").promoMessage)
        assertEquals("That code isn’t active.", CartCalculator.quote(300_000, standard, "NOPE").promoMessage)
        assertEquals(75_000, CartCalculator.quote(800_000, standard, "flat750").discount)
        assertEquals(300_000, CartCalculator.quote(2_000_000, standard, "STYLE20").discount)
        val freeShip = CartCalculator.quote(100_000, express, "FREESHIP")
        assertTrue(freeShip.promoApplied && freeShip.freeDelivery)
        assertEquals(100_000, freeShip.total)
    }

    /** Address validation explains each field. */
    @Test
    fun addressValidationExplainsEachField() {
        val errors = CheckoutValidator.validateAddress(Address("a", "Home", "A", "123", "Rd", "", "K", "K", "12", true))
        assertTrue(errors.fullName != null && errors.phone != null && errors.postalCode != null)
        assertTrue(CheckoutValidator.validateAddress(kochiAddress()).valid)
    }

    /** Password strength and review validation. */
    @Test
    fun formValidators() {
        assertEquals(0, CheckoutValidator.passwordStrength("abc"))
        assertEquals(4, CheckoutValidator.passwordStrength("correct-horse-42"))
        assertEquals("Choose a star rating.", CheckoutValidator.validateReview(0, "Great", "Lovely fabric and fit"))
        assertNull(CheckoutValidator.validateReview(5, "Great", "Lovely fabric and fit"))
    }

    /** Nearer postal zones arrive sooner; malformed PIN codes are rejected. */
    @Test
    fun deliveryEstimateDependsOnZone() {
        val now = 1_700_000_000_000
        val kochi = assertIs<DeliveryEstimate.Available>(DeliveryEstimator.estimate("682001", now))
        val delhi = assertIs<DeliveryEstimate.Available>(DeliveryEstimator.estimate("110001", now))
        assertTrue(kochi.days < delhi.days)
        assertFalse(assertIs<DeliveryEstimate.Available>(DeliveryEstimator.estimate("781001", now)).codAvailable)
        assertIs<DeliveryEstimate.Unavailable>(DeliveryEstimator.estimate("12", now))
    }

    /** The histogram always sums to the review count, including reviews written on device. */
    @Test
    fun ratingSummaryIsConsistent() {
        val mine = List(20) { ProductReview("Me", 1, "Nope", "Did not fit at all.", id = "x$it", productId = shirt.id) }
        val summary = RatingMath.summary(shirt, mine)
        assertEquals(shirt.reviewCount + 20, summary.count)
        assertEquals(summary.count, summary.distribution.values.sum())
        assertTrue(summary.average < shirt.rating)
    }

    /** Deep links map to type-safe routes. */
    @Test
    fun deepLinksParseIntoRoutes() {
        assertEquals(ProductRoute("overshirt"), DeepLinkBus.parse("novacart://product/overshirt"))
        assertEquals("footwear", (DeepLinkBus.parse("novacart://category/footwear") as ListingRoute).categoryId)
        assertEquals(OffersRoute, DeepLinkBus.parse("novacart://offers"))
        assertEquals(SearchResultsRoute("linen shirt"), DeepLinkBus.parse("novacart://search?q=linen+shirt"))
        assertNull(DeepLinkBus.parse("https://example.com"))
    }
}
