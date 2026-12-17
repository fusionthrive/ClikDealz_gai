package com.dealhub.shopping.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminModuleType(val code: String, val labelEn: String, val labelAr: String) {
    DASHBOARD("A", "Dashboard", "لوحة القيادة"),
    USERS("B", "Users", "المستخدمون"),
    STORES("C", "Stores", "المتاجر"),
    PRODUCTS("D", "Products", "المنتجات"),
    OFFERS("E", "Offers", "العروض"),
    FLYERS("F", "Flyers", "الكتالوجات"),
    CATEGORIES("G", "Categories", "الفئات"),
    COUNTRIES("H", "Countries", "الدول"),
    COUPONS("I", "Coupons", "الكوبونات"),
    CONTENT("J", "Content", "المحتوى"),
    REPORTS("K", "Reports", "التقارير"),
    SETTINGS("L", "Settings", "الإعدادات")
}

enum class AdminRole(val titleEn: String, val titleAr: String) {
    SUPER_ADMIN("Super Admin", "مدير عام"),
    ADMIN("Admin", "مدير"),
    CONTENT_MANAGER("Content Manager", "مدير المحتوى"),
    COUNTRY_MANAGER("Country Manager", "مدير الدولة"),
    MODERATOR("Moderator", "مراجع"),
    CUSTOMER("Customer", "عميل");

    fun allowedModules(): Set<AdminModuleType> = when (this) {
        SUPER_ADMIN -> AdminModuleType.entries.toSet()
        ADMIN -> setOf(
            AdminModuleType.DASHBOARD, AdminModuleType.USERS, AdminModuleType.STORES,
            AdminModuleType.PRODUCTS, AdminModuleType.OFFERS, AdminModuleType.FLYERS,
            AdminModuleType.CATEGORIES, AdminModuleType.COUNTRIES, AdminModuleType.COUPONS,
            AdminModuleType.CONTENT, AdminModuleType.REPORTS
        )
        CONTENT_MANAGER -> setOf(
            AdminModuleType.DASHBOARD, AdminModuleType.STORES, AdminModuleType.PRODUCTS,
            AdminModuleType.OFFERS, AdminModuleType.FLYERS, AdminModuleType.CATEGORIES,
            AdminModuleType.COUPONS, AdminModuleType.CONTENT, AdminModuleType.REPORTS
        )
        COUNTRY_MANAGER -> setOf(
            AdminModuleType.DASHBOARD, AdminModuleType.STORES, AdminModuleType.PRODUCTS,
            AdminModuleType.OFFERS, AdminModuleType.FLYERS, AdminModuleType.COUNTRIES,
            AdminModuleType.COUPONS, AdminModuleType.REPORTS
        )
        MODERATOR -> setOf(
            AdminModuleType.DASHBOARD, AdminModuleType.STORES, AdminModuleType.OFFERS,
            AdminModuleType.FLYERS, AdminModuleType.COUPONS, AdminModuleType.REPORTS
        )
        CUSTOMER -> emptySet()
    }

    fun canManageUsers(): Boolean = this == SUPER_ADMIN || this == ADMIN
    fun canAssignRoles(): Boolean = this == SUPER_ADMIN
    fun canEditSettings(): Boolean = this == SUPER_ADMIN
    fun canApproveContent(): Boolean = this != CUSTOMER
    fun canDeleteEntities(): Boolean = this == SUPER_ADMIN || this == ADMIN || this == CONTENT_MANAGER

