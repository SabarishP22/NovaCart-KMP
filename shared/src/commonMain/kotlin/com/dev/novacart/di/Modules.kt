package com.dev.novacart.di

import com.dev.novacart.core.presentation.NovaViewModel
import com.dev.novacart.core.util.nowMillis
import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.data.network.createHttpClient
import com.dev.novacart.data.payment.SimulatedPaymentGateway
import com.dev.novacart.data.repository.CatalogRepositoryImpl
import com.dev.novacart.data.repository.DemoSeeder
import com.dev.novacart.data.repository.MockCatalogRemoteDataSource
import com.dev.novacart.data.repository.MockPromotionRepository
import com.dev.novacart.data.repository.SqlAccountRepository
import com.dev.novacart.data.repository.SqlAddressRepository
import com.dev.novacart.data.repository.SqlCartRepository
import com.dev.novacart.data.repository.SqlOrderRepository
import com.dev.novacart.data.repository.SqlPreferencesRepository
import com.dev.novacart.data.repository.SqlRecentlyViewedRepository
import com.dev.novacart.data.repository.SqlReviewRepository
import com.dev.novacart.data.repository.SqlWishlistRepository
import com.dev.novacart.domain.repository.AccountRepository
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRemoteDataSource
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.repository.DemoContentSeeder
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PaymentGateway
import com.dev.novacart.domain.repository.PreferencesRepository
import com.dev.novacart.domain.repository.PromotionRepository
import com.dev.novacart.domain.repository.RecentlyViewedRepository
import com.dev.novacart.domain.repository.ReviewRepository
import com.dev.novacart.domain.repository.TimeSource
import com.dev.novacart.domain.repository.WishlistRepository
import com.dev.novacart.domain.usecase.AddToCartUseCase
import com.dev.novacart.domain.usecase.ApplyCouponUseCase
import com.dev.novacart.domain.usecase.CancelOrderUseCase
import com.dev.novacart.domain.usecase.CheckDeliveryUseCase
import com.dev.novacart.domain.usecase.CheckoutDraftUseCase
import com.dev.novacart.domain.usecase.GetProductUseCase
import com.dev.novacart.domain.usecase.GetSearchSuggestionsUseCase
import com.dev.novacart.domain.usecase.ManageAddressesUseCase
import com.dev.novacart.domain.usecase.ManageProfileUseCase
import com.dev.novacart.domain.usecase.NotificationsUseCase
import com.dev.novacart.domain.usecase.ObserveCartCountUseCase
import com.dev.novacart.domain.usecase.ObserveCartUseCase
import com.dev.novacart.domain.usecase.ObserveCatalogUseCase
import com.dev.novacart.domain.usecase.ObserveCheckoutSummaryUseCase
import com.dev.novacart.domain.usecase.ObserveCouponsUseCase
import com.dev.novacart.domain.usecase.ObserveHomeFeedUseCase
import com.dev.novacart.domain.usecase.ObserveOrdersUseCase
import com.dev.novacart.domain.usecase.ObserveProductDetailUseCase
import com.dev.novacart.domain.usecase.ObserveProductListUseCase
import com.dev.novacart.domain.usecase.ObserveProfileUseCase
import com.dev.novacart.domain.usecase.ObserveRecentlyViewedUseCase
import com.dev.novacart.domain.usecase.ObserveSessionUseCase
import com.dev.novacart.domain.usecase.ObserveWishlistProductsUseCase
import com.dev.novacart.domain.usecase.ObserveWishlistUseCase
import com.dev.novacart.domain.usecase.PlaceOrderUseCase
import com.dev.novacart.domain.usecase.PreferencesUseCase
import com.dev.novacart.domain.usecase.RefreshCatalogUseCase
import com.dev.novacart.domain.usecase.RemoveFromCartUseCase
import com.dev.novacart.domain.usecase.ReorderUseCase
import com.dev.novacart.domain.usecase.ResetPasswordUseCase
import com.dev.novacart.domain.usecase.SaveForLaterUseCase
import com.dev.novacart.domain.usecase.SignInUseCase
import com.dev.novacart.domain.usecase.SignUpUseCase
import com.dev.novacart.domain.usecase.SubmitReviewUseCase
import com.dev.novacart.domain.usecase.SubmitSupportTicketUseCase
import com.dev.novacart.domain.usecase.ToggleWishlistUseCase
import com.dev.novacart.domain.usecase.TrackProductViewUseCase
import com.dev.novacart.domain.usecase.UpdateCartQuantityUseCase
import com.dev.novacart.feature.cart.CartViewModel
import com.dev.novacart.feature.cart.WishlistViewModel
import com.dev.novacart.feature.catalog.CategoriesViewModel
import com.dev.novacart.feature.catalog.ListingViewModel
import com.dev.novacart.feature.catalog.RecentlyViewedViewModel
import com.dev.novacart.feature.catalog.SearchResultsViewModel
import com.dev.novacart.feature.catalog.SearchViewModel
import com.dev.novacart.feature.checkout.AddressEditorViewModel
import com.dev.novacart.feature.checkout.AddressSelectionViewModel
import com.dev.novacart.feature.checkout.ConfirmationViewModel
import com.dev.novacart.feature.checkout.DeliveryViewModel
import com.dev.novacart.feature.checkout.PaymentViewModel
import com.dev.novacart.feature.checkout.ReviewViewModel
import com.dev.novacart.feature.entry.ForgotPasswordViewModel
import com.dev.novacart.feature.entry.SessionViewModel
import com.dev.novacart.feature.entry.SignInViewModel
import com.dev.novacart.feature.entry.SignUpViewModel
import com.dev.novacart.feature.home.HomeViewModel
import com.dev.novacart.feature.offers.OffersViewModel
import com.dev.novacart.feature.orders.OrderDetailViewModel
import com.dev.novacart.feature.orders.OrdersViewModel
import com.dev.novacart.feature.product.ImageViewerViewModel
import com.dev.novacart.feature.product.ProductViewModel
import com.dev.novacart.feature.product.ReviewsViewModel
import com.dev.novacart.feature.product.WriteReviewViewModel
import com.dev.novacart.feature.profile.HelpViewModel
import com.dev.novacart.feature.profile.NotificationsViewModel
import com.dev.novacart.feature.profile.ProfileViewModel
import com.dev.novacart.feature.profile.SavedAddressesViewModel
import com.dev.novacart.feature.profile.SettingsViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * Starts Koin once per process. Each platform passes its own module with the
 * SQLite driver (Android context or iOS native driver).
 */
