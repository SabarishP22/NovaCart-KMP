package com.dev.novacart.navigation

import kotlinx.serialization.Serializable

/*
 * Type-safe navigation destinations (Navigation Compose 2.10).
 * Arguments are constructor parameters, so a typo in a route is a compile error.
 */

// Auth flow
@Serializable
data object SignInRoute

@Serializable
data object SignUpRoute

@Serializable
data object ForgotPasswordRoute

// Tabs
@Serializable
data object HomeRoute

@Serializable
data object CategoriesRoute

@Serializable
data object WishlistRoute

@Serializable
data object CartRoute

@Serializable
data object ProfileRoute

// Browse
@Serializable
data class ListingRoute(val categoryId: String = "", val title: String = "The collection", val onSale: Boolean = false)

@Serializable
data object SearchRoute

@Serializable
data class SearchResultsRoute(val query: String)

@Serializable
data class ProductRoute(val productId: String)

@Serializable
data class ImageViewerRoute(val productId: String, val index: Int = 0)

@Serializable
data class ReviewsRoute(val productId: String)

@Serializable
data class WriteReviewRoute(val productId: String)

@Serializable
data object OffersRoute

@Serializable
data object RecentlyViewedRoute

// Checkout
@Serializable
data object AddressSelectionRoute

@Serializable
data class AddressEditorRoute(val addressId: String = "", val selectForCheckout: Boolean = false)

@Serializable
data object DeliveryRoute

@Serializable
data object PaymentRoute

@Serializable
data object ReviewRoute

@Serializable
data class ConfirmationRoute(val orderId: String)

// Orders and account
@Serializable
data object OrdersRoute

@Serializable
data class OrderDetailsRoute(val orderId: String)

@Serializable
data class OrderTrackingRoute(val orderId: String)

@Serializable
data object SavedAddressesRoute

@Serializable
data object SettingsRoute

@Serializable
data object NotificationsRoute

@Serializable
data object HelpRoute
