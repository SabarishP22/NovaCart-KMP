package com.dev.novacart.feature.product

import androidx.lifecycle.viewModelScope
import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.domain.logic.CommercePolicy
import com.dev.novacart.domain.model.CartUpdate
import com.dev.novacart.domain.model.Coupon
import com.dev.novacart.domain.model.DeliveryEstimate
import com.dev.novacart.domain.model.Product
import com.dev.novacart.domain.model.ProductDetail
import com.dev.novacart.domain.model.ProductVariant
import com.dev.novacart.domain.model.ProductReview
import com.dev.novacart.domain.model.RatingSummary
import com.dev.novacart.domain.usecase.AddToCartUseCase
import com.dev.novacart.domain.usecase.CheckDeliveryUseCase
import com.dev.novacart.domain.usecase.GetProductUseCase
import com.dev.novacart.domain.usecase.ObserveCatalogUseCase
import com.dev.novacart.domain.usecase.ObserveCouponsUseCase
import com.dev.novacart.domain.usecase.ObserveProductDetailUseCase
import com.dev.novacart.domain.usecase.SubmitReviewUseCase
import com.dev.novacart.domain.usecase.ToggleWishlistUseCase
import com.dev.novacart.domain.usecase.TrackProductViewUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the product page renders. */
data class ProductUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val detail: ProductDetail? = null,
    val color: String? = null,
    val size: String? = null,
    val quantity: Int = 1,
    val added: Boolean = false,
    val celebrate: Int = 0,
    val pin: String = "",
    val estimate: DeliveryEstimate? = null,
    val bestCoupon: Coupon? = null,
) {
    /** The variant matching the selected colour and size. */
    val variant: ProductVariant?
        get() = detail?.product?.variants?.firstOrNull { it.color == color && it.size == size }

    /** Units available for the selected variant. */
    val stock: Int get() = variant?.stock ?: 0

    /** Price including any variant surcharge. */
    val unitPrice: Long get() = variant?.let { detail?.product?.priceFor(it) } ?: detail?.product?.price ?: 0L
}

/** Local selections that are not part of the catalog. */
private data class Selection(
    val color: String? = null,
    val size: String? = null,
    val quantity: Int = 1,
    val added: Boolean = false,
    val celebrate: Int = 0,
    val pin: String = "",
    val estimate: DeliveryEstimate? = null,
)

/**
 * Product page logic: variant selection with stock-aware defaults, add-to-bag
 * with a celebratory state, PIN-code delivery check and history tracking.
 */
class ProductViewModel(
    private val productId: String,
    observeDetail: ObserveProductDetailUseCase,
    observeCoupons: ObserveCouponsUseCase,
    observeCatalog: ObserveCatalogUseCase,
    private val trackView: TrackProductViewUseCase,
    private val toggleWishlist: ToggleWishlistUseCase,
    private val addToCart: AddToCartUseCase,
    private val checkDelivery: CheckDeliveryUseCase,
) : NovaViewModel() {
    private val selection = MutableStateFlow(Selection())
    private var resetJob: Job? = null

    val state: StateFlow<ProductUiState> = combine(observeDetail(productId), selection, observeCoupons(), observeCatalog()) { detail, current, coupons, catalog ->
        val settled = !catalog.loading || catalog.products.isNotEmpty()
        val product = detail?.product
        val color = current.color ?: product?.variants?.firstOrNull { it.stock > 0 }?.color ?: product?.variants?.firstOrNull()?.color
        val sizes = product?.variants?.filter { it.color == color }.orEmpty()
        val size = current.size?.takeIf { s -> sizes.any { it.size == s } } ?: sizes.firstOrNull { it.stock > 0 }?.size ?: sizes.firstOrNull()?.size
        ProductUiState(
            loading = detail == null && !settled,
            missing = detail == null && settled,
            detail = detail,
            color = color,
            size = size,
            quantity = current.quantity,
            added = current.added,
            celebrate = current.celebrate,
            pin = current.pin,
            estimate = current.estimate,
            bestCoupon = (coupons.firstOrNull { it.eligible } ?: coupons.firstOrNull())?.coupon,
        )
    }.stateInVm(ProductUiState())

    init {
        viewModelScope.launch { trackView(productId) }
    }

    /** Selects a colour and resets size and quantity. */
    fun selectColor(value: String) = selection.update { it.copy(color = value, size = null, quantity = 1) }

    /** Selects a size and resets quantity. */
    fun selectSize(value: String) = selection.update { it.copy(size = value, quantity = 1) }

    /** Sets quantity within 1..min(stock, per-line cap). */
    fun setQuantity(value: Int) {
        val ceiling = minOf(state.value.stock, CommercePolicy.MAX_QUANTITY_PER_LINE).coerceAtLeast(1)
        selection.update { it.copy(quantity = value.coerceIn(1, ceiling)) }
    }

    /** Hearts or un-hearts this product (or a related one when [id] is given). */
    fun toggleWish(id: String = productId) {
        viewModelScope.launch { toggleWishlist(id) }
    }

    /** Updates the PIN code field, checking automatically once six digits are entered. */
    fun onPin(value: String) {
        val digits = value.filter { it.isDigit() }.take(6)
        selection.update { it.copy(pin = digits, estimate = if (digits.length == 6) checkDelivery(digits) else null) }
    }

    /** Adds the selected variant to the bag and plays the success animation. */
    fun addToBag() {
        val current = state.value
        val variant = current.variant
        if (variant == null || variant.stock <= 0) {
            showMessage("Choose an available size.")
            return
        }
        viewModelScope.launch {
            when (val result = addToCart(productId, variant.id, current.quantity)) {
                CartUpdate.Updated -> {
                    selection.update { it.copy(added = true, celebrate = it.celebrate + 1) }
                    showMessage("Added to your bag.")
                    resetJob?.cancel()
                    resetJob = viewModelScope.launch {
                        delay(1400)
                        selection.update { it.copy(added = false) }
                    }
                }
                is CartUpdate.InsufficientStock -> showMessage("You can have up to ${result.available} of this size.")
                CartUpdate.Unavailable -> showMessage("This piece is sold out.")
            }
        }
    }

    /** Quick-adds a "bought together" product. */
    fun quickAdd(product: Product) {
        viewModelScope.launch {
            when (addToCart.quickAdd(product)) {
                CartUpdate.Updated -> showMessage("${product.name} added to your bag.")
                else -> showMessage("${product.name} is unavailable.")
            }
        }
    }
}

