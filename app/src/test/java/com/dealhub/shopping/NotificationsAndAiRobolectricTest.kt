package com.dealhub.shopping

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.dealhub.shopping.data.local.NotificationPreferences
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.NotificationType
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.data.repositories.AiGroundingGuard
import com.dealhub.shopping.data.repositories.AiRecommendationResult
import com.dealhub.shopping.data.repositories.AiRepository
import com.dealhub.shopping.data.repositories.AiSearchResult
import com.dealhub.shopping.navigation.Routes
import com.dealhub.shopping.notifications.ClikDealzMessagingService
import com.dealhub.shopping.notifications.FcmTopicClient
import com.dealhub.shopping.notifications.NotificationTopicManager
import com.dealhub.shopping.ui.components.ProvideAdaptiveLayout
import com.dealhub.shopping.ui.screens.account.NotificationsScreen
import com.dealhub.shopping.ui.screens.home.HomeScreen
import com.dealhub.shopping.ui.screens.products.SearchScreen
import com.dealhub.shopping.ui.theme.ClikDealzTheme
import com.dealhub.shopping.utils.AppLanguage
import com.dealhub.shopping.viewmodels.AiRecommendationsUiState
import com.dealhub.shopping.viewmodels.AiSearchUiState
import com.dealhub.shopping.viewmodels.OfferFilterState
import com.dealhub.shopping.viewmodels.UiState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationsAndAiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTopicClient : FcmTopicClient {
        val activeTopics = linkedSetOf<String>()
        val subscribedHistory = mutableListOf<String>()
        val unsubscribedHistory = mutableListOf<String>()

        override suspend fun getToken(): String = "fake-fcm-token-123"

        override suspend fun subscribe(topic: String) {
            activeTopics += topic
            subscribedHistory += topic
        }

        override suspend fun unsubscribe(topic: String) {
            activeTopics -= topic
            unsubscribedHistory += topic
        }
    }

    private val sampleCategories = listOf(
        Category(id = "electronics", nameEn = "Electronics", nameAr = "الإلكترونيات"),
        Category(id = "grocery", nameEn = "Grocery", nameAr = "البقالة")
    )

    private val sampleStores = listOf(
        Store(id = "store_lulu", nameEn = "LuLu Hypermarket", nameAr = "لولو هايبرماركت", countryId = "qa")
    )

    private val sampleOffers = listOf(
        Offer(
            id = "o_tv",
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
            published = true
        ),
        Offer(
            id = "o_rice",
            titleEn = "Royal Basmati Rice 5kg",
            titleAr = "أرز بسمتي 5 كغ",
            storeId = "store_lulu",
            storeNameEn = "LuLu Hypermarket",
            storeNameAr = "لولو هايبرماركت",
            categoryId = "grocery",
            countryId = "qa",
            originalPrice = 60.0,
            discountedPrice = 42.0,
            discountPercent = 30L,
            currency = "QAR",
            featured = false,
            trending = false,
            published = true
        )
    )

    @Test
    fun `topic manager syncs regional and store topics and unsubscribes stale topics`() = runTest {
        val fakeClient = FakeTopicClient()
        val manager = NotificationTopicManager(fakeClient)

        val initial = manager.syncSubscriptions(
            countryId = "qa",
            prefs = NotificationPreferences(),
            favouriteStoreIds = setOf("store_lulu")
        )
        assertTrue(initial.contains("clikdealz_qa_offers"))
        assertTrue(initial.contains("clikdealz_qa_flyers"))
        assertTrue(initial.contains("clikdealz_qa_coupons"))
        assertTrue(initial.contains("clikdealz_store_store_lulu"))
        assertEquals(initial, fakeClient.activeTopics)

        // Switching country to UAE & disabling coupons + favStores unsubscribes old topics cleanly
        val updated = manager.syncSubscriptions(
            countryId = "ae",
            prefs = NotificationPreferences(coupons = false, favStores = false),
            favouriteStoreIds = setOf("store_lulu")
        )
        assertTrue(updated.contains("clikdealz_ae_offers"))
        assertTrue(updated.contains("clikdealz_ae_flyers"))
        assertFalse(updated.contains("clikdealz_ae_coupons"))
        assertFalse(updated.contains("clikdealz_store_store_lulu"))
        assertFalse(fakeClient.activeTopics.contains("clikdealz_qa_offers"))
        assertFalse(fakeClient.activeTopics.contains("clikdealz_store_store_lulu"))
        assertEquals(updated, fakeClient.activeTopics)

        // Follow/unfollow direct topic update
        manager.updateStoreSubscription(storeId = "carrefour_qa", isFollowing = true, favStoresEnabled = true)
        assertTrue(fakeClient.activeTopics.contains("clikdealz_store_carrefour_qa"))
        manager.updateStoreSubscription(storeId = "carrefour_qa", isFollowing = false, favStoresEnabled = true)
        assertFalse(fakeClient.activeTopics.contains("clikdealz_store_carrefour_qa"))
    }

    @Test
    fun `messaging delivery guard and notification channels work as expected`() {
        val prefs = NotificationPreferences(newOffers = true, flyers = false, coupons = true, favStores = true)
        assertTrue(
            NotificationTopicManager.shouldDeliverNotification(
                type = NotificationType.NEW_OFFER,
                storeId = null,
                prefs = prefs,
                favouriteStoreIds = setOf("store_lulu")
            )
        )
        assertFalse(
            NotificationTopicManager.shouldDeliverNotification(
                type = NotificationType.NEW_FLYER,
                storeId = null,
                prefs = prefs,
                favouriteStoreIds = setOf("store_lulu")
            )
        )
        assertFalse(
            NotificationTopicManager.shouldDeliverNotification(
                type = NotificationType.FAV_STORE,
                storeId = "other_store",
                prefs = prefs,
                favouriteStoreIds = setOf("store_lulu")
            )
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ClikDealzMessagingService.ensureNotificationChannels(manager)
        val channelIds = manager.notificationChannels.map { it.id }.toSet()
        assertTrue(channelIds.contains(ClikDealzMessagingService.CHANNEL_OFFERS))
        assertTrue(channelIds.contains(ClikDealzMessagingService.CHANNEL_FLYERS))
        assertTrue(channelIds.contains(ClikDealzMessagingService.CHANNEL_COUPONS))
        assertTrue(channelIds.contains(ClikDealzMessagingService.CHANNEL_FAV_STORES))
        assertTrue(channelIds.contains(ClikDealzMessagingService.CHANNEL_PROMOTIONS))

        assertEquals(
            Routes.offerDetail("o_tv"),
            ClikDealzMessagingService.resolveTargetRoute(mapOf("offerId" to "o_tv"), NotificationType.NEW_OFFER)
        )
        assertEquals(
            Routes.COUPONS,
            ClikDealzMessagingService.resolveTargetRoute(emptyMap(), NotificationType.COUPON)
        )
        assertEquals(
            Routes.FLYERS,
            ClikDealzMessagingService.resolveTargetRoute(emptyMap(), NotificationType.NEW_FLYER)
        )
    }

    @Test
    fun `ai grounding guard blocks invented prices, discounts, and hallucinated IDs`() {
        val repo = AiRepository()

        // Summary containing hallucinated currency price and percentage must be scrubbed
        val rawSearchJson = """
            {
              "keywords": ["QLED TV", "4K"],
              "suggestedCategoryId": "electronics",
              "suggestedStoreId": "fake_store_99",
              "maxPrice": 999.0,
              "minDiscount": 60,
              "recommendedOfferIds": ["o_tv", "invented_offer_id"],
              "recommendationSummary": "Great deal on QLED TV for QAR 999 with 60% OFF at LuLu!"
            }
        """.trimIndent()

        // User did NOT specify a numeric budget or % in query -> maxPrice and minDiscount must be nullified
        val parsedNoCue = repo.parseGroundedSearchJson(
            rawJson = rawSearchJson,
            originalQuery = "Find me a QLED TV deal in Doha",
            validOfferIds = setOf("o_tv", "o_rice"),
            validStoreIds = setOf("store_lulu"),
            validCategoryIds = setOf("electronics", "grocery"),
            isArabic = false
        )
        assertEquals(listOf("o_tv"), parsedNoCue.recommendedOfferIds)
        assertEquals("electronics", parsedNoCue.suggestedCategoryId)
        assertEquals("", parsedNoCue.suggestedStoreId)
        assertNull(parsedNoCue.maxPrice)
        assertNull(parsedNoCue.minDiscount)
        assertFalse(parsedNoCue.recommendationSummary.contains("999"))
        assertFalse(parsedNoCue.recommendationSummary.contains("60%"))

        // User explicitly typed numeric budget & discount -> structured numeric filters are allowed
        val parsedWithCue = repo.parseGroundedSearchJson(
            rawJson = """
                {
                  "keywords": ["QLED TV"],
                  "suggestedCategoryId": "electronics",
                  "suggestedStoreId": "store_lulu",
                  "maxPrice": 2000.0,
                  "minDiscount": 30,
                  "recommendedOfferIds": ["o_tv"],
                  "recommendationSummary": "Matching verified Samsung TV deals from LuLu Hypermarket."
                }
            """.trimIndent(),
            originalQuery = "QLED TV under 2000 with at least 30% off",
            validOfferIds = setOf("o_tv", "o_rice"),
            validStoreIds = setOf("store_lulu"),
            validCategoryIds = setOf("electronics", "grocery"),
            isArabic = false
        )
        assertEquals(2000.0, parsedWithCue.maxPrice ?: 0.0, 0.01)
        assertEquals(30, parsedWithCue.minDiscount)
        assertEquals("store_lulu", parsedWithCue.suggestedStoreId)

        // Arabic summary sanitization + recommendations ID verification
        val scrubbedAr = AiGroundingGuard.sanitizeNoInventedPricesOrDiscounts(
            text = "تلفزيون بسعر 500 ر.ق مع خصم 45%",
            isArabic = true
        )
        assertFalse(scrubbedAr.contains("500"))
        assertFalse(scrubbedAr.contains("45%"))

        val recResult = repo.parseGroundedRecommendationsJson(
            rawJson = """
                {
                  "recommendedOfferIds": ["o_rice", "hallucinated_id"],
                  "focusTags": ["Pantry", "Save 50%"],
                  "summary": "Stock up on staples for $12 only."
                }
            """.trimIndent(),
            validOfferIds = setOf("o_tv", "o_rice"),
            isArabic = false
        )
        assertEquals(listOf("o_rice"), recResult.recommendedOfferIds)
        assertFalse(recResult.summary.contains("12"))
        assertFalse(recResult.focusTags.any { it.contains("50%") })
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `notifications screen toggles preferences, saves them, and opens notification target`() {
        var savedCouponsPref: Boolean? = null
        var openedNotification: NotificationItem? = null
        val sampleNotifs = listOf(
            NotificationItem(
                id = "n1",
                broadcast = true,
                type = NotificationType.NEW_FLYER.name,
                titleEn = "LuLu Weekend Flyer",
                bodyEn = "Browse 12 pages of fresh weekend offers.",
                targetRoute = Routes.FLYERS
            )
        )

        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    NotificationsScreen(
                        isArabic = false,
                        userProfile = UserProfile(id = "u1", userId = "u1", notifyCoupons = true),
                        notifications = sampleNotifs,
                        subscribedTopics = setOf("clikdealz_qa_offers", "clikdealz_qa_flyers"),
                        followedStoreCount = 2,
                        onMarkRead = {},
                        onSavePrefs = { _, _, _, _, _, coupons, _ ->
                            savedCouponsPref = coupons
                        },
                        onOpenNotification = { openedNotification = it },
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fcm_topics_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("pref_switch_coupons").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_notification_prefs_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(false, savedCouponsPref)

        composeRule.onNodeWithTag("notifications_list").performScrollToNode(hasTestTag("notification_card_n1"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("notification_card_n1").performClick()
        composeRule.waitForIdle()
        assertEquals("n1", openedNotification?.id)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `home gemini recommendations only display verified firestore offers with real prices`() {
        var requestedGoal: String? = null
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    HomeScreen(
                        isArabic = false,
                        selectedRegionId = "qa_doha",
                        banners = emptyList(),
                        categoriesState = UiState.Success(sampleCategories),
                        storesState = UiState.Success(sampleStores),
                        offersState = UiState.Success(sampleOffers),
                        flyersState = UiState.Success(emptyList()),
                        couponsState = UiState.Success(emptyList()),
                        recentlyViewedIds = emptyList(),
                        favouriteIds = emptySet(),
                        appSettings = null,
                        adminRole = AdminRole.CUSTOMER,
                        isSeeding = false,
                        aiRecommendationsState = AiRecommendationsUiState.Success(
                            AiRecommendationResult(
                                recommendedOfferIds = listOf("o_tv", "hallucinated_id"),
                                focusTags = listOf("Home Cinema"),
                                summary = "Top electronics pick from your followed LuLu store."
                            )
                        ),
                        onRunAiRecommendations = { requestedGoal = it },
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
        composeRule.onNodeWithTag("home_screen").performScrollToNode(hasTestTag("home_ai_recommendations_row"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Top electronics pick from your followed LuLu store.").assertIsDisplayed()
        composeRule.onNodeWithTag("home_ai_recommendations_row")
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText("Samsung 55-inch 4K QLED TV")))
        // Goal chip triggers Gemini recommendation request
        composeRule.onNodeWithText("Weekend Groceries").performClick()
        composeRule.waitForIdle()
        assertEquals("Weekend Groceries", requestedGoal)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `search screen applies grounded ai filters and verified price notice`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    SearchScreen(
                        isArabic = false,
                        offers = sampleOffers,
                        categories = sampleCategories,
                        stores = sampleStores,
                        filterState = OfferFilterState(query = "Rice", maxPrice = 100.0, minDiscount = 25),
                        aiSearchState = AiSearchUiState.Success(
                            AiSearchResult(
                                keywords = listOf("Basmati", "Rice"),
                                suggestedCategoryId = "grocery",
                                suggestedStoreId = "store_lulu",
                                maxPrice = 100.0,
                                minDiscount = 25,
                                recommendedOfferIds = listOf("o_rice"),
                                recommendationSummary = "Pantry staples available at LuLu Hypermarket."
                            )
                        ),
                        favouriteIds = emptySet(),
                        onUpdateFilter = {},
                        onRunAiSearch = {},
                        onClearFilters = {},
                        onOfferClick = {},
                        onToggleFavourite = {},
                        onBack = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ai_search_summary_card").assertIsDisplayed()
        composeRule.onNodeWithText("Royal Basmati Rice 5kg").assertIsDisplayed()
        composeRule.onNodeWithText("Samsung 55-inch 4K QLED TV").assertDoesNotExist()
    }
}