fun initNovaCart(platformModule: Module) {
    if (GlobalContext.getOrNull() == null) {
        startKoin { modules(platformModule, dataModule, domainModule, presentationModule) }
    }
}

/** Data layer: database, network, repositories and gateways. All singletons. */
val dataModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
    single { NovaDatabase(get()) }
    single { createHttpClient(get()) }
    single<TimeSource> { TimeSource { nowMillis() } }
    single<CatalogRemoteDataSource> { MockCatalogRemoteDataSource() }
    single<CatalogRepository> { CatalogRepositoryImpl(get()) }
    single<PromotionRepository> { MockPromotionRepository() }
    single<WishlistRepository> { SqlWishlistRepository(get()) }
    single<CartRepository> { SqlCartRepository(get(), get()) }
    single<AddressRepository> { SqlAddressRepository(get(), get()) }
    single<OrderRepository> { SqlOrderRepository(get(), get()) }
    single<AccountRepository> { SqlAccountRepository(get(), get()) }
    single<PreferencesRepository> { SqlPreferencesRepository(get(), get()) }
    single<ReviewRepository> { SqlReviewRepository(get(), get()) }
    single<RecentlyViewedRepository> { SqlRecentlyViewedRepository(get()) }
    single<PaymentGateway> { SimulatedPaymentGateway() }
    single<DemoContentSeeder> { DemoSeeder(get(), get(), get(), get()) }
    single { CheckoutSession() }
}