/** Full-screen gallery state. */
data class ImageViewerUiState(val name: String = "", val images: List<String> = emptyList())

/** Supplies images for the zoomable gallery. */
class ImageViewerViewModel(productId: String, val startIndex: Int, getProduct: GetProductUseCase) : NovaViewModel() {
    val state: StateFlow<ImageViewerUiState> = getProduct.observe(productId).map { product ->
        ImageViewerUiState(product?.name.orEmpty(), product?.images.orEmpty())
    }.stateInVm(ImageViewerUiState(getProduct(productId)?.name.orEmpty(), getProduct(productId)?.images.orEmpty()))
}

/** Reviews list state with an optional star filter. */
data class ReviewsUiState(
    val productName: String = "",
    val summary: RatingSummary? = null,
    val reviews: List<ProductReview> = emptyList(),
    val filter: Int? = null,
)

/** All reviews for a product. */
class ReviewsViewModel(productId: String, observeDetail: ObserveProductDetailUseCase) : NovaViewModel() {
    private val filter = MutableStateFlow<Int?>(null)

    val state: StateFlow<ReviewsUiState> = combine(observeDetail(productId), filter) { detail, stars ->
        ReviewsUiState(
            productName = detail?.product?.name.orEmpty(),
            summary = detail?.ratingSummary,
            reviews = detail?.reviews.orEmpty().filter { stars == null || it.rating == stars },
            filter = stars,
        )
    }.stateInVm(ReviewsUiState())

    /** Shows only [stars]-star reviews, or all when the same filter is tapped again. */
    fun setFilter(stars: Int?) = filter.update { if (it == stars) null else stars }
}

/** Write-a-review form state. */
data class WriteReviewUiState(
    val rating: Int = 0,
    val title: String = "",
    val body: String = "",
    val error: String? = null,
    val saving: Boolean = false,
    val done: Boolean = false,
)

/** Validates and saves a review. */
class WriteReviewViewModel(private val productId: String, private val submitReview: SubmitReviewUseCase) : NovaViewModel() {
    private val _state = MutableStateFlow(WriteReviewUiState())
    val state: StateFlow<WriteReviewUiState> = _state.asStateFlow()

    /** Sets the star rating. */
    fun onRating(value: Int) = _state.update { it.copy(rating = value, error = null) }

    /** Updates the headline. */
    fun onTitle(value: String) = _state.update { it.copy(title = value.take(80), error = null) }

    /** Updates the body. */
    fun onBody(value: String) = _state.update { it.copy(body = value.take(600), error = null) }

    /** Saves the review or shows the first validation error. */
    fun submit() {
        val current = _state.value
        if (current.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val error = submitReview(productId, current.rating, current.title, current.body)
            _state.update { it.copy(saving = false, error = error, done = error == null) }
        }
    }
}
