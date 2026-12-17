package com.dealhub.shopping.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dealhub.shopping.data.local.AppPreferencesStore
import com.dealhub.shopping.data.local.ClikDealzDatabase
import com.dealhub.shopping.data.local.UserAppPreferences
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.FavouriteType
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.NotificationType
import com.dealhub.shopping.data.repositories.AdminRepository
import com.dealhub.shopping.data.repositories.AiRepository
import com.dealhub.shopping.data.repositories.CatalogRepository
import com.dealhub.shopping.data.repositories.UserRepository
import com.dealhub.shopping.ui.components.ClikDealzTopBar
import com.dealhub.shopping.ui.components.ClikDealzWidthClass
import com.dealhub.shopping.ui.components.CountryRegionPickerDialog
import com.dealhub.shopping.ui.components.ProvideAdaptiveLayout
import com.dealhub.shopping.ui.screens.account.AccountScreen
import com.dealhub.shopping.ui.screens.account.NotificationsScreen
import com.dealhub.shopping.ui.screens.account.ShoppingListsScreen
import com.dealhub.shopping.ui.screens.admin.AdminConsoleScreen
import com.dealhub.shopping.ui.screens.auth.AuthScreen
import com.dealhub.shopping.ui.screens.auth.performSignOut
import com.dealhub.shopping.ui.screens.categories.CategoriesScreen
import com.dealhub.shopping.ui.screens.categories.CategoryDetailScreen
import com.dealhub.shopping.ui.screens.coupons.CouponsScreen
import com.dealhub.shopping.ui.screens.flyers.FlyerViewerScreen
import com.dealhub.shopping.ui.screens.flyers.FlyersScreen
import com.dealhub.shopping.ui.screens.home.HomeScreen
import com.dealhub.shopping.ui.screens.offers.OfferDetailScreen
import com.dealhub.shopping.ui.screens.offers.OffersScreen
import com.dealhub.shopping.ui.screens.products.SearchScreen
import com.dealhub.shopping.ui.screens.stores.StoreDetailScreen
import com.dealhub.shopping.ui.screens.stores.StoresDirectoryScreen
import com.dealhub.shopping.ui.theme.ClikDealzTheme
import com.dealhub.shopping.ui.theme.GoldMetallic
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.utils.AppLanguage
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.viewmodels.AdminViewModel
import com.dealhub.shopping.viewmodels.MainViewModel
import com.dealhub.shopping.viewmodels.UiState
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val CATEGORIES = "categories"
    const val OFFERS = "offers"
    const val FLYERS = "flyers"
    const val ACCOUNT = "account"
    const val CATEGORY_DETAIL = "category_detail/{categoryId}"
    const val OFFER_DETAIL = "offer_detail/{offerId}"
    const val FLYER_VIEWER = "flyer_viewer/{flyerId}"
    const val STORES = "stores"
    const val STORE_DETAIL = "store_detail/{storeId}"
    const val COUPONS = "coupons"
    const val SEARCH = "search"
    const val SHOPPING_LISTS = "shopping_lists"
    const val NOTIFICATIONS = "notifications"
    const val ADMIN_CONSOLE = "admin_console"

    fun categoryDetail(id: String) = "category_detail/$id"
    fun offerDetail(id: String) = "offer_detail/$id"
    fun flyerViewer(id: String) = "flyer_viewer/$id"
    fun storeDetail(id: String) = "store_detail/$id"
}

private data class TopTab(
    val route: String,
    val icon: ImageVector,
    val labelProvider: @Composable () -> String
)

