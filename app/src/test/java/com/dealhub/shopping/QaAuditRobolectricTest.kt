package com.dealhub.shopping

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dealhub.shopping.data.local.AppPreferencesStore
import com.dealhub.shopping.data.local.CachedCategoryEntity
import com.dealhub.shopping.data.local.CachedOfferEntity
import com.dealhub.shopping.data.local.CachedStoreEntity
import com.dealhub.shopping.data.local.ClikDealzDatabase
import com.dealhub.shopping.data.local.NotificationPreferences
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.data.repositories.AdminRepository
import com.dealhub.shopping.data.repositories.CatalogRepository
import com.dealhub.shopping.data.repositories.UserRepository
import com.dealhub.shopping.navigation.Routes
import com.dealhub.shopping.notifications.ClikDealzMessagingService
import com.dealhub.shopping.ui.components.ProvideAdaptiveLayout
import com.dealhub.shopping.ui.screens.account.AccountScreen
import com.dealhub.shopping.ui.screens.auth.AuthScreen
import com.dealhub.shopping.ui.theme.ClikDealzTheme
import com.dealhub.shopping.utils.AppLanguage
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QaAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var roomDb: ClikDealzDatabase

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:1234567890:android:abcdef123456")
                    .setApiKey("test-api-key-only-for-robolectric")
                    .setProjectId("ai-studio-applet-webapp-62375")
                    .setStorageBucket("ai-studio-applet-webapp-62375.appspot.com")
                    .build()
            )
        }
        roomDb = Room.inMemoryDatabaseBuilder(context, ClikDealzDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        roomDb.close()
    }

    @Test
    fun `manifest, permissions, Play policy compliance, launcher icons, and splash resources are valid`() {
        assertEquals("com.aistudio.clikdealz.qxmrkp", BuildConfig.APPLICATION_ID)
        val appName = context.getString(R.string.app_name)
        assertEquals("ClikDealz", appName)
        assertTrue(appName.length <= 30)

        @Suppress("DEPRECATION")
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_ACTIVITIES or
                PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains(Manifest.permission.INTERNET))
        assertTrue(perms.contains(Manifest.permission.ACCESS_NETWORK_STATE))
        assertTrue(perms.contains(Manifest.permission.POST_NOTIFICATIONS))

        // Play Policy: no broad storage or location permissions
        assertFalse(perms.contains(Manifest.permission.READ_EXTERNAL_STORAGE))
        assertFalse(perms.contains(Manifest.permission.WRITE_EXTERNAL_STORAGE))
        assertFalse(perms.contains("android.permission.READ_MEDIA_IMAGES"))
        assertFalse(perms.contains("android.permission.READ_MEDIA_VIDEO"))
        assertFalse(perms.contains(Manifest.permission.ACCESS_FINE_LOCATION))
        assertFalse(perms.contains(Manifest.permission.ACCESS_COARSE_LOCATION))

        val serviceNames = pkgInfo.services?.map { it.name }.orEmpty()
        assertTrue(serviceNames.contains(ClikDealzMessagingService::class.java.name))

        // Verify adaptive icon, monochrome layer, and splash drawables resolve cleanly
        assertNotNull(context.getDrawable(R.mipmap.ic_launcher))
        assertNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
        assertNotNull(context.getDrawable(R.drawable.ic_launcher_monochrome))
        assertNotNull(context.getDrawable(R.drawable.ic_splash_logo))
        assertNotNull(context.getDrawable(R.drawable.splash_screen_legacy))
    }

    @Test
    fun `navigation route helpers construct deterministic destinations`() {
        assertEquals(
            setOf("home", "categories", "offers", "flyers", "account"),
            setOf(Routes.HOME, Routes.CATEGORIES, Routes.OFFERS, Routes.FLYERS, Routes.ACCOUNT)
        )
        assertEquals("category_detail/electronics", Routes.categoryDetail("electronics"))
        assertEquals("offer_detail/offer_42", Routes.offerDetail("offer_42"))
        assertEquals("flyer_viewer/flyer_9", Routes.flyerViewer("flyer_9"))
        assertEquals("store_detail/store_lulu", Routes.storeDetail("store_lulu"))
    }

    @Test
    fun `room offline cache stores and retrieves categories, stores, and offers by country`() = runTest {
        val dao = roomDb.cacheDao()
        val auth = FirebaseAuth.getInstance()
        val db = FirebaseFirestore.getInstance()
        val repo = CatalogRepository(db, dao, auth)

        dao.upsertCategories(
            listOf(
                CachedCategoryEntity("grocery", "Grocery", "البقالة", "local_grocery_store", "#2E7D32", 2),
                CachedCategoryEntity("electronics", "Electronics", "الإلكترونيات", "devices", "#0D2149", 1)
            )
        )
        dao.upsertStores(
            listOf(
                CachedStoreEntity("s_qa", "LuLu Qatar", "لولو قطر", "", "", "", "qa", "Doha", "الدوحة", "", "", "08:00-23:00", true),
                CachedStoreEntity("s_ae", "Carrefour UAE", "كارفور الإمارات", "", "", "", "ae", "Dubai", "دبي", "", "", "08:00-23:00", true)
            )
        )
        dao.upsertOffers(
            listOf(
                CachedOfferEntity("o_low", "Juice 1L", "عصير", "", "", "Almarai", "grocery", "s_qa", "LuLu Qatar", "لولو", "qa", "", 15.0, 12.0, 20L, "QAR", "", false, false, 0L, 1000L),
                CachedOfferEntity("o_high", "QLED TV", "تلفزيون", "", "", "Samsung", "electronics", "s_qa", "LuLu Qatar", "لولو", "qa", "", 3000.0, 1800.0, 40L, "QAR", "", true, true, 0L, 1000L),
                CachedOfferEntity("o_ae", "Dubai Offer", "عرض دبي", "", "", "Sony", "electronics", "s_ae", "Carrefour UAE", "كارفور", "ae", "", 500.0, 350.0, 30L, "AED", "", false, false, 0L, 1000L)
            )
        )

        val cachedCats = repo.observeCachedCategories().first()
        assertEquals(listOf("electronics", "grocery"), cachedCats.map { it.id })

        val cachedQaStores = repo.observeCachedStores("qa").first()
        assertEquals(listOf("s_qa"), cachedQaStores.map { it.id })

        val cachedQaOffers = repo.observeCachedOffers("qa").first()
        assertEquals(listOf("o_high", "o_low"), cachedQaOffers.map { it.id })
        assertTrue(cachedQaOffers.all { it.currency == "QAR" })
    }

    @Test
    fun `datastore preferences persist language, country, dark mode, and notification settings`() = runTest {
        val prefsStore = AppPreferencesStore(context)
        prefsStore.setLanguage(AppLanguage.AR)
        prefsStore.setCountryAndRegion("ae", "ae_dubai")
        prefsStore.setDarkMode(true)
        prefsStore.setNotificationPreferences(
            NotificationPreferences(newOffers = true, flyers = false, coupons = true, favStores = false)
        )
        repeat(15) { idx -> prefsStore.recordRecentlyViewed("offer_$idx") }

        val snapshot = prefsStore.currentPreferences()
        assertEquals(AppLanguage.AR, snapshot.language)
        assertEquals("ae", snapshot.countryId)
        assertEquals("ae_dubai", snapshot.regionId)
        assertTrue(snapshot.darkMode)
        assertFalse(snapshot.notificationPrefs.flyers)
        assertFalse(snapshot.notificationPrefs.favStores)
        assertEquals(12, snapshot.recentlyViewedIds.size)
        assertEquals("offer_14", snapshot.recentlyViewedIds.first())
    }

    @Test
    fun `unauthenticated repository calls and invalid storage uploads are rejected`() = runTest {
        val auth = FirebaseAuth.getInstance()
        auth.signOut()
        val db = FirebaseFirestore.getInstance()
        val storage = FirebaseStorage.getInstance()
        val adminRepo = AdminRepository(db, auth, storage)
        val userRepo = UserRepository(db, auth)

        assertFalse(adminRepo.isBootstrapSuperAdminEmail())
        assertTrue(adminRepo.claimBootstrapSuperAdmin().isFailure)
        assertTrue(
            adminRepo.uploadFileToStorage(
                folder = "products/offers",
                fileName = "offer.jpg",
                uri = Uri.parse("content://media/external/images/1")
            ).isFailure
        )
        assertTrue(userRepo.ensureUserProfile().isFailure)
        assertTrue(userRepo.updateProfileDetails("Test User", null).isFailure)
        assertTrue(userRepo.updateFcmToken("sample-token").isFailure)
    }

    @Test
    @Config(qualifiers = "w390dp-h844dp")
    fun `auth screen renders and opens privacy disclosures on compact phone`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    AuthScreen(
                        language = AppLanguage.EN,
                        onToggleLanguage = {},
                        onAuthSuccess = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("auth_language_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("auth_privacy_disclosures_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("privacy_disclosures_dialog")
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText("Privacy & Data Safety Disclosures")))
        composeRule.onNodeWithTag("privacy_disclosures_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("privacy_disclosures_dialog").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w700dp-h900dp")
    fun `account screen renders arabic RTL layout and opens privacy disclosures on medium tablet`() {
        var resolvedDirection: LayoutDirection? = null
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.AR) {
                resolvedDirection = LocalLayoutDirection.current
                ProvideAdaptiveLayout {
                    AccountScreen(
                        userProfile = UserProfile(id = "u1", userId = "u1", displayName = "سارة", email = "sara@example.com"),
                        adminRole = AdminRole.CUSTOMER,
                        language = AppLanguage.AR,
                        darkMode = false,
                        countryLabel = "قطر",
                        regionLabel = "الدوحة",
                        favourites = emptyList(),
                        unreadNotifications = 2,
                        shoppingListCount = 1,
                        appSettings = null,
                        onEditProfile = { _, _ -> },
                        onToggleLanguage = {},
                        onToggleDarkMode = {},
                        onOpenLocationPicker = {},
                        onOpenShoppingLists = {},
                        onOpenNotifications = {},
                        onOpenAdminConsole = {},
                        onRemoveFavourite = {},
                        onOpenFavouriteOffer = {},
                        onOpenFavouriteStore = {},
                        onSubmitBusinessProposal = { _, _, _ -> },
                        onSignOut = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, resolvedDirection)
        composeRule.onNodeWithTag("account_privacy_disclosures_row").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("privacy_disclosures_dialog")
            .assertIsDisplayed()
            .assert(hasAnyDescendant(hasText("الخصوصية وإفصاحات البيانات")))
    }

    @Test
    @Config(qualifiers = "w1280dp-h900dp")
    fun `account screen shows admin console card and privacy disclosures on expanded desktop`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = true, language = AppLanguage.EN) {
                ProvideAdaptiveLayout {
                    AccountScreen(
                        userProfile = UserProfile(id = "u_admin", userId = "u_admin", displayName = "Super Admin", email = "rizwanaqlife@gmail.com"),
                        adminRole = AdminRole.SUPER_ADMIN,
                        language = AppLanguage.EN,
                        darkMode = true,
                        countryLabel = "Qatar",
                        regionLabel = "Doha",
                        favourites = emptyList(),
                        unreadNotifications = 0,
                        shoppingListCount = 3,
                        appSettings = null,
                        onEditProfile = { _, _ -> },
                        onToggleLanguage = {},
                        onToggleDarkMode = {},
                        onOpenLocationPicker = {},
                        onOpenShoppingLists = {},
                        onOpenNotifications = {},
                        onOpenAdminConsole = {},
                        onRemoveFavourite = {},
                        onOpenFavouriteOffer = {},
                        onOpenFavouriteStore = {},
                        onSubmitBusinessProposal = { _, _, _ -> },
                        onSignOut = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("open_admin_console_card").assertIsDisplayed()
        composeRule.onNodeWithTag("account_privacy_disclosures_row").assertIsDisplayed()
    }
}
