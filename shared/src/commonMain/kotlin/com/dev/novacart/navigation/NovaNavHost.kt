package com.dev.novacart.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.dev.novacart.core.designsystem.NovaBottomBar
import com.dev.novacart.core.designsystem.NovaTheme
import com.dev.novacart.core.presentation.LocalSnackbarHost
import com.dev.novacart.di.ShellViewModel
import com.dev.novacart.feature.cart.CartScreen
import com.dev.novacart.feature.cart.WishlistScreen
import com.dev.novacart.feature.catalog.CategoriesScreen
import com.dev.novacart.feature.catalog.ListingScreen
import com.dev.novacart.feature.catalog.ListingViewModel
import com.dev.novacart.feature.catalog.RecentlyViewedScreen
import com.dev.novacart.feature.catalog.SearchResultsViewModel
import com.dev.novacart.feature.catalog.SearchScreen
import com.dev.novacart.feature.checkout.AddressEditorScreen
import com.dev.novacart.feature.checkout.AddressSelectionScreen
import com.dev.novacart.feature.checkout.ConfirmationScreen
import com.dev.novacart.feature.checkout.DeliveryScreen
import com.dev.novacart.feature.checkout.PaymentScreen
import com.dev.novacart.feature.checkout.ReviewScreen
import com.dev.novacart.feature.entry.ForgotPasswordScreen
import com.dev.novacart.feature.entry.HoldSplash
import com.dev.novacart.feature.entry.OnboardingScreen
import com.dev.novacart.feature.entry.SessionViewModel
import com.dev.novacart.feature.entry.SignInScreen
import com.dev.novacart.feature.entry.SignUpScreen
import com.dev.novacart.feature.entry.SplashScreen
import com.dev.novacart.feature.home.HomeActions
import com.dev.novacart.feature.home.HomeScreen
import com.dev.novacart.feature.offers.OffersScreen
import com.dev.novacart.feature.orders.OrderDetailScreen
import com.dev.novacart.feature.orders.OrdersScreen
import com.dev.novacart.feature.orders.TrackingScreen
import com.dev.novacart.feature.product.ImageViewerScreen
import com.dev.novacart.feature.product.ProductActions
import com.dev.novacart.feature.product.ProductScreen
import com.dev.novacart.feature.product.ReviewsScreen
import com.dev.novacart.feature.product.WriteReviewScreen
import com.dev.novacart.feature.profile.HelpScreen
import com.dev.novacart.feature.profile.NotificationsScreen
import com.dev.novacart.feature.profile.ProfileActions
import com.dev.novacart.feature.profile.ProfileScreen
import com.dev.novacart.feature.profile.SavedAddressesScreen
import com.dev.novacart.feature.profile.SettingsScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Root of the UI. Shows the splash, then onboarding, auth or the shop depending
 * on the session, and provides the shared snackbar host to every screen.
 */
@Composable
fun NovaRoot() {
    val session = koinViewModel<SessionViewModel>()
    val state by session.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalSnackbarHost provides snackbar) {
        HoldSplash(NovaTheme.motion.reduced) {
            when {
                !state.ready -> SplashScreen()
                !state.onboardingComplete -> Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    OnboardingScreen(session::completeOnboarding)
                }
                !state.signedIn -> Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    AuthFlow()
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
                }
                else -> MainScaffold(snackbar)
            }
        }
    }
}

/** Sign-in, sign-up and password reset. */
@Composable
fun AuthFlow() {
    val nav = rememberNavController()
    val reduced = NovaTheme.motion.reduced
    NavHost(
        nav,
        startDestination = SignInRoute,
        modifier = Modifier.fillMaxSize(),
        enterTransition = { pushEnter(reduced) },
        exitTransition = { pushExit(reduced) },
        popEnterTransition = { popEnter(reduced) },
        popExitTransition = { popExit(reduced) },
    ) {
        composable<SignInRoute> {
            SignInScreen(onCreate = { nav.navigate(SignUpRoute) }, onForgot = { nav.navigate(ForgotPasswordRoute) }, viewModel = koinViewModel())
        }
        composable<SignUpRoute> { SignUpScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel()) }
        composable<ForgotPasswordRoute> { ForgotPasswordScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel()) }
    }
}

/**
 * Signed-in shell: bottom navigation that slides away on pushed screens,
 * the shared snackbar, and deep-link handling.
 */
