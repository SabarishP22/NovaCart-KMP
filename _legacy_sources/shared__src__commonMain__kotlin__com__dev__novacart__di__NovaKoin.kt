package com.dev.novacart.di

import com.dev.novacart.data.local.NovaDatabase
import com.dev.novacart.data.network.createHttpClient
import com.dev.novacart.data.payment.SimulatedPaymentGateway
import com.dev.novacart.data.repository.CatalogRepositoryImpl
import com.dev.novacart.data.repository.DemoSeeder
import com.dev.novacart.data.repository.MockCatalogRemoteDataSource
import com.dev.novacart.data.repository.SqlAccountRepository
import com.dev.novacart.data.repository.SqlAddressRepository
import com.dev.novacart.data.repository.SqlCartRepository
import com.dev.novacart.data.repository.SqlOrderRepository
import com.dev.novacart.data.repository.SqlPreferencesRepository
import com.dev.novacart.data.repository.SqlWishlistRepository
import com.dev.novacart.domain.repository.AccountRepository
import com.dev.novacart.domain.repository.AddressRepository
import com.dev.novacart.domain.repository.CartRepository
import com.dev.novacart.domain.repository.CatalogRemoteDataSource
import com.dev.novacart.domain.repository.CatalogRepository
import com.dev.novacart.domain.repository.CheckoutSession
import com.dev.novacart.domain.repository.OrderRepository
import com.dev.novacart.domain.repository.PaymentGateway
import com.dev.novacart.domain.repository.PreferencesRepository
import com.dev.novacart.domain.repository.WishlistRepository
import com.dev.novacart.domain.usecase.PlaceOrder
import com.dev.novacart.feature.cart.CartViewModel
import com.dev.novacart.feature.catalog.CategoriesViewModel
import com.dev.novacart.feature.catalog.ListingViewModel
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
import com.dev.novacart.feature.orders.OrderDetailViewModel
import com.dev.novacart.feature.orders.OrdersViewModel
import com.dev.novacart.feature.orders.TrackingViewModel
import com.dev.novacart.feature.product.ImageViewerViewModel
import com.dev.novacart.feature.product.ProductViewModel
import com.dev.novacart.feature.profile.HelpViewModel
import com.dev.novacart.feature.profile.NotificationsViewModel
import com.dev.novacart.feature.profile.ProfileViewModel
import com.dev.novacart.feature.profile.SavedAddressesViewModel
import com.dev.novacart.feature.profile.SettingsViewModel
import com.dev.novacart.feature.search.SearchResultsViewModel
import com.dev.novacart.feature.search.SearchViewModel
import com.dev.novacart.feature.wishlist.WishlistViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun initNovaCart(platformModule: Module) {
    if (GlobalContext.getOrNull() == null) {
        startKoin { modules(platformModule, novaModule) }
    }
}

val novaModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
    single { NovaDatabase(get()) }
    single { createHttpClient(get()) }
    single<CatalogRemoteDataSource> { MockCatalogRemoteDataSource() }
    single<CatalogRepository> { CatalogRepositoryImpl(get()) }
    single<WishlistRepository> { SqlWishlistRepository(get()) }
    single<CartRepository> { SqlCartRepository(get(), get()) }
    single<AddressRepository> { SqlAddressRepository(get(), get()) }
    single<OrderRepository> { SqlOrderRepository(get(), get()) }
    single<AccountRepository> { SqlAccountRepository(get(), get()) }
    single<PreferencesRepository> { SqlPreferencesRepository(get(), get()) }
    single<PaymentGateway> { SimulatedPaymentGateway() }
    single { CheckoutSession() }
    single { PlaceOrder(get(), get(), get(), get(), get(), get()) }
    single { DemoSeeder(get(), get(), get(), get()) }

    viewModel { SessionViewModel(get()) }
    viewModel { SignInViewModel(get(), get()) }
    viewModel { SignUpViewModel(get()) }
    viewModel { ForgotPasswordViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get()) }
    viewModel { CategoriesViewModel(get()) }
    viewModel { (categoryId: String, title: String) -> ListingViewModel(categoryId, title, get(), get()) }
    viewModel { SearchViewModel(get(), get()) }
    viewModel { (query: String) -> SearchResultsViewModel(query, get(), get(), get()) }
    viewModel { (productId: String) -> ProductViewModel(productId, get(), get(), get()) }
    viewModel { (productId: String, index: Int) -> ImageViewerViewModel(productId, index, get()) }
    viewModel { WishlistViewModel(get(), get(), get()) }
    viewModel { CartViewModel(get(), get(), get()) }
    viewModel { ShellViewModel(get(), get(), get()) }
    viewModel { AddressSelectionViewModel(get(), get()) }
    viewModel { (addressId: String, selectForCheckout: Boolean) ->
        AddressEditorViewModel(addressId, selectForCheckout, get(), get(), get())
    }
    viewModel { DeliveryViewModel(get()) }
    viewModel { PaymentViewModel(get()) }
    viewModel { ReviewViewModel(get(), get(), get(), get(), get()) }
    viewModel { (orderId: String) -> ConfirmationViewModel(orderId, get()) }
    viewModel { OrdersViewModel(get()) }
    viewModel { (orderId: String) -> OrderDetailViewModel(orderId, get()) }
    viewModel { (orderId: String) -> TrackingViewModel(orderId, get()) }
    viewModel { ProfileViewModel(get()) }
    viewModel { SavedAddressesViewModel(get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { NotificationsViewModel(get()) }
    viewModel { HelpViewModel(get(), get()) }
}

class ShellViewModel(
    cart: CartRepository,
    wishlist: WishlistRepository,
    private val catalog: CatalogRepository,
) : ViewModel() {
    val cartCount = cart.lines
        .map { lines -> lines.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), cart.lines.value.sumOf { it.quantity })
    val wishlistCount = wishlist.productIds
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), wishlist.productIds.value.size)

    init {
        viewModelScope.launch { catalog.refresh() }
    }
}
