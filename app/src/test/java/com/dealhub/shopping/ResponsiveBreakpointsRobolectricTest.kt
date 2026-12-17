package com.dealhub.shopping

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AnalyticsMetric
import com.dealhub.shopping.data.models.AuditLog
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.HomepageBanner
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Product
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.ui.components.ClikDealzWidthClass
import com.dealhub.shopping.ui.components.ProvideAdaptiveLayout
import com.dealhub.shopping.ui.components.computeAdaptiveLayout
import com.dealhub.shopping.ui.screens.admin.AdminDashboardTab
import com.dealhub.shopping.ui.screens.admin.AdminOffersTab
import com.dealhub.shopping.ui.screens.admin.AdminReportsTab
import com.dealhub.shopping.ui.screens.flyers.FlyerViewerScreen
import com.dealhub.shopping.ui.screens.home.HomeScreen
import com.dealhub.shopping.ui.screens.offers.OffersScreen
import com.dealhub.shopping.ui.theme.ClikDealzTheme
import com.dealhub.shopping.utils.AppLanguage
import com.dealhub.shopping.viewmodels.OfferFilterState
import com.dealhub.shopping.viewmodels.UiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResponsiveBreakpointsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleCountries = listOf(
        Country(id = "qa", code = "QA", nameEn = "Qatar", nameAr = "قطر", currencyCode = "QAR", flagEmoji = "🇶🇦")
    )
    private val sampleCategories = listOf(
        Category(id = "electronics", nameEn = "Electronics", nameAr = "الإلكترونيات"),
        Category(id = "grocery", nameEn = "Grocery", nameAr = "البقالة")
    )
    private val sampleStores = listOf(
        Store(id = "store_lulu", nameEn = "LuLu Hypermarket", nameAr = "لولو هايبرماركت", countryId = "qa", popular = true)
    )
    private val sampleOffers = listOf(
        Offer(
            id = "o1",
            titleEn = "Samsung 55-inch 4K QLED TV",
            titleAr = "تلفزيون سامسونج 55 بوصة 4K",
            storeId = "store_lulu",
            storeNameEn = "LuLu Hypermarket",
            storeNameAr = "لولو هايبرماركت",
            categoryId = "electronics",
            countryId = "qa",
            originalPrice = 2999.0,
            discountedPrice = 1899.0,
            discountPercent = 37L,
            currency = "QAR",
            featured = true,
            trending = true,
            published = true,
            status = "PUBLISHED"
        ),
        Offer(
            id = "o2",
            titleEn = "Fresh Basmati Rice 5kg",
            titleAr = "أرز بسمتي 5 كغ",
            storeId = "store_lulu",
            storeNameEn = "LuLu Hypermarket",
            storeNameAr = "لولو هايبرماركت",
            categoryId = "grocery",
            countryId = "qa",
            originalPrice = 50.0,
            discountedPrice = 35.0,
            discountPercent = 30L,
            currency = "QAR",
            published = false,
            status = "PENDING"
        )
    )

    @Test
    fun `adaptive layout computes expected breakpoints`() {
        val compact = computeAdaptiveLayout(390.dp)
        assertEquals(ClikDealzWidthClass.COMPACT, compact.widthClass)
        assertEquals(2, compact.dealColumns)

        val medium = computeAdaptiveLayout(700.dp)
        assertEquals(ClikDealzWidthClass.MEDIUM, medium.widthClass)
        assertEquals(3, medium.dealColumns)

        val expanded = computeAdaptiveLayout(1280.dp)
        assertEquals(ClikDealzWidthClass.EXPANDED, expanded.widthClass)
        assertEquals(4, expanded.dealColumns)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun `offers screen uses filter drawer button on compact mobile`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    OffersScreen(
                        isArabic = false,
                        selectedRegionId = "qa_doha",
                        offersState = UiState.Success(sampleOffers),
                        categories = sampleCategories,
                        stores = sampleStores,
                        filterState = OfferFilterState(),
                        favouriteIds = emptySet(),
                        onUpdateFilter = {},
                        onClearFilters = {},
                        onOfferClick = {},
                        onToggleFavourite = {},
                        onOpenStores = {},
                        onOpenCoupons = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offers_filter_button").assertIsDisplayed()
        composeRule.onNodeWithTag("offers_filter_sidebar").assertDoesNotExist()
        composeRule.onNodeWithTag("offers_results_count").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1280dp-h900dp")
    fun `offers screen uses persistent filter sidebar on desktop expanded`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    OffersScreen(
                        isArabic = false,
                        selectedRegionId = "qa_doha",
                        offersState = UiState.Success(sampleOffers),
                        categories = sampleCategories,
                        stores = sampleStores,
                        filterState = OfferFilterState(),
                        favouriteIds = emptySet(),
                        onUpdateFilter = {},
                        onClearFilters = {},
                        onOfferClick = {},
                        onToggleFavourite = {},
                        onOpenStores = {},
                        onOpenCoupons = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offers_filter_sidebar").assertIsDisplayed()
        composeRule.onNodeWithTag("offers_filter_button").assertDoesNotExist()
        composeRule.onNodeWithTag("offers_results_count").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w700dp-h900dp")
    fun `flyer viewer zoom controls and page thumbnail strip work cleanly on tablet`() {
        val flyer = Flyer(
            id = "f1",
            titleEn = "Weekend Tech Flyer",
            storeNameEn = "LuLu Hypermarket",
            pageCount = 3L,
            pageImageUrls = listOf("https://example.com/1.jpg", "https://example.com/2.jpg", "https://example.com/3.jpg")
        )
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    FlyerViewerScreen(
                        flyer = flyer,
                        allFlyers = listOf(flyer),
                        isArabic = false,
                        onSelectFlyer = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flyer_zoom_percent").assertTextEquals("100%")
        composeRule.onNodeWithTag("flyer_zoom_in").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flyer_zoom_percent").assertTextEquals("150%")
        composeRule.onNodeWithTag("flyer_zoom_reset").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flyer_zoom_percent").assertTextEquals("100%")
        composeRule.onNodeWithTag("flyer_page_thumbnails").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1280dp-h900dp")
    fun `admin dashboard and offers render charts and commercial data tables on desktop`() {
        val logs = listOf(
            AuditLog(
                id = "l1",
                actorEmail = "admin@clikdealz.com",
                action = "PUBLISH",
                entityType = "offers",
                entityId = "o1",
                summary = "Published Samsung 4K TV offer"
            )
        )
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    AdminDashboardTab(
                        isArabic = false,
                        adminRole = AdminRole.SUPER_ADMIN,
                        adminEmail = "admin@clikdealz.com",
                        adminUid = "uid_1",
                        isBootstrapAdmin = true,
                        assignedCountries = listOf("qa"),
                        countries = sampleCountries,
                        selectedCountryFilter = null,
                        onSelectCountryFilter = {},
                        users = listOf(UserProfile(id = "u1", userId = "u1", displayName = "Sara", email = "sara@example.com")),
                        stores = sampleStores,
                        products = listOf(Product(id = "p1", nameEn = "QLED TV")),
                        offers = sampleOffers,
                        flyers = emptyList(),
                        coupons = emptyList(),
                        submissions = emptyList(),
                        auditLogs = logs,
                        isSeeding = false,
                        onSeedCatalog = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offer_status_donut_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_bar_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_dashboard_tab")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dashboard_audit_data_table"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_audit_data_table").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1280dp-h900dp")
    fun `admin offers tab renders responsive data table on desktop`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    AdminOffersTab(
                        isArabic = false,
                        adminRole = AdminRole.SUPER_ADMIN,
                        offers = sampleOffers,
                        stores = sampleStores,
                        categories = sampleCategories,
                        countries = sampleCountries,
                        selectedCountryFilter = null,
                        onSelectCountryFilter = {},
                        isUploadingMedia = false,
                        onUploadMedia = { _, _, _, _ -> },
                        aiOfferDraft = null,
                        onGenerateAiDraft = { _, _, _, _, _ -> },
                        onClearAiDraft = {},
                        onSaveOffer = {},
                        onDuplicateOffer = {},
                        onSetOfferStatus = { _, _, _ -> },
                        onDeleteOffer = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_offers_tab")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("offers_data_table"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offers_data_table").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1280dp-h900dp")
    fun `admin reports tab renders regional engagement chart on desktop`() {
        val metrics = listOf(
            AnalyticsMetric(id = "m1", countryId = "qa", totalViews = 1200, totalClicks = 340, totalCouponCopies = 95)
        )
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    AdminReportsTab(
                        isArabic = false,
                        countries = sampleCountries,
                        users = emptyList(),
                        stores = sampleStores,
                        offers = sampleOffers,
                        flyers = emptyList(),
                        coupons = emptyList(),
                        analytics = metrics,
                        auditLogs = emptyList()
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("regional_engagement_chart").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun `admin offers uses mobile card layout on compact width`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    AdminOffersTab(
                        isArabic = false,
                        adminRole = AdminRole.SUPER_ADMIN,
                        offers = sampleOffers,
                        stores = sampleStores,
                        categories = sampleCategories,
                        countries = sampleCountries,
                        selectedCountryFilter = null,
                        onSelectCountryFilter = {},
                        isUploadingMedia = false,
                        onUploadMedia = { _, _, _, _ -> },
                        aiOfferDraft = null,
                        onGenerateAiDraft = { _, _, _, _, _ -> },
                        onClearAiDraft = {},
                        onSaveOffer = {},
                        onDuplicateOffer = {},
                        onSetOfferStatus = { _, _, _ -> },
                        onDeleteOffer = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("offers_mobile_list").assertIsDisplayed()
        composeRule.onNodeWithTag("offers_data_table").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w700dp-h900dp")
    fun `arabic language applies RTL layout direction and renders Arabic home catalog`() {
        var resolvedDirection: LayoutDirection? = null
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.AR) {
                resolvedDirection = LocalLayoutDirection.current
                ProvideAdaptiveLayout {
                    HomeScreen(
                        isArabic = true,
                        selectedRegionId = "qa_doha",
                        banners = listOf(HomepageBanner(id = "b1", titleEn = "Doha Deals", titleAr = "عروض الدوحة", subtitleAr = "خصومات تصل إلى 50٪")),
                        categoriesState = UiState.Success(sampleCategories),
                        storesState = UiState.Success(sampleStores),
                        offersState = UiState.Success(sampleOffers),
                        flyersState = UiState.Success(emptyList()),
                        couponsState = UiState.Success(listOf(Coupon(id = "c1", titleAr = "كوبون خصم", code = "DOHA15", discountLabelAr = "خصم 15%"))),
                        recentlyViewedIds = emptyList(),
                        favouriteIds = emptySet(),
                        appSettings = null,
                        adminRole = AdminRole.CUSTOMER,
                        isSeeding = false,
                        onSeedCatalog = {},
                        onOfferClick = {},
                        onToggleFavouriteOffer = {},
                        onCategoryClick = {},
                        onStoreClick = {},
                        onFlyerClick = {},
                        onCouponClick = {},
                        onSeeAllOffers = {},
                        onSeeAllStores = {},
                        onSeeAllFlyers = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, resolvedDirection)
        composeRule.onNodeWithText("أفضل عروض اليوم").assertIsDisplayed()
        composeRule.onNodeWithText("تلفزيون سامسونج 55 بوصة 4K").assertIsDisplayed()
    }
}
