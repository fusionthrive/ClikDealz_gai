package com.dealhub.shopping

import com.dealhub.shopping.data.models.AdminModuleType
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.Offer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsAndRolePermissionsTest {

    @Test
    fun `role parsing falls back safely to customer`() {
        assertEquals(AdminRole.SUPER_ADMIN, AdminRole.fromRaw("super_admin"))
        assertEquals(AdminRole.MODERATOR, AdminRole.fromRaw("MODERATOR"))
        assertEquals(AdminRole.COUNTRY_MANAGER, AdminRole.fromRaw("COUNTRY_MANAGER"))
        assertEquals(AdminRole.CUSTOMER, AdminRole.fromRaw(null))
        assertEquals(AdminRole.CUSTOMER, AdminRole.fromRaw("UNKNOWN_ROLE"))
    }

    @Test
    fun `role module permissions match RBAC hierarchy`() {
        assertEquals(12, AdminRole.SUPER_ADMIN.allowedModules().size)
        assertTrue(AdminModuleType.SETTINGS in AdminRole.SUPER_ADMIN.allowedModules())

        assertFalse(AdminModuleType.SETTINGS in AdminRole.ADMIN.allowedModules())
        assertTrue(AdminModuleType.USERS in AdminRole.ADMIN.allowedModules())

        assertFalse(AdminModuleType.USERS in AdminRole.CONTENT_MANAGER.allowedModules())
        assertTrue(AdminModuleType.CONTENT in AdminRole.CONTENT_MANAGER.allowedModules())

        assertTrue(AdminModuleType.COUNTRIES in AdminRole.COUNTRY_MANAGER.allowedModules())
        assertFalse(AdminModuleType.CONTENT in AdminRole.COUNTRY_MANAGER.allowedModules())

        assertEquals(
            setOf(
                AdminModuleType.DASHBOARD,
                AdminModuleType.STORES,
                AdminModuleType.OFFERS,
                AdminModuleType.FLYERS,
                AdminModuleType.COUPONS,
                AdminModuleType.REPORTS
            ),
            AdminRole.MODERATOR.allowedModules()
        )
        assertTrue(AdminRole.CUSTOMER.allowedModules().isEmpty())
    }

    @Test
    fun `role capability flags enforce strict privilege separation`() {
        assertTrue(AdminRole.SUPER_ADMIN.canAssignRoles())
        assertTrue(AdminRole.SUPER_ADMIN.canEditSettings())
        assertTrue(AdminRole.SUPER_ADMIN.canManageUsers())
        assertTrue(AdminRole.SUPER_ADMIN.canDeleteEntities())

        assertFalse(AdminRole.ADMIN.canAssignRoles())
        assertFalse(AdminRole.ADMIN.canEditSettings())
        assertTrue(AdminRole.ADMIN.canManageUsers())
        assertTrue(AdminRole.ADMIN.canDeleteEntities())

        assertFalse(AdminRole.MODERATOR.canManageUsers())
        assertFalse(AdminRole.MODERATOR.canDeleteEntities())
        assertTrue(AdminRole.MODERATOR.canApproveContent())

        assertFalse(AdminRole.CUSTOMER.canApproveContent())
    }

    @Test
    fun `offer flyer and coupon lifecycle and localization helpers work properly`() {
        val now = 1_700_000_000_000L
        val activeOffer = Offer(
            titleEn = "Smart TV",
            titleAr = "تلفزيون ذكي",
            storeNameEn = "LuLu",
            storeNameAr = "لولو",
            expiresAtMillis = now + 86_400_000L
        )
        val expiredOffer = activeOffer.copy(expiresAtMillis = now - 1_000L)
        val timelessOffer = activeOffer.copy(expiresAtMillis = 0L)

        assertTrue(activeOffer.isNotExpired(now))
        assertFalse(expiredOffer.isNotExpired(now))
        assertTrue(timelessOffer.isNotExpired(now))
        assertEquals("Smart TV", activeOffer.localizedTitle(isArabic = false))
        assertEquals("تلفزيون ذكي", activeOffer.localizedTitle(isArabic = true))

        val activeFlyer = Flyer(approved = true, published = true, validUntilMillis = now + 10_000L)
        val unapprovedFlyer = activeFlyer.copy(approved = false)
        assertTrue(activeFlyer.isActive(now))
        assertFalse(unapprovedFlyer.isActive(now))

        val activeCoupon = Coupon(
            discountLabelEn = "20% OFF",
            discountLabelAr = "خصم 20%",
            expiresAtMillis = now + 10_000L
        )
        assertTrue(activeCoupon.isNotExpired(now))
        assertEquals("خصم 20%", activeCoupon.localizedDiscount(isArabic = true))

        val category = Category(
            nameEn = "Grocery",
            nameAr = "البقالة",
            subcategoriesEn = listOf("Fresh", "Dairy"),
            subcategoriesAr = listOf("طازج", "ألبان")
        )
        assertEquals(listOf("طازج", "ألبان"), category.localizedSubcategories(true))
        assertEquals("Qatar", Country(nameEn = "Qatar", nameAr = "قطر").localizedName(false))
    }
}