/** Domain layer: stateless use cases, created fresh for each consumer. */
val domainModule = module {
    factoryOf(::ObserveCatalogUseCase)
    factoryOf(::RefreshCatalogUseCase)
    factoryOf(::ObserveHomeFeedUseCase)
    factoryOf(::ObserveProductListUseCase)
    factoryOf(::GetSearchSuggestionsUseCase)
    factoryOf(::ObserveProductDetailUseCase)
    factoryOf(::TrackProductViewUseCase)
    factoryOf(::ObserveRecentlyViewedUseCase)
    factoryOf(::CheckDeliveryUseCase)
    factoryOf(::GetProductUseCase)
    factoryOf(::ObserveCartUseCase)
    factoryOf(::ObserveCartCountUseCase)
    factoryOf(::AddToCartUseCase)
    factoryOf(::UpdateCartQuantityUseCase)
    factoryOf(::RemoveFromCartUseCase)
    factoryOf(::SaveForLaterUseCase)
    factoryOf(::ObserveWishlistUseCase)
    factoryOf(::ObserveWishlistProductsUseCase)
    factoryOf(::ToggleWishlistUseCase)
    factoryOf(::CheckoutDraftUseCase)
    factoryOf(::ApplyCouponUseCase)
    factoryOf(::ObserveCouponsUseCase)
    factoryOf(::ObserveCheckoutSummaryUseCase)
    factoryOf(::PlaceOrderUseCase)
    factoryOf(::ObserveOrdersUseCase)
    factoryOf(::CancelOrderUseCase)
    factoryOf(::ReorderUseCase)
    factoryOf(::ObserveSessionUseCase)
    factoryOf(::ObserveProfileUseCase)
    factoryOf(::SignInUseCase)
    factoryOf(::SignUpUseCase)
    factoryOf(::ResetPasswordUseCase)
    factoryOf(::ManageProfileUseCase)
    factoryOf(::ManageAddressesUseCase)
    factoryOf(::PreferencesUseCase)
    factoryOf(::NotificationsUseCase)
    factoryOf(::SubmitSupportTicketUseCase)
    factoryOf(::SubmitReviewUseCase)
}

/** Presentation layer: one ViewModel per screen. Route arguments arrive as Koin parameters. */
val presentationModule = module {
    viewModelOf(::ShellViewModel)
    viewModelOf(::SessionViewModel)
    viewModelOf(::SignInViewModel)
    viewModelOf(::SignUpViewModel)
    viewModelOf(::ForgotPasswordViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::CategoriesViewModel)
    viewModel { (categoryId: String, title: String, onSale: Boolean) ->
        ListingViewModel(categoryId, title, onSale, "", get(), get(), get(), get())
    }
    viewModelOf(::SearchViewModel)
    viewModel { (query: String) -> SearchResultsViewModel(query, get(), get(), get(), get(), get()) }
    viewModelOf(::RecentlyViewedViewModel)
    viewModel { (productId: String) -> ProductViewModel(productId, get(), get(), get(), get(), get(), get(), get()) }
    viewModel { (productId: String, index: Int) -> ImageViewerViewModel(productId, index, get()) }
    viewModel { (productId: String) -> ReviewsViewModel(productId, get()) }
    viewModel { (productId: String) -> WriteReviewViewModel(productId, get()) }
    viewModelOf(::WishlistViewModel)
    viewModelOf(::CartViewModel)
    viewModelOf(::OffersViewModel)
    viewModelOf(::AddressSelectionViewModel)
    viewModel { (addressId: String, selectForCheckout: Boolean) ->
        AddressEditorViewModel(addressId, selectForCheckout, get(), get())
    }
    viewModelOf(::DeliveryViewModel)
    viewModelOf(::PaymentViewModel)
    viewModelOf(::ReviewViewModel)
    viewModel { (orderId: String) -> ConfirmationViewModel(orderId, get()) }
    viewModelOf(::OrdersViewModel)
    viewModel { (orderId: String) -> OrderDetailViewModel(orderId, get(), get(), get(), get()) }
    viewModelOf(::ProfileViewModel)
    viewModelOf(::SavedAddressesViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::NotificationsViewModel)
    viewModelOf(::HelpViewModel)
}

/** App-shell state: badge counts for the bottom bar. */
class ShellViewModel(
    observeCartCount: ObserveCartCountUseCase,
    observeWishlist: ObserveWishlistUseCase,
) : NovaViewModel() {
    val cartCount: StateFlow<Int> = observeCartCount().stateInVm(observeCartCount.current())
    val wishlistCount: StateFlow<Int> = observeWishlist().map { it.size }.stateInVm(observeWishlist().value.size)
}
