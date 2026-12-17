package com.dealhub.shopping

import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.ui.screens.admin.paginate
import com.dealhub.shopping.utils.AppLanguage
import com.dealhub.shopping.utils.ArabicStrings
import com.dealhub.shopping.utils.EnglishStrings
import com.dealhub.shopping.utils.currencyDisplay
import com.dealhub.shopping.utils.formatExpiryDate
import com.dealhub.shopping.utils.formatPrice
import com.dealhub.shopping.utils.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginationAndFormattersTest {

    @Test
    fun `paginate handles empty lists, mid pages, final slice, and clamped bounds`() {
        val emptyResult = paginate(emptyList<String>(), page = 3, pageSize = 8)
        assertEquals(1, emptyResult.page)
        assertEquals(1, emptyResult.totalPages)
        assertEquals(0, emptyResult.totalItems)
        assertTrue(emptyResult.items.isEmpty())

        val source = (1..19).map { "Item $it" }
        val page1 = paginate(source, page = 1, pageSize = 8)
        assertEquals(3, page1.totalPages)
        assertEquals(8, page1.items.size)
        assertEquals("Item 1", page1.items.first())

        val page3 = paginate(source, page = 99, pageSize = 8)
        assertEquals(3, page3.page)
        assertEquals(listOf("Item 17", "Item 18", "Item 19"), page3.items)

        val clampedLow = paginate(source, page = -5, pageSize = 8)
        assertEquals(1, clampedLow.page)
        assertEquals("Item 1", clampedLow.items.first())
    }

    @Test
    fun `formatPrice and currencyDisplay render English and Arabic currencies correctly`() {
        val enPrice = formatPrice(199.0, "QAR", isArabic = false)
        assertEquals("QAR 199", enPrice)

        val arPrice = formatPrice(199.5, "QAR", isArabic = true)
        assertTrue(arPrice.contains("ر.ق"))

        val qatar = Country(id = "qa", currencyCode = "QAR", currencySymbolAr = "ر.ق")
        assertEquals("QAR", qatar.currencyDisplay(isArabic = false))
        assertEquals("ر.ق", qatar.currencyDisplay(isArabic = true))
    }

    @Test
    fun `formatExpiryDate handles zero and non-zero millis`() {
        assertEquals("Active", formatExpiryDate(0L, isArabic = false))
        assertEquals("ساري", formatExpiryDate(0L, isArabic = true))
        assertTrue(formatExpiryDate(1_750_000_000_000L, isArabic = false).isNotBlank())
    }

    @Test
    fun `localization resolves English and Arabic string packs`() {
        assertEquals(AppLanguage.AR, AppLanguage.fromCode("AR"))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("unknown"))
        assertEquals(EnglishStrings, stringsForLanguage(AppLanguage.EN))
        assertEquals(ArabicStrings, stringsForLanguage(AppLanguage.AR))
        assertEquals("لوحة الإدارة", ArabicStrings.adminConsole)
        assertEquals("Admin Console", EnglishStrings.adminConsole)
    }
}