@Composable
fun ClikDealzApp(
    pendingNotificationRoute: String? = null,
    onConsumeNotificationRoute: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { AppPreferencesStore(context.applicationContext) }
    val guestPrefs by prefsStore.preferences.collectAsStateWithLifecycle(initialValue = UserAppPreferences())

    val firebaseAuth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(firebaseAuth.currentUser) }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        ClikDealzTheme(darkTheme = guestPrefs.darkMode, language = guestPrefs.language) {
            ProvideAdaptiveLayout {
                AuthScreen(
                    language = guestPrefs.language,
                    onToggleLanguage = {
                        val next = if (guestPrefs.language == AppLanguage.EN) AppLanguage.AR else AppLanguage.EN
                        scope.launch { prefsStore.setLanguage(next) }
                    },
                    onAuthSuccess = {
                        currentUser = firebaseAuth.currentUser
                    }
                )
            }
        }
        return
    }

    val uid = signedInUser.uid
    val firestoreDbId = remember(context) { context.getString(R.string.firestore_database_id) }
    val firestore = remember(firestoreDbId) { FirebaseFirestore.getInstance(firestoreDbId) }
    val cacheDao = remember(context) { ClikDealzDatabase.getInstance(context).cacheDao() }
    val catalogRepo = remember(firestore, cacheDao, firebaseAuth) { CatalogRepository(firestore, cacheDao, firebaseAuth) }
    val userRepo = remember(firestore, firebaseAuth) { UserRepository(firestore, firebaseAuth) }
    val adminRepo = remember(firestore, firebaseAuth) { AdminRepository(firestore, firebaseAuth) }
    val aiRepo = remember { AiRepository() }

    key(uid) {
        val mainViewModel: MainViewModel = viewModel(
            key = "main_$uid",
            factory = viewModelFactory {
                initializer {
                    MainViewModel(
                        currentUserId = uid,
                        catalogRepo = catalogRepo,
                        userRepo = userRepo,
                        adminRepo = adminRepo,
                        aiRepo = aiRepo,
                        prefsStore = prefsStore
                    )
                }
            }
        )

        val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
        val adminRole by mainViewModel.adminRole.collectAsStateWithLifecycle()
        val appSettings by mainViewModel.appSettings.collectAsStateWithLifecycle()

        ClikDealzTheme(darkTheme = prefs.darkMode, language = prefs.language) {
            ProvideAdaptiveLayout {
                if (appSettings?.maintenanceMode == true && adminRole == AdminRole.CUSTOMER) {
                    MaintenanceModeScreen(
                        onSignOut = {
                            performSignOut(
                                credentialManager = CredentialManager.create(context),
                                scope = scope
                            ) {
                                currentUser = null
                            }
                        }
                    )
                } else {
                    AuthenticatedAppContent(
                        uid = uid,
                        mainViewModel = mainViewModel,
                        catalogRepo = catalogRepo,
                        adminRepo = adminRepo,
                        aiRepo = aiRepo,
                        pendingNotificationRoute = pendingNotificationRoute,
                        onConsumeNotificationRoute = onConsumeNotificationRoute,
                        onSignOut = {
                            performSignOut(
                                credentialManager = CredentialManager.create(context),
                                scope = scope
                            ) {
                                currentUser = null
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    uid: String,
    mainViewModel: MainViewModel,
    catalogRepo: CatalogRepository,
    adminRepo: AdminRepository,
    aiRepo: AiRepository,
    pendingNotificationRoute: String?,
    onConsumeNotificationRoute: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val isArabic = prefs.language == AppLanguage.AR

    val countries by mainViewModel.countries.collectAsStateWithLifecycle()
    val regions by mainViewModel.regions.collectAsStateWithLifecycle()
    val categoriesState by mainViewModel.categoriesState.collectAsStateWithLifecycle()
    val storesState by mainViewModel.storesState.collectAsStateWithLifecycle()
    val offersState by mainViewModel.offersState.collectAsStateWithLifecycle()
    val flyersState by mainViewModel.flyersState.collectAsStateWithLifecycle()
    val couponsState by mainViewModel.couponsState.collectAsStateWithLifecycle()
    val banners by mainViewModel.banners.collectAsStateWithLifecycle()
    val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val favourites by mainViewModel.favourites.collectAsStateWithLifecycle()
    val shoppingLists by mainViewModel.shoppingLists.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val adminRole by mainViewModel.adminRole.collectAsStateWithLifecycle()
    val filterState by mainViewModel.filterState.collectAsStateWithLifecycle()
    val aiSearchState by mainViewModel.aiSearchState.collectAsStateWithLifecycle()
    val aiRecommendationsState by mainViewModel.aiRecommendationsState.collectAsStateWithLifecycle()
    val subscribedTopics by mainViewModel.subscribedTopics.collectAsStateWithLifecycle()
    val smartSuggestions by mainViewModel.smartListSuggestions.collectAsStateWithLifecycle()
    val appSettings by mainViewModel.appSettings.collectAsStateWithLifecycle()
    val isSeeding by mainViewModel.isSeeding.collectAsStateWithLifecycle()
    val actionMessage by mainViewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showLocationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            mainViewModel.clearActionMessage()
        }
    }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val stores = (storesState as? UiState.Success)?.data.orEmpty()
    val offers = (offersState as? UiState.Success)?.data.orEmpty()
    val flyers = (flyersState as? UiState.Success)?.data.orEmpty()
    val coupons = (couponsState as? UiState.Success)?.data.orEmpty()

    val favouriteOfferIds = remember(favourites) {
        favourites.filter { it.targetType == FavouriteType.OFFER.name || it.targetType == FavouriteType.PRODUCT.name }
            .map { it.targetId }.toSet()
    }
    val favouriteStoreIds = remember(favourites) {
        favourites.filter { it.targetType == FavouriteType.STORE.name }.map { it.targetId }.toSet()
    }

    val countryLabel = countries.firstOrNull { it.id == prefs.countryId }?.localizedName(isArabic)
        ?: if (isArabic) "قطر" else "Qatar"
    val regionLabel = regions.firstOrNull { it.id == prefs.regionId }?.localizedName(isArabic)
        ?: if (isArabic) "الدوحة" else "Doha"
    val unreadNotifs = notifications.count { !it.read }

    val topTabs = remember {
        listOf(
            TopTab(Routes.HOME, Icons.Default.Home) { LocalAppStrings.current.navHome },
            TopTab(Routes.CATEGORIES, Icons.Default.Category) { LocalAppStrings.current.navCategories },
            TopTab(Routes.OFFERS, Icons.Default.LocalOffer) { LocalAppStrings.current.navOffers },
            TopTab(Routes.FLYERS, Icons.AutoMirrored.Filled.MenuBook) { LocalAppStrings.current.navFlyers },
            TopTab(Routes.ACCOUNT, Icons.Default.Person) { LocalAppStrings.current.navAccount }
        )
    }
    val isTopLevelRoute = currentRoute in topTabs.map { it.route }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToNotificationTarget(rawRoute: String, type: NotificationType = NotificationType.ANNOUNCEMENT) {
        val candidate = rawRoute.trim()
        val resolved = when {
            candidate in setOf(Routes.HOME, Routes.CATEGORIES, Routes.OFFERS, Routes.FLYERS, Routes.ACCOUNT) -> {
                navigateTopTab(candidate)
                return
            }
            candidate in setOf(Routes.STORES, Routes.COUPONS, Routes.SEARCH, Routes.NOTIFICATIONS, Routes.SHOPPING_LISTS) -> candidate
            candidate.startsWith("offer_detail/") ||
                candidate.startsWith("flyer_viewer/") ||
                candidate.startsWith("store_detail/") ||
                candidate.startsWith("category_detail/") -> candidate
            else -> when (type) {
                NotificationType.NEW_OFFER, NotificationType.EXPIRING, NotificationType.PROMOTION -> {
                    navigateTopTab(Routes.OFFERS)
                    return
                }
                NotificationType.NEW_FLYER -> {
                    navigateTopTab(Routes.FLYERS)
                    return
                }
                NotificationType.COUPON -> Routes.COUPONS
                NotificationType.FAV_STORE -> Routes.STORES
                NotificationType.ANNOUNCEMENT -> Routes.NOTIFICATIONS
            }
        }
        if (resolved != currentRoute) {
            navController.navigate(resolved) { launchSingleTop = true }
        }
    }

    LaunchedEffect(pendingNotificationRoute) {
        if (!pendingNotificationRoute.isNullOrBlank()) {
            navigateToNotificationTarget(pendingNotificationRoute)
            onConsumeNotificationRoute()
        }
    }

    ProvideAdaptiveLayout { adaptive ->
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (isTopLevelRoute) {
                    ClikDealzTopBar(
                        countryLabel = countryLabel,
                        regionLabel = regionLabel,
                        unreadNotifications = unreadNotifs,
                        onCountryClick = { showLocationDialog = true },
                        onSearchClick = { navController.navigate(Routes.SEARCH) },
                        onNotificationsClick = { navController.navigate(Routes.NOTIFICATIONS) },
                        onShoppingListClick = { navController.navigate(Routes.SHOPPING_LISTS) }
                    )
                }
            },
            bottomBar = {
                if (isTopLevelRoute && adaptive.widthClass == ClikDealzWidthClass.COMPACT) {
                    NavigationBar(modifier = Modifier.testTag("bottom_nav_bar")) {
                        topTabs.forEach { tab ->
                            val label = tab.labelProvider()
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && adaptive.widthClass == ClikDealzWidthClass.MEDIUM) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.testTag("tablet_nav_rail")
                    ) {
                        Spacer(Modifier.height(8.dp))
                        topTabs.forEach { tab ->
                            val label = tab.labelProvider()
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTopTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = label) },
                                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = false,
                            onClick = { navController.navigate(Routes.STORES) },
                            icon = { Icon(Icons.Default.Storefront, contentDescription = strings.storesTitle) },
                            label = { Text(strings.popularStores.split(" ").lastOrNull() ?: strings.storesTitle, maxLines = 1) }
                        )
                        NavigationRailItem(
                            selected = false,
                            onClick = { navController.navigate(Routes.COUPONS) },
                            icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = strings.couponsTitle) },
                            label = { Text(strings.featuredCoupons.split(" ").lastOrNull() ?: strings.couponsTitle, maxLines = 1) }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                } else if (isTopLevelRoute && adaptive.widthClass == ClikDealzWidthClass.EXPANDED) {
                    DesktopNavigationSidebar(
                        currentRoute = currentRoute,
                        topTabs = topTabs,
                        adminRole = adminRole,
                        onSelectTab = ::navigateTopTab,
                        onOpenStores = { navController.navigate(Routes.STORES) },
                        onOpenCoupons = { navController.navigate(Routes.COUPONS) },
                        onOpenAdmin = {
                            if (adminRole != AdminRole.CUSTOMER) navController.navigate(Routes.ADMIN_CONSOLE)
                        }
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            isArabic = isArabic,
                            selectedRegionId = prefs.regionId,
                            banners = banners,
                            categoriesState = categoriesState,
                            storesState = storesState,
                            offersState = offersState,
                            flyersState = flyersState,
                            couponsState = couponsState,
                            recentlyViewedIds = prefs.recentlyViewedIds,
                            favouriteIds = favouriteOfferIds,
                            appSettings = appSettings,
                            adminRole = adminRole,
                            isSeeding = isSeeding,
                            aiRecommendationsState = aiRecommendationsState,
                            onRunAiRecommendations = mainViewModel::runHomeAiRecommendations,
                            onClearAiRecommendations = mainViewModel::clearHomeAiRecommendations,
                            onSeedCatalog = mainViewModel::seedStarterCatalog,
                            onOfferClick = { navController.navigate(Routes.offerDetail(it.id)) },
                            onToggleFavouriteOffer = { offer ->
                                mainViewModel.toggleFavourite(
                                    offer.id,
                                    FavouriteType.OFFER,
                                    offer.localizedTitle(isArabic),
                                    offer.localizedStoreName(isArabic),
                                    offer.imageUrls.firstOrNull().orEmpty()
                                )
                            },
                            onCategoryClick = { navController.navigate(Routes.categoryDetail(it.id)) },
                            onStoreClick = { navController.navigate(Routes.storeDetail(it.id)) },
                            onFlyerClick = { navController.navigate(Routes.flyerViewer(it.id)) },
                            onCouponClick = { navController.navigate(Routes.COUPONS) },
                            onSeeAllOffers = { navigateTopTab(Routes.OFFERS) },
                            onSeeAllStores = { navController.navigate(Routes.STORES) },
                            onSeeAllFlyers = { navigateTopTab(Routes.FLYERS) }
                        )
                    }

                    composable(Routes.CATEGORIES) {
                        CategoriesScreen(
                            isArabic = isArabic,
                            categoriesState = categoriesState,
                            offers = offers,
                            onCategoryClick = { navController.navigate(Routes.categoryDetail(it.id)) }
                        )
                    }

                    composable(Routes.OFFERS) {
                        OffersScreen(
                            isArabic = isArabic,
                            selectedRegionId = prefs.regionId,
                            offersState = offersState,
                            categories = categories,
                            stores = stores,
                            filterState = filterState,
                            favouriteIds = favouriteOfferIds,
                            onUpdateFilter = mainViewModel::updateFilter,
                            onClearFilters = mainViewModel::clearFilters,
                            onOfferClick = { navController.navigate(Routes.offerDetail(it.id)) },
                            onToggleFavourite = { offer ->
                                mainViewModel.toggleFavourite(
                                    offer.id,
                                    FavouriteType.OFFER,
                                    offer.localizedTitle(isArabic),
                                    offer.localizedStoreName(isArabic),
                                    offer.imageUrls.firstOrNull().orEmpty()
                                )
                            },
                            onOpenStores = { navController.navigate(Routes.STORES) },
                            onOpenCoupons = { navController.navigate(Routes.COUPONS) }
                        )
                    }

                    composable(Routes.FLYERS) {
                        FlyersScreen(
                            isArabic = isArabic,
                            selectedRegionId = prefs.regionId,
                            flyersState = flyersState,
                            stores = stores,
                            onFlyerClick = { navController.navigate(Routes.flyerViewer(it.id)) }
                        )
                    }

                    composable(Routes.ACCOUNT) {
                        AccountScreen(
                            userProfile = userProfile,
                            adminRole = adminRole,
                            language = prefs.language,
                            darkMode = prefs.darkMode,
                            countryLabel = countryLabel,
                            regionLabel = regionLabel,
                            favourites = favourites,
                            unreadNotifications = unreadNotifs,
                            shoppingListCount = shoppingLists.size,
                            appSettings = appSettings,
                            onEditProfile = mainViewModel::updateProfile,
                            onToggleLanguage = mainViewModel::setLanguage,
                            onToggleDarkMode = mainViewModel::setDarkMode,
                            onOpenLocationPicker = { showLocationDialog = true },
                            onOpenShoppingLists = { navController.navigate(Routes.SHOPPING_LISTS) },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                            onOpenAdminConsole = {
                                if (adminRole != AdminRole.CUSTOMER) {
                                    navController.navigate(Routes.ADMIN_CONSOLE)
                                }
                            },
                            onRemoveFavourite = { fav ->
                                mainViewModel.toggleFavourite(
                                    fav.targetId,
                                    FavouriteType.fromRaw(fav.targetType),
                                    fav.title,
                                    fav.subtitle,
                                    fav.imageUrl
                                )
                            },
                            onOpenFavouriteOffer = { navController.navigate(Routes.offerDetail(it)) },
                            onOpenFavouriteStore = { navController.navigate(Routes.storeDetail(it)) },
                            onSubmitBusinessProposal = mainViewModel::submitBusinessProposal,
                            onSignOut = onSignOut
                        )
                    }

                    composable(
                        route = Routes.CATEGORY_DETAIL,
                        arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
                    ) { entry ->
                        val catId = entry.arguments?.getString("categoryId").orEmpty()
                        val category = categories.firstOrNull { it.id == catId }
                        if (category != null) {
                            CategoryDetailScreen(
                                category = category,
                                isArabic = isArabic,
                                offers = offers,
                                favouriteIds = favouriteOfferIds,
                                onBack = { navController.popBackStack() },
                                onOfferClick = { navController.navigate(Routes.offerDetail(it.id)) },
                                onToggleFavourite = { offer ->
                                    mainViewModel.toggleFavourite(
                                        offer.id,
                                        FavouriteType.OFFER,
                                        offer.localizedTitle(isArabic),
                                        offer.localizedStoreName(isArabic),
                                        offer.imageUrls.firstOrNull().orEmpty()
                                    )
                                }
                            )
                        }
                    }

                    composable(
                        route = Routes.OFFER_DETAIL,
                        arguments = listOf(navArgument("offerId") { type = NavType.StringType })
                    ) { entry ->
                        val offerId = entry.arguments?.getString("offerId").orEmpty()
                        val offer = offers.firstOrNull { it.id == offerId }
                        if (offer != null) {
                            OfferDetailScreen(
                                offer = offer,
                                isArabic = isArabic,
                                regions = regions,
                                isFavourite = favouriteOfferIds.contains(offer.id),
                                shoppingLists = shoppingLists,
                                onViewed = { mainViewModel.recordOfferViewed(offer) },
                                onExternalClick = { mainViewModel.recordOfferClick(offer) },
                                onToggleFavourite = {
                                    mainViewModel.toggleFavourite(
                                        offer.id,
                                        FavouriteType.OFFER,
                                        offer.localizedTitle(isArabic),
                                        offer.localizedStoreName(isArabic),
                                        offer.imageUrls.firstOrNull().orEmpty()
                                    )
                                },
                                onOpenStore = { storeId -> navController.navigate(Routes.storeDetail(storeId)) },
                                onAddToShoppingList = { listId, name, storeName ->
                                    mainViewModel.addListItem(listId, name, "1", storeName)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(
                        route = Routes.FLYER_VIEWER,
                        arguments = listOf(navArgument("flyerId") { type = NavType.StringType })
                    ) { entry ->
                        val flyerId = entry.arguments?.getString("flyerId").orEmpty()
                        val flyer = flyers.firstOrNull { it.id == flyerId }
                        if (flyer != null) {
                            FlyerViewerScreen(
                                flyer = flyer,
                                allFlyers = flyers,
                                isArabic = isArabic,
                                onSelectFlyer = { nextFlyer ->
                                    navController.navigate(Routes.flyerViewer(nextFlyer.id)) {
                                        popUpTo(Routes.FLYER_VIEWER) { inclusive = true }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.STORES) {
                        StoresDirectoryScreen(
                            isArabic = isArabic,
                            storesState = storesState,
                            favouriteStoreIds = favouriteStoreIds,
                            onStoreClick = { navController.navigate(Routes.storeDetail(it.id)) },
                            onToggleFavouriteStore = { store ->
                                mainViewModel.toggleFavourite(
                                    store.id,
                                    FavouriteType.STORE,
                                    store.localizedName(isArabic),
                                    store.localizedAddress(isArabic),
                                    store.logoUrl
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.STORE_DETAIL,
                        arguments = listOf(navArgument("storeId") { type = NavType.StringType })
                    ) { entry ->
                        val storeId = entry.arguments?.getString("storeId").orEmpty()
                        val store = stores.firstOrNull { it.id == storeId }
                        if (store != null) {
                            val branches by remember(storeId) {
                                mainViewModel.observeStoreBranches(storeId)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())
                            StoreDetailScreen(
                                store = store,
                                branches = branches,
                                offers = offers,
                                flyers = flyers,
                                coupons = coupons,
                                isArabic = isArabic,
                                isFollowing = favouriteStoreIds.contains(store.id),
                                favouriteOfferIds = favouriteOfferIds,
                                onToggleFollow = {
                                    mainViewModel.toggleFavourite(
                                        store.id,
                                        FavouriteType.STORE,
                                        store.localizedName(isArabic),
                                        store.localizedAddress(isArabic),
                                        store.logoUrl
                                    )
                                },
                                onToggleFavouriteOffer = { offer ->
                                    mainViewModel.toggleFavourite(
                                        offer.id,
                                        FavouriteType.OFFER,
                                        offer.localizedTitle(isArabic),
                                        offer.localizedStoreName(isArabic),
                                        offer.imageUrls.firstOrNull().orEmpty()
                                    )
                                },
                                onOfferClick = { navController.navigate(Routes.offerDetail(it.id)) },
                                onFlyerClick = { navController.navigate(Routes.flyerViewer(it.id)) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(Routes.COUPONS) {
                        CouponsScreen(
                            isArabic = isArabic,
                            couponsState = couponsState,
                            onCouponCopied = { mainViewModel.recordCouponCopy(prefs.countryId) },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SEARCH) {
                        SearchScreen(
                            isArabic = isArabic,
                            offers = offers,
                            categories = categories,
                            stores = stores,
                            filterState = filterState,
                            aiSearchState = aiSearchState,
                            favouriteIds = favouriteOfferIds,
                            onUpdateFilter = mainViewModel::updateFilter,
                            onRunAiSearch = mainViewModel::runAiSearch,
                            onClearFilters = mainViewModel::clearFilters,
                            onOfferClick = { navController.navigate(Routes.offerDetail(it.id)) },
                            onToggleFavourite = { offer ->
                                mainViewModel.toggleFavourite(
                                    offer.id,
                                    FavouriteType.OFFER,
                                    offer.localizedTitle(isArabic),
                                    offer.localizedStoreName(isArabic),
                                    offer.imageUrls.firstOrNull().orEmpty()
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SHOPPING_LISTS) {
                        ShoppingListsScreen(
                            isArabic = isArabic,
                            shoppingLists = shoppingLists,
                            observeItems = mainViewModel::observeListItems,
                            smartSuggestions = smartSuggestions,
                            onCreateList = mainViewModel::createShoppingList,
                            onDeleteList = mainViewModel::deleteShoppingList,
                            onAddItem = mainViewModel::addListItem,
                            onToggleItem = mainViewModel::toggleListItem,
                            onDeleteItem = mainViewModel::deleteListItem,
                            onSuggestSmartItems = mainViewModel::suggestSmartShoppingItems,
                            onClearSuggestions = mainViewModel::clearSmartListSuggestions,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            isArabic = isArabic,
                            userProfile = userProfile,
                            notifications = notifications,
                            subscribedTopics = subscribedTopics,
                            followedStoreCount = favouriteStoreIds.size,
                            onMarkRead = mainViewModel::markNotificationRead,
                            onSavePrefs = mainViewModel::updateNotificationPrefs,
                            onOpenNotification = { item ->
                                navigateToNotificationTarget(
                                    rawRoute = item.targetRoute,
                                    type = NotificationType.fromRaw(item.type)
                                )
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.ADMIN_CONSOLE) {
                        if (adminRole == AdminRole.CUSTOMER) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            val adminViewModel: AdminViewModel = viewModel(
                                key = "admin_$uid",
                                factory = viewModelFactory {
                                    initializer {
                                        AdminViewModel(
                                            adminRepo = adminRepo,
                                            catalogRepo = catalogRepo,
                                            aiRepo = aiRepo
                                        )
                                    }
                                }
                            )
                            AdminConsoleScreen(
                                adminRole = adminRole,
                                isArabic = isArabic,
                                adminViewModel = adminViewModel,
                                isSeeding = isSeeding,
                                onSeedCatalog = mainViewModel::seedStarterCatalog,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLocationDialog) {
        CountryRegionPickerDialog(
            countries = countries,
            regions = regions,
            selectedCountryId = prefs.countryId,
            selectedRegionId = prefs.regionId,
            isArabic = isArabic,
            onSelectCountry = { newCountryId ->
                val defaultReg = when (newCountryId) {
                    "qa" -> "qa_doha"
                    else -> ""
                }
                mainViewModel.setCountryAndRegion(newCountryId, defaultReg)
            },
            onSelectRegion = { newRegionId ->
                mainViewModel.setCountryAndRegion(prefs.countryId, newRegionId)
            },
            onDismiss = { showLocationDialog = false }
        )
    }
}

@Composable
private fun DesktopNavigationSidebar(
    currentRoute: String?,
    topTabs: List<TopTab>,
    adminRole: AdminRole,
    onSelectTab: (String) -> Unit,
    onOpenStores: () -> Unit,
    onOpenCoupons: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(232.dp)
            .fillMaxHeight()
            .testTag("desktop_nav_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            topTabs.forEach { tab ->
                val label = tab.labelProvider()
                val selected = currentRoute == tab.route
                NavigationDrawerItem(
                    selected = selected,
                    onClick = { onSelectTab(tab.route) },
                    icon = { Icon(tab.icon, contentDescription = label) },
                    label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(14.dp),
                    colors = NavigationDrawerItemDefaults.colors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("nav_${tab.route}")
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            NavigationDrawerItem(
                selected = false,
                onClick = onOpenStores,
                icon = { Icon(Icons.Default.Storefront, contentDescription = strings.storesTitle) },
                label = { Text(strings.storesTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(14.dp)
            )
            NavigationDrawerItem(
                selected = false,
                onClick = onOpenCoupons,
                icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = strings.couponsTitle) },
                label = { Text(strings.couponsTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(14.dp)
            )

            if (adminRole != AdminRole.CUSTOMER) {
                Spacer(Modifier.weight(1f))
                Surface(
                    color = NavyPrimary,
                    shape = RoundedCornerShape(16.dp),
                    onClick = onOpenAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("sidebar_admin_console_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = GoldMetallic)
                        Text(
                            text = strings.adminConsole,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceModeScreen(onSignOut: () -> Unit) {
    val strings = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.maintenanceTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(strings.maintenanceBody, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(strings.signOut)
                }
            }
        }
    }
}
