package com.dev.novacart.data.repository

import com.dev.novacart.data.mock.MockCatalog
import com.dev.novacart.domain.logic.CouponBook
import com.dev.novacart.domain.model.AppNotification
import com.dev.novacart.domain.model.Banner
import com.dev.novacart.domain.model.Coupon
import com.dev.novacart.domain.model.FlashSale
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.repository.CatalogRemoteDataSource
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CatalogSnapshot
import com.dev.novacart.domain.repository.CatalogState
import com.dev.novacart.domain.repository.PromotionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Serves [MockCatalog] with a short artificial latency so loading states are visible. */
class MockCatalogRemoteDataSource : CatalogRemoteDataSource {
    /** Returns the demo catalog after a brief delay. */
    override suspend fun fetchCatalog(): CatalogSnapshot {
        delay(350)
        return CatalogSnapshot(MockCatalog.categories, MockCatalog.products)
    }
}

/**
 * Caches the catalog in memory. Stale data stays on screen during a refresh,
 * and a failed refresh keeps the last good snapshot while reporting the error.
 */
class CatalogRepositoryImpl(
    private val remote: CatalogRemoteDataSource,
) : CatalogRepository {
    private val _catalog = MutableStateFlow(CatalogState())
    override val catalog: StateFlow<CatalogState> = _catalog.asStateFlow()

    /** Fetches a fresh snapshot, rethrowing cancellation so callers can stop cleanly. */
    override suspend fun refresh() {
        _catalog.update { it.copy(loading = true, error = null) }
        try {
            val snapshot = remote.fetchCatalog()
            _catalog.value = CatalogState(
                loading = false,
                categories = snapshot.categories,
                products = snapshot.products,
            )
        } catch (cancel: CancellationException) {
            _catalog.update { it.copy(loading = false) }
            throw cancel
        } catch (_: Throwable) {
            _catalog.update { it.copy(loading = false, error = "We couldn’t load the collection. Check your connection and try again.") }
        }
    }

    /** Looks up a product in the current snapshot. */
    override fun product(id: String): Product? = _catalog.value.products.firstOrNull { it.id == id }
}

/** Merchandising content from the demo catalog. Flash sales roll over every six hours. */
class MockPromotionRepository : PromotionRepository {
    /** Hero banners. */
    override fun banners(): List<Banner> = MockCatalog.banners

    /** The flash-sale window that contains [now]; it always ends on the next six-hour boundary. */
    override fun flashSale(now: Long): FlashSale {
        val window = SALE_WINDOW_MILLIS
        return FlashSale(
            title = "Flash deals",
            endsAt = (now / window + 1) * window,
            productIds = MockCatalog.flashSaleIds,
        )
    }

    /** Coupon book shared with the cart calculator. */
    override fun coupons(): List<Coupon> = CouponBook.all

    /** Inbox messages. */
    override fun notifications(): List<AppNotification> = MockCatalog.notifications

    private companion object {
        const val SALE_WINDOW_MILLIS = 6 * 60 * 60 * 1000L
    }
}