@Composable
fun MainScaffold(snackbar: SnackbarHostState) {
    val nav = rememberNavController()
    val shell = koinViewModel<ShellViewModel>()
    val cartCount by shell.cartCount.collectAsState()
    val wishCount by shell.wishlistCount.collectAsState()
    val entry by nav.currentBackStackEntryAsState()
    val tab = entry?.destination.tabLabel()
    val pendingLink by DeepLinkBus.pending.collectAsState()
    LaunchedEffect(pendingLink) {
        val route = pendingLink ?: return@LaunchedEffect
        DeepLinkBus.consume()
        nav.navigate(route)
    }
    Scaffold(
        containerColor = NovaTheme.colors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            AnimatedVisibility(
                visible = tab != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                NovaBottomBar(tab ?: "Home", cartCount, wishCount) { label -> nav.switchTab(label) }
            }
        },
    ) { padding ->
        ShoppingNavHost(nav, Modifier.padding(padding).fillMaxSize(), PaddingValues(bottom = 12.dp))
    }
}

/** Every signed-in destination and how screens connect to each other. */
@Composable
private fun ShoppingNavHost(nav: NavHostController, modifier: Modifier, inset: PaddingValues) {
    val reduced = NovaTheme.motion.reduced
    NavHost(
        navController = nav,
        startDestination = HomeRoute,
        modifier = modifier,
        enterTransition = { if (isTabSwitch()) tabEnter(reduced) else pushEnter(reduced) },
        exitTransition = { if (isTabSwitch()) tabExit(reduced) else pushExit(reduced) },
        popEnterTransition = { if (isTabSwitch()) tabEnter(reduced) else popEnter(reduced) },
        popExitTransition = { if (isTabSwitch()) tabExit(reduced) else popExit(reduced) },
    ) {
        val openProduct: (String) -> Unit = { nav.navigate(ProductRoute(it)) }

        composable<HomeRoute> {
            HomeScreen(
                actions = HomeActions(
                    onProduct = openProduct,
                    onSearch = { nav.navigate(SearchRoute) },
                    onCategory = { id, title -> nav.navigate(ListingRoute(id, title)) },
                    onViewAll = { nav.navigate(ListingRoute(title = "The collection")) },
                    onSale = { nav.navigate(ListingRoute(title = "Flash deals", onSale = true)) },
                    onOffers = { nav.navigate(OffersRoute) },
                    onNotifications = { nav.navigate(NotificationsRoute) },
                    onRecentlyViewed = { nav.navigate(RecentlyViewedRoute) },
                ),
                contentPadding = inset,
                viewModel = koinViewModel(),
            )
        }
        composable<CategoriesRoute> {
            CategoriesScreen(
                onCategory = { id, title -> nav.navigate(ListingRoute(id, title)) },
                onSearch = { nav.navigate(SearchRoute) },
                contentPadding = inset,
                viewModel = koinViewModel(),
            )
        }
        composable<ListingRoute> { backStack ->
            val route = backStack.toRoute<ListingRoute>()
            ListingScreen(
                onBack = { nav.popBackStack() },
                onProduct = openProduct,
                contentPadding = inset,
                viewModel = koinViewModel<ListingViewModel> { parametersOf(route.categoryId, route.title, route.onSale) },
            )
        }
        composable<SearchRoute> {
            SearchScreen(
                onBack = { nav.popBackStack() },
                onResult = { nav.navigate(SearchResultsRoute(it)) },
                onProduct = openProduct,
                viewModel = koinViewModel(),
            )
        }
        composable<SearchResultsRoute> { backStack ->
            val route = backStack.toRoute<SearchResultsRoute>()
            ListingScreen(
                onBack = { nav.popBackStack() },
                onProduct = openProduct,
                contentPadding = inset,
                viewModel = koinViewModel<SearchResultsViewModel> { parametersOf(route.query) },
            )
        }
        composable<RecentlyViewedRoute> {
            RecentlyViewedScreen(onBack = { nav.popBackStack() }, onProduct = openProduct, viewModel = koinViewModel())
        }
        composable<ProductRoute> { backStack ->
            val route = backStack.toRoute<ProductRoute>()
            ProductScreen(
                actions = ProductActions(
                    onBack = { nav.popBackStack() },
                    onImage = { index -> nav.navigate(ImageViewerRoute(route.productId, index)) },
                    onProduct = openProduct,
                    onReviews = { nav.navigate(ReviewsRoute(route.productId)) },
                    onWriteReview = { nav.navigate(WriteReviewRoute(route.productId)) },
                    onOffers = { nav.navigate(OffersRoute) },
                    onCart = { nav.switchTab("Cart") },
                ),
                viewModel = koinViewModel { parametersOf(route.productId) },
            )
        }
        composable<ImageViewerRoute> { backStack ->
            val route = backStack.toRoute<ImageViewerRoute>()
            ImageViewerScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel { parametersOf(route.productId, route.index) })
        }
        composable<ReviewsRoute> { backStack ->
            val route = backStack.toRoute<ReviewsRoute>()
            ReviewsScreen(
                onBack = { nav.popBackStack() },
                onWrite = { nav.navigate(WriteReviewRoute(route.productId)) },
                viewModel = koinViewModel { parametersOf(route.productId) },
            )
        }
        composable<WriteReviewRoute> { backStack ->
            val route = backStack.toRoute<WriteReviewRoute>()
            WriteReviewScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel { parametersOf(route.productId) })
        }
        composable<WishlistRoute> {
            WishlistScreen(onProduct = openProduct, onBrowse = { nav.switchTab("Categories") }, contentPadding = inset, viewModel = koinViewModel())
        }
        composable<CartRoute> {
            CartScreen(
                onProduct = openProduct,
                onCheckout = { nav.navigate(AddressSelectionRoute) },
                onBrowse = { nav.switchTab("Home") },
                onOffers = { nav.navigate(OffersRoute) },
                contentPadding = inset,
                viewModel = koinViewModel(),
            )
        }
        composable<OffersRoute> { OffersScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel()) }
        composable<AddressSelectionRoute> {
            AddressSelectionScreen(
                onBack = { nav.popBackStack() },
                onAdd = { nav.navigate(AddressEditorRoute(selectForCheckout = true)) },
                onEdit = { nav.navigate(AddressEditorRoute(it, selectForCheckout = true)) },
                onNext = { nav.navigate(DeliveryRoute) },
                viewModel = koinViewModel(),
            )
        }
        composable<AddressEditorRoute> { backStack ->
            val route = backStack.toRoute<AddressEditorRoute>()
            AddressEditorScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel { parametersOf(route.addressId, route.selectForCheckout) })
        }
        composable<DeliveryRoute> {
            DeliveryScreen(onBack = { nav.popBackStack() }, onNext = { nav.navigate(PaymentRoute) }, viewModel = koinViewModel())
        }
        composable<PaymentRoute> {
            PaymentScreen(onBack = { nav.popBackStack() }, onNext = { nav.navigate(ReviewRoute) }, viewModel = koinViewModel())
        }
        composable<ReviewRoute> {
            ReviewScreen(
                onBack = { nav.popBackStack() },
                onOffers = { nav.navigate(OffersRoute) },
                onSuccess = { id -> nav.navigate(ConfirmationRoute(id)) { popUpTo(CartRoute) } },
                viewModel = koinViewModel(),
            )
        }
        composable<ConfirmationRoute> { backStack ->
            val route = backStack.toRoute<ConfirmationRoute>()
            ConfirmationScreen(
                onContinue = { nav.switchTab("Home") },
                onViewOrder = { nav.navigate(OrderDetailsRoute(it)) },
                viewModel = koinViewModel { parametersOf(route.orderId) },
            )
        }
        composable<OrdersRoute> {
            OrdersScreen(onBack = { nav.popBackStack() }, onOrder = { nav.navigate(OrderDetailsRoute(it)) }, viewModel = koinViewModel())
        }
        composable<OrderDetailsRoute> { backStack ->
            val route = backStack.toRoute<OrderDetailsRoute>()
            OrderDetailScreen(
                onBack = { nav.popBackStack() },
                onTrack = { nav.navigate(OrderTrackingRoute(it)) },
                onProduct = openProduct,
                onReview = { nav.navigate(WriteReviewRoute(it)) },
                onCart = { nav.switchTab("Cart") },
                onHelp = { nav.navigate(HelpRoute) },
                viewModel = koinViewModel { parametersOf(route.orderId) },
            )
        }
        composable<OrderTrackingRoute> { backStack ->
            val route = backStack.toRoute<OrderTrackingRoute>()
            TrackingScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel { parametersOf(route.orderId) })
        }
        composable<ProfileRoute> {
            ProfileScreen(
                actions = ProfileActions(
                    onOrders = { nav.navigate(OrdersRoute) },
                    onWishlist = { nav.switchTab("Wishlist") },
                    onRecentlyViewed = { nav.navigate(RecentlyViewedRoute) },
                    onOffers = { nav.navigate(OffersRoute) },
                    onAddresses = { nav.navigate(SavedAddressesRoute) },
                    onNotifications = { nav.navigate(NotificationsRoute) },
                    onSettings = { nav.navigate(SettingsRoute) },
                    onHelp = { nav.navigate(HelpRoute) },
                ),
                contentPadding = inset,
                viewModel = koinViewModel(),
            )
        }
        composable<SavedAddressesRoute> {
            SavedAddressesScreen(
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate(AddressEditorRoute(it)) },
                onAdd = { nav.navigate(AddressEditorRoute()) },
                viewModel = koinViewModel(),
            )
        }
        composable<SettingsRoute> { SettingsScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel()) }
        composable<NotificationsRoute> { NotificationsScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel()) }
        composable<HelpRoute> { HelpScreen(onBack = { nav.popBackStack() }, viewModel = koinViewModel()) }
    }
}

