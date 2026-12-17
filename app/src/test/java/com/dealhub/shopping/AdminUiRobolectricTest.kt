package com.dealhub.shopping

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.ui.screens.admin.AdminAuthStatusCard
import com.dealhub.shopping.ui.screens.admin.AdminSearchAndPaginationBar
import com.dealhub.shopping.ui.screens.admin.AdminSettingsTab
import com.dealhub.shopping.ui.screens.admin.AdminUsersTab
import com.dealhub.shopping.ui.screens.categories.CategoriesScreen
import com.dealhub.shopping.ui.screens.coupons.CouponsScreen
import com.dealhub.shopping.ui.theme.ClikDealzTheme
import com.dealhub.shopping.utils.AppLanguage
import com.dealhub.shopping.viewmodels.UiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdminUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `admin auth status card displays verified super admin details`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                AdminAuthStatusCard(
                    adminRole = AdminRole.SUPER_ADMIN,
                    adminEmail = "rizwanaqlife@gmail.com",
                    adminUid = "uid_super_1234567890",
                    isBootstrapAdmin = true,
                    assignedCountries = listOf("qa", "ae"),
                    isArabic = false
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Super Admin").assertIsDisplayed()
        composeRule.onNodeWithText("rizwanaqlife@gmail.com").assertIsDisplayed()
        composeRule.onNodeWithText("Root Admin").assertIsDisplayed()
        composeRule.onNodeWithText("12 Modules Enabled").assertIsDisplayed()
    }

    @Test
    fun `admin search and pagination bar updates query and page number`() {
        var query by mutableStateOf("")
        var currentPage by mutableIntStateOf(1)

        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                AdminSearchAndPaginationBar(
                    searchQuery = query,
                    onSearchChange = { query = it },
                    searchLabel = "Search items",
                    currentPage = currentPage,
                    totalPages = 3,
                    totalItems = 22,
                    isArabic = false,
                    onPageChange = { currentPage = it },
                    testTagPrefix = "test_items"
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_items_page_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("test_items_next_page").performClick()
        composeRule.waitForIdle()
        assertEquals(2, currentPage)

        composeRule.onNodeWithTag("test_items_search_input").performTextInput("Samsung")
        composeRule.waitForIdle()
        assertEquals("Samsung", query)
    }

    @Test
    fun `admin users tab hides role assignment for non-super-admin`() {
        val sampleUser = UserProfile(
            id = "u1",
            userId = "u1",
            displayName = "Ali Hassan",
            email = "ali@example.com",
            preferredCountryId = "qa",
            status = "ACTIVE"
        )

        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                AdminUsersTab(
                    isArabic = false,
                    adminRole = AdminRole.ADMIN,
                    users = listOf(sampleUser),
                    adminUsers = emptyList(),
                    roles = emptyList(),
                    countries = listOf(Country(id = "qa", code = "QA", nameEn = "Qatar")),
                    onUpdateUserStatus = { _, _ -> },
                    onAssignAdminRole = { _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ali Hassan").assertIsDisplayed()
        composeRule.onNodeWithText("Assign Role").assertDoesNotExist()
    }

    @Test
    fun `admin settings tab locks save button for non-super-admin`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                AdminSettingsTab(
                    isArabic = false,
                    adminRole = AdminRole.MODERATOR,
                    countries = listOf(Country(id = "qa", code = "QA", nameEn = "Qatar")),
                    currentSettings = AppSettings(),
                    onSaveSettings = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Only Super Admin can save global app settings.").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_save_settings_button").assertIsNotEnabled()
    }

    @Test
    fun `admin settings tab enables save button for super admin`() {
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                AdminSettingsTab(
                    isArabic = false,
                    adminRole = AdminRole.SUPER_ADMIN,
                    countries = listOf(Country(id = "qa", code = "QA", nameEn = "Qatar")),
                    currentSettings = AppSettings(),
                    onSaveSettings = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_save_settings_button").assertIsEnabled()
    }

    @Test
    fun `customer categories screen renders categories without error`() {
        val cats = listOf(
            Category(id = "electronics", nameEn = "Electronics", nameAr = "الإلكترونيات"),
            Category(id = "grocery", nameEn = "Grocery", nameAr = "البقالة")
        )
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                CategoriesScreen(
                    isArabic = false,
                    categoriesState = UiState.Success(cats),
                    offers = listOf(Offer(id = "o1", categoryId = "electronics")),
                    onCategoryClick = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("category_card_electronics").assertIsDisplayed()
    }

    @Test
    fun `customer coupons screen renders active coupon codes`() {
        val coupons = listOf(
            Coupon(
                id = "c1",
                titleEn = "Weekend Tech Saver",
                code = "DOHA15",
                discountLabelEn = "15% OFF",
                storeNameEn = "Fnac Qatar"
            )
        )
        composeRule.setContent {
            ClikDealzTheme(darkTheme = false, language = AppLanguage.EN) {
                CouponsScreen(
                    isArabic = false,
                    couponsState = UiState.Success(coupons),
                    onCouponCopied = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("DOHA15").assertIsDisplayed()
    }
}
