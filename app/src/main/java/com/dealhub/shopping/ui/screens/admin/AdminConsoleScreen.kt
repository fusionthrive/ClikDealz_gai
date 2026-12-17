package com.dealhub.shopping.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhub.shopping.data.models.AdminModuleType
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.ui.components.ClikDealzWidthClass
import com.dealhub.shopping.ui.components.ProvideAdaptiveLayout
import com.dealhub.shopping.ui.theme.GoldMetallic
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.viewmodels.AdminViewModel

private fun AdminModuleType.icon(): ImageVector = when (this) {
    AdminModuleType.DASHBOARD -> Icons.Default.Dashboard
    AdminModuleType.USERS -> Icons.Default.People
    AdminModuleType.STORES -> Icons.Default.Storefront
    AdminModuleType.PRODUCTS -> Icons.Default.Inventory2
    AdminModuleType.OFFERS -> Icons.Default.LocalOffer
    AdminModuleType.FLYERS -> Icons.AutoMirrored.Filled.MenuBook
    AdminModuleType.CATEGORIES -> Icons.Default.Category
    AdminModuleType.COUNTRIES -> Icons.Default.Public
    AdminModuleType.COUPONS -> Icons.Default.ConfirmationNumber
    AdminModuleType.CONTENT -> Icons.Default.Campaign
    AdminModuleType.REPORTS -> Icons.Default.BarChart
    AdminModuleType.SETTINGS -> Icons.Default.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminConsoleScreen(
    adminRole: AdminRole,
    isArabic: Boolean,
    adminViewModel: AdminViewModel,
    isSeeding: Boolean,
    onSeedCatalog: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    val statusMsg by adminViewModel.statusMessage.collectAsStateWithLifecycle()

    val users by adminViewModel.users.collectAsStateWithLifecycle()
    val adminUsers by adminViewModel.adminUsers.collectAsStateWithLifecycle()
    val roles by adminViewModel.roles.collectAsStateWithLifecycle()
    val offers by adminViewModel.offers.collectAsStateWithLifecycle()
    val flyers by adminViewModel.flyers.collectAsStateWithLifecycle()
    val coupons by adminViewModel.coupons.collectAsStateWithLifecycle()
    val submissions by adminViewModel.submissions.collectAsStateWithLifecycle()
    val auditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val analytics by adminViewModel.analytics.collectAsStateWithLifecycle()
    val broadcasts by adminViewModel.broadcasts.collectAsStateWithLifecycle()
    val countries by adminViewModel.countries.collectAsStateWithLifecycle()
    val regions by adminViewModel.regions.collectAsStateWithLifecycle()
    val categories by adminViewModel.categories.collectAsStateWithLifecycle()
    val stores by adminViewModel.stores.collectAsStateWithLifecycle()
    val storeBranches by adminViewModel.storeBranches.collectAsStateWithLifecycle()
    val products by adminViewModel.products.collectAsStateWithLifecycle()
    val banners by adminViewModel.banners.collectAsStateWithLifecycle()
    val appSettings by adminViewModel.appSettings.collectAsStateWithLifecycle()
    val selectedCountryFilter by adminViewModel.selectedCountryFilter.collectAsStateWithLifecycle()
    val isUploadingMedia by adminViewModel.isUploadingMedia.collectAsStateWithLifecycle()
    val aiOfferDraft by adminViewModel.aiOfferDraft.collectAsStateWithLifecycle()
    val aiCategorySuggestion by adminViewModel.aiCategorySuggestion.collectAsStateWithLifecycle()

    LaunchedEffect(statusMsg) {
        if (!statusMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusMsg!!)
            adminViewModel.clearStatusMessage()
        }
    }

    if (adminRole == AdminRole.CUSTOMER) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val modules = remember(adminRole) {
        AdminModuleType.entries.filter { it in adminRole.allowedModules() }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(modules) {
        if (selectedTab >= modules.size) selectedTab = 0
    }

    val myAdminRecord = remember(adminUsers, adminViewModel.currentAdminUid) {
        adminUsers.firstOrNull { it.uid == adminViewModel.currentAdminUid }
    }
    val safeTabIndex = selectedTab.coerceIn(0, (modules.size - 1).coerceAtLeast(0))
    val activeModule = modules.getOrNull(safeTabIndex) ?: AdminModuleType.DASHBOARD

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                ),
                title = {
                    Column {
                        Text(
                            text = strings.adminConsole,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${if (isArabic) adminRole.titleAr else adminRole.titleEn} • ${if (isArabic) activeModule.labelAr else activeModule.labelEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldMetallic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isArabic) "رجوع" else "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        ProvideAdaptiveLayout(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("admin_console_screen")
        ) { layout ->
            val moduleContent: @Composable () -> Unit = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 1360.dp)
                    ) {
                        when (activeModule) {
                            AdminModuleType.DASHBOARD -> AdminDashboardTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                adminEmail = adminViewModel.currentAdminEmail,
                                adminUid = adminViewModel.currentAdminUid,
                                isBootstrapAdmin = adminViewModel.isBootstrapAdmin,
                                assignedCountries = myAdminRecord?.assignedCountries.orEmpty(),
                                countries = countries,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                users = users,
                                stores = stores,
                                products = products,
                                offers = offers,
                                flyers = flyers,
                                coupons = coupons,
                                submissions = submissions,
                                auditLogs = auditLogs,
                                isSeeding = isSeeding,
                                onSeedCatalog = onSeedCatalog
                            )

                            AdminModuleType.USERS -> AdminUsersTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                users = users,
                                adminUsers = adminUsers,
                                roles = roles,
                                countries = countries,
                                onUpdateUserStatus = adminViewModel::updateUserStatus,
                                onAssignAdminRole = adminViewModel::assignAdminRole
                            )

                            AdminModuleType.STORES -> AdminStoresTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                stores = stores,
                                branches = storeBranches,
                                countries = countries,
                                regions = regions,
                                submissions = submissions,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                isUploadingMedia = isUploadingMedia,
                                onUploadMedia = adminViewModel::uploadMedia,
                                onSaveStore = adminViewModel::saveStore,
                                onSaveBranch = adminViewModel::saveStoreBranch,
                                onDeleteStore = { adminViewModel.deleteItem("stores", it) },
                                onDeleteBranch = { adminViewModel.deleteItem("storeBranches", it) },
                                onReviewSubmission = adminViewModel::reviewSubmission
                            )

                            AdminModuleType.PRODUCTS -> AdminProductsTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                products = products,
                                categories = categories,
                                stores = stores,
                                countries = countries,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                isUploadingMedia = isUploadingMedia,
                                onUploadMedia = adminViewModel::uploadMedia,
                                aiCategorySuggestion = aiCategorySuggestion,
                                onSuggestCategory = adminViewModel::suggestCategoryForProduct,
                                onClearAiCategory = adminViewModel::clearAiCategorySuggestion,
                                onSaveProduct = adminViewModel::saveProduct,
                                onImportCsv = adminViewModel::importProductsCsv,
                                onDeleteProduct = { adminViewModel.deleteItem("products", it) }
                            )

                            AdminModuleType.OFFERS -> AdminOffersTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                offers = offers,
                                stores = stores,
                                categories = categories,
                                countries = countries,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                isUploadingMedia = isUploadingMedia,
                                onUploadMedia = adminViewModel::uploadMedia,
                                aiOfferDraft = aiOfferDraft,
                                onGenerateAiDraft = adminViewModel::generateAiOfferDraft,
                                onClearAiDraft = adminViewModel::clearAiDraft,
                                onSaveOffer = adminViewModel::saveOffer,
                                onDuplicateOffer = adminViewModel::duplicateOffer,
                                onSetOfferStatus = adminViewModel::setOfferStatus,
                                onDeleteOffer = { adminViewModel.deleteItem("offers", it) }
                            )

                            AdminModuleType.FLYERS -> AdminFlyersTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                flyers = flyers,
                                stores = stores,
                                countries = countries,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                isUploadingMedia = isUploadingMedia,
                                onUploadMedia = adminViewModel::uploadMedia,
                                onSaveFlyer = adminViewModel::saveFlyer,
                                onSetFlyerStatus = adminViewModel::setFlyerStatus,
                                onDeleteFlyer = { adminViewModel.deleteItem("flyers", it) }
                            )

                            AdminModuleType.CATEGORIES -> AdminCategoriesTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                categories = categories,
                                onSaveCategory = adminViewModel::saveCategory,
                                onDeleteCategory = { adminViewModel.deleteItem("categories", it) }
                            )

                            AdminModuleType.COUNTRIES -> AdminCountriesTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                countries = countries,
                                regions = regions,
                                onSaveCountry = adminViewModel::saveCountry,
                                onDeleteCountry = { adminViewModel.deleteItem("countries", it) },
                                onSaveRegion = adminViewModel::saveRegion,
                                onDeleteRegion = { adminViewModel.deleteItem("regions", it) }
                            )

                            AdminModuleType.COUPONS -> AdminCouponsTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                coupons = coupons,
                                stores = stores,
                                countries = countries,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                onSaveCoupon = adminViewModel::saveCoupon,
                                onSetCouponStatus = adminViewModel::setCouponStatus,
                                onDeleteCoupon = { adminViewModel.deleteItem("coupons", it) }
                            )

                            AdminModuleType.CONTENT -> AdminContentTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                banners = banners,
                                broadcasts = broadcasts,
                                countries = countries,
                                selectedCountryFilter = selectedCountryFilter,
                                onSelectCountryFilter = adminViewModel::setCountryFilter,
                                isUploadingMedia = isUploadingMedia,
                                onUploadMedia = adminViewModel::uploadMedia,
                                onSaveBanner = adminViewModel::saveBanner,
                                onDeleteBanner = { adminViewModel.deleteItem("homepageBanners", it) },
                                onSendBroadcast = adminViewModel::sendBroadcast
                            )

                            AdminModuleType.REPORTS -> AdminReportsTab(
                                isArabic = isArabic,
                                countries = countries,
                                users = users,
                                stores = stores,
                                offers = offers,
                                flyers = flyers,
                                coupons = coupons,
                                analytics = analytics,
                                auditLogs = auditLogs
                            )

                            AdminModuleType.SETTINGS -> AdminSettingsTab(
                                isArabic = isArabic,
                                adminRole = adminRole,
                                countries = countries,
                                currentSettings = appSettings ?: AppSettings(),
                                onSaveSettings = adminViewModel::saveAppSettings
                            )
                        }
                    }
                }
            }

            when (layout.widthClass) {
                ClikDealzWidthClass.COMPACT -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        ScrollableTabRow(
                            selectedTabIndex = safeTabIndex,
                            edgePadding = 12.dp,
                            modifier = Modifier.testTag("admin_module_tabs")
                        ) {
                            modules.forEachIndexed { idx, mod ->
                                Tab(
                                    selected = safeTabIndex == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(mod.icon(), contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    text = { Text("${mod.code}. ${if (isArabic) mod.labelAr else mod.labelEn}") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_tab_${mod.code.lowercase()}")
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            moduleContent()
                        }
                    }
                }

                ClikDealzWidthClass.MEDIUM -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .testTag("admin_module_rail")
                        ) {
                            Spacer(Modifier.height(8.dp))
                            modules.forEachIndexed { idx, mod ->
                                NavigationRailItem(
                                    selected = safeTabIndex == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(mod.icon(), contentDescription = null) },
                                    label = {
                                        Text(
                                            text = if (isArabic) mod.labelAr else mod.labelEn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("admin_tab_${mod.code.lowercase()}")
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            moduleContent()
                        }
                    }
                }

                ClikDealzWidthClass.EXPANDED -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .width(236.dp)
                                .fillMaxHeight()
                                .testTag("admin_module_rail")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (isArabic) "وحدات الإدارة" else "ADMIN MODULES",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )

                                modules.forEachIndexed { idx, mod ->
                                    val selected = safeTabIndex == idx
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (selected) {
                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                                        } else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedTab = idx }
                                            .testTag("admin_tab_${mod.code.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = mod.icon(),
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "${mod.code}. ${if (isArabic) mod.labelAr else mod.labelEn}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            moduleContent()
                        }
                    }
                }
            }
        }
    }
}