/** Switches bottom-navigation tabs, preserving each tab's own back stack. */
private fun NavHostController.switchTab(label: String) {
    navigate(label.tabRoute()) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Maps a tab label to its route object. */
private fun String.tabRoute(): Any = when (this) {
    "Categories" -> CategoriesRoute
    "Wishlist" -> WishlistRoute
    "Cart" -> CartRoute
    "Profile" -> ProfileRoute
    else -> HomeRoute
}

/** Returns the tab that owns this destination, or null for pushed screens (which hide the bar). */
private fun NavDestination?.tabLabel(): String? = when {
    this == null -> null
    hasRoute<HomeRoute>() -> "Home"
    hasRoute<CategoriesRoute>() || hasRoute<ListingRoute>() || hasRoute<SearchResultsRoute>() -> "Categories"
    hasRoute<WishlistRoute>() -> "Wishlist"
    hasRoute<CartRoute>() -> "Cart"
    hasRoute<ProfileRoute>() -> "Profile"
    else -> null
}

/** True when both ends of the transition are top-level tabs. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch(): Boolean =
    initialState.destination.isTopLevel() && targetState.destination.isTopLevel()

/** True for the five tab roots. */
private fun NavDestination.isTopLevel(): Boolean =
    hasRoute<HomeRoute>() || hasRoute<CategoriesRoute>() || hasRoute<WishlistRoute>() || hasRoute<CartRoute>() || hasRoute<ProfileRoute>()

private const val NAV_DURATION = 320

/** Tab switch: quick cross-fade with a hint of scale. */
private fun tabEnter(reduced: Boolean): EnterTransition =
    if (reduced) EnterTransition.None else fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.98f)

/** Tab switch exit. */
private fun tabExit(reduced: Boolean): ExitTransition = if (reduced) ExitTransition.None else fadeOut(tween(160))

/** Pushing a screen: it slides in from the right over a fading parent. */
private fun pushEnter(reduced: Boolean): EnterTransition =
    if (reduced) EnterTransition.None else slideInHorizontally(tween(NAV_DURATION, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(NAV_DURATION))

/** The parent drifts left a little as a screen is pushed over it. */
private fun pushExit(reduced: Boolean): ExitTransition =
    if (reduced) ExitTransition.None else slideOutHorizontally(tween(NAV_DURATION, easing = FastOutSlowInEasing)) { -it / 8 } + fadeOut(tween(NAV_DURATION))

/** Going back: the parent slides back into place. */
private fun popEnter(reduced: Boolean): EnterTransition =
    if (reduced) EnterTransition.None else slideInHorizontally(tween(NAV_DURATION, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(tween(NAV_DURATION))

/** Going back: the closing screen shrinks slightly and fades. */
private fun popExit(reduced: Boolean): ExitTransition =
    if (reduced) ExitTransition.None else scaleOut(tween(NAV_DURATION), targetScale = 0.94f) + fadeOut(tween(NAV_DURATION))