    companion object {
        fun fromRaw(raw: String?): AdminRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class UserStatus {
    ACTIVE, SUSPENDED, DEACTIVATED;

    companion object {
        fun fromRaw(raw: String?): UserStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class OfferStatus {
    DRAFT, PENDING, APPROVED, PUBLISHED, REJECTED, EXPIRED;

    companion object {
        fun fromRaw(raw: String?): OfferStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PUBLISHED
    }
}

enum class FlyerStatus {
    PENDING, APPROVED, PUBLISHED, REJECTED, EXPIRED;

    companion object {
        fun fromRaw(raw: String?): FlyerStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PUBLISHED
    }
}

enum class FavouriteType {
    OFFER, PRODUCT, STORE;

    companion object {
        fun fromRaw(raw: String?): FavouriteType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OFFER
    }
}

enum class NotificationType {
    NEW_OFFER, PROMOTION, NEW_FLYER, FAV_STORE, EXPIRING, COUPON, ANNOUNCEMENT;

    companion object {
        fun fromRaw(raw: String?): NotificationType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ANNOUNCEMENT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String? = null,
    val preferredLanguage: String = "en",
    val preferredCountryId: String = "qa",
    val preferredRegionId: String = "qa_doha",
    val status: String = "ACTIVE",
    val notifyNewOffers: Boolean = true,
    val notifyPromotions: Boolean = true,
    val notifyFlyers: Boolean = true,
    val notifyFavStores: Boolean = true,
    val notifyExpiring: Boolean = true,
    val notifyCoupons: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val fcmToken: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminUser(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "MODERATOR",
    val active: Boolean = true,
    val assignedCountries: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoleDefinition(
    @DocumentId val id: String = "",
    val code: String = "",
    val nameEn: String = "",
    val nameAr: String = "",
    val permissions: List<String> = emptyList(),
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class Country(
    @DocumentId val id: String = "",
    val code: String = "QA",
    val nameEn: String = "Qatar",
    val nameAr: String = "قطر",
    val currencyCode: String = "QAR",
    val currencySymbolAr: String = "ر.ق",
    val flagEmoji: String = "🇶🇦",
    val active: Boolean = true,
    val sortOrder: Long = 0L
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Keep
@IgnoreExtraProperties
data class Region(
    @DocumentId val id: String = "",
    val countryId: String = "qa",
    val nameEn: String = "Doha",
    val nameAr: String = "الدوحة",
    val active: Boolean = true,
    val sortOrder: Long = 0L
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameAr: String = "",
    val iconKey: String = "category",
    val colorHex: String = "#0D2149",
    val subcategoriesEn: List<String> = emptyList(),
    val subcategoriesAr: List<String> = emptyList(),
    val active: Boolean = true,
    val sortOrder: Long = 0L
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun localizedSubcategories(isArabic: Boolean): List<String> =
        if (isArabic) subcategoriesAr else subcategoriesEn
}

@Keep
@IgnoreExtraProperties
data class Brand(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameAr: String = "",
    val logoUrl: String = "",
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class Store(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameAr: String = "",
    val descriptionEn: String = "",
    val descriptionAr: String = "",
    val logoUrl: String = "",
    val countryId: String = "qa",
    val regionIds: List<String> = emptyList(),
    val addressEn: String = "",
    val addressAr: String = "",
    val phone: String = "",
    val website: String = "",
    val openingHours: String = "08:00 AM - 11:30 PM",
    val latitude: Double = 25.2854,
    val longitude: Double = 51.5310,
    val popular: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun localizedDescription(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn
    fun localizedAddress(isArabic: Boolean): String = if (isArabic) addressAr else addressEn
}

@Keep
@IgnoreExtraProperties
data class StoreBranch(
    @DocumentId val id: String = "",
    val storeId: String = "",
    val countryId: String = "qa",
    val regionId: String = "qa_doha",
    val nameEn: String = "",
    val nameAr: String = "",
    val addressEn: String = "",
    val addressAr: String = "",
    val phone: String = "",
    val openingHours: String = "",
    val latitude: Double = 25.2854,
    val longitude: Double = 51.5310,
    val active: Boolean = true
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
    fun localizedAddress(isArabic: Boolean): String = if (isArabic) addressAr else addressEn
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameAr: String = "",
    val descriptionEn: String = "",
    val descriptionAr: String = "",
    val brandName: String = "",
    val categoryId: String = "",
    val subcategory: String = "",
    val storeId: String = "",
    val countryId: String = "qa",
    val imageUrls: List<String> = emptyList(),
    val basePrice: Double = 0.0,
    val currency: String = "QAR",
    val trending: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedName(isArabic: Boolean): String = if (isArabic) nameAr else nameEn
}

@Keep
@IgnoreExtraProperties
data class Offer(
    @DocumentId val id: String = "",
    val productId: String = "",
    val titleEn: String = "",
    val titleAr: String = "",
    val descriptionEn: String = "",
    val descriptionAr: String = "",
    val brandName: String = "",
    val categoryId: String = "",
    val subcategory: String = "",
    val storeId: String = "",
    val storeNameEn: String = "",
    val storeNameAr: String = "",
    val countryId: String = "qa",
    val regionIds: List<String> = emptyList(),
    val imageUrls: List<String> = emptyList(),
    val originalPrice: Double = 0.0,
    val discountedPrice: Double = 0.0,
    val discountPercent: Long = 0L,
    val currency: String = "QAR",
    val externalUrl: String = "",
    val featured: Boolean = false,
    val trending: Boolean = false,
    val published: Boolean = true,
    val status: String = "PUBLISHED",
    val startAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun localizedDescription(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionEn
    fun localizedStoreName(isArabic: Boolean): String = if (isArabic) storeNameAr else storeNameEn
    fun isNotExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis == 0L || expiresAtMillis > nowMillis
}

@Keep
@IgnoreExtraProperties
data class Flyer(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleAr: String = "",
    val storeId: String = "",
    val storeNameEn: String = "",
    val storeNameAr: String = "",
    val countryId: String = "qa",
    val regionIds: List<String> = emptyList(),
    val coverImageUrl: String = "",
    val pdfUrl: String = "",
    val pageImageUrls: List<String> = emptyList(),
    val pageCount: Long = 1L,
    val approved: Boolean = true,
    val published: Boolean = true,
    val status: String = "PUBLISHED",
    val validUntilMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun localizedStoreName(isArabic: Boolean): String = if (isArabic) storeNameAr else storeNameEn
    fun isActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        approved && published && (validUntilMillis == 0L || validUntilMillis > nowMillis)
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleAr: String = "",
    val code: String = "",
    val discountLabelEn: String = "",
    val discountLabelAr: String = "",
    val storeId: String = "",
    val storeNameEn: String = "",
    val storeNameAr: String = "",
    val countryId: String = "qa",
    val termsEn: String = "",
    val termsAr: String = "",
    val instructionsEn: String = "",
    val instructionsAr: String = "",
    val approved: Boolean = true,
    val published: Boolean = true,
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun localizedDiscount(isArabic: Boolean): String = if (isArabic) discountLabelAr else discountLabelEn
    fun localizedStoreName(isArabic: Boolean): String = if (isArabic) storeNameAr else storeNameEn
    fun localizedTerms(isArabic: Boolean): String = if (isArabic) termsAr else termsEn
    fun localizedInstructions(isArabic: Boolean): String = if (isArabic) instructionsAr else instructionsEn
    fun isNotExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis == 0L || expiresAtMillis > nowMillis
}

@Keep
@IgnoreExtraProperties
data class ShoppingList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val itemCount: Long = 0L,
    val completedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShoppingListItem(
    @DocumentId val id: String = "",
    val listId: String = "",
    val userId: String = "",
    val name: String = "",
    val quantity: String = "1",
    val storeName: String = "",
    val checked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Favourite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetId: String = "",
    val targetType: String = "OFFER",
    val title: String = "",
    val subtitle: String = "",
    val imageUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val broadcast: Boolean = false,
    val type: String = "ANNOUNCEMENT",
    val titleEn: String = "",
    val titleAr: String = "",
    val bodyEn: String = "",
    val bodyAr: String = "",
    val targetRoute: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun localizedBody(isArabic: Boolean): String = if (isArabic) bodyAr else bodyEn
}

@Keep
@IgnoreExtraProperties
data class BusinessSubmission(
    @DocumentId val id: String = "",
    val submittedBy: String = "",
    val submissionType: String = "STORE",
    val title: String = "",
    val countryId: String = "qa",
    val notes: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HomepageBanner(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleAr: String = "",
    val subtitleEn: String = "",
    val subtitleAr: String = "",
    val imageUrl: String = "",
    val countryId: String = "qa",
    val targetType: String = "OFFER",
    val targetId: String = "",
    val accentColorHex: String = "#0D2149",
    val active: Boolean = true,
    val sortOrder: Long = 0L
) {
    fun localizedTitle(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun localizedSubtitle(isArabic: Boolean): String = if (isArabic) subtitleAr else subtitleEn
}

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val appName: String = "ClikDealz",
    val defaultCountryId: String = "qa",
    val defaultCurrency: String = "QAR",
    val defaultLanguage: String = "en",
    val maintenanceMode: Boolean = false,
    val announcementEn: String = "",
    val announcementAr: String = "",
    val faqTextEn: String = "",
    val faqTextAr: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val entityType: String = "",
    val entityId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnalyticsMetric(
    @DocumentId val id: String = "",
    val countryId: String = "qa",
    val totalViews: Long = 0L,
    val totalClicks: Long = 0L,
    val totalCouponCopies: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
