package com.dealhub.shopping.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dealhub.shopping.data.models.NotificationType
import com.dealhub.shopping.utils.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "clikdealz_prefs")

data class NotificationPreferences(
    val newOffers: Boolean = true,
    val promotions: Boolean = true,
    val flyers: Boolean = true,
    val favStores: Boolean = true,
    val expiring: Boolean = true,
    val coupons: Boolean = true,
    val announcements: Boolean = true
) {
    fun isTypeEnabled(type: NotificationType): Boolean = when (type) {
        NotificationType.NEW_OFFER -> newOffers
        NotificationType.PROMOTION -> promotions
        NotificationType.NEW_FLYER -> flyers
        NotificationType.FAV_STORE -> favStores
        NotificationType.EXPIRING -> expiring
        NotificationType.COUPON -> coupons
        NotificationType.ANNOUNCEMENT -> announcements
    }
}

data class UserAppPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val countryId: String = "qa",
    val regionId: String = "qa_doha",
    val darkMode: Boolean = false,
    val recentlyViewedIds: List<String> = emptyList(),
    val notificationPrefs: NotificationPreferences = NotificationPreferences(),
    val favouriteStoreIds: Set<String> = emptySet(),
    val pendingFcmToken: String? = null
)

class AppPreferencesStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language")
    private val keyCountry = stringPreferencesKey("country_id")
    private val keyRegion = stringPreferencesKey("region_id")
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyRecentlyViewed = stringPreferencesKey("recently_viewed_ids")
    private val keyNotifyOffers = booleanPreferencesKey("notify_new_offers")
    private val keyNotifyPromotions = booleanPreferencesKey("notify_promotions")
    private val keyNotifyFlyers = booleanPreferencesKey("notify_flyers")
    private val keyNotifyFavStores = booleanPreferencesKey("notify_fav_stores")
    private val keyNotifyExpiring = booleanPreferencesKey("notify_expiring")
    private val keyNotifyCoupons = booleanPreferencesKey("notify_coupons")
    private val keyNotifyAnnouncements = booleanPreferencesKey("notify_announcements")
    private val keyFavStoreIds = stringSetPreferencesKey("fav_store_ids")
    private val keyPendingFcmToken = stringPreferencesKey("pending_fcm_token")

    val preferences: Flow<UserAppPreferences> = context.dataStore.data.map { prefs ->
        UserAppPreferences(
            language = AppLanguage.fromCode(prefs[keyLanguage]),
            countryId = prefs[keyCountry] ?: "qa",
            regionId = prefs[keyRegion] ?: "qa_doha",
            darkMode = prefs[keyDarkMode] ?: false,
            recentlyViewedIds = prefs[keyRecentlyViewed]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?: emptyList(),
            notificationPrefs = NotificationPreferences(
                newOffers = prefs[keyNotifyOffers] ?: true,
                promotions = prefs[keyNotifyPromotions] ?: true,
                flyers = prefs[keyNotifyFlyers] ?: true,
                favStores = prefs[keyNotifyFavStores] ?: true,
                expiring = prefs[keyNotifyExpiring] ?: true,
                coupons = prefs[keyNotifyCoupons] ?: true,
                announcements = prefs[keyNotifyAnnouncements] ?: true
            ),
            favouriteStoreIds = prefs[keyFavStoreIds] ?: emptySet(),
            pendingFcmToken = prefs[keyPendingFcmToken]
        )
    }

    suspend fun currentPreferences(): UserAppPreferences = preferences.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[keyLanguage] = language.code }
    }

    suspend fun setCountryAndRegion(countryId: String, regionId: String) {
        context.dataStore.edit {
            it[keyCountry] = countryId
            it[keyRegion] = regionId
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun setNotificationPreferences(notifPrefs: NotificationPreferences) {
        context.dataStore.edit {
            it[keyNotifyOffers] = notifPrefs.newOffers
            it[keyNotifyPromotions] = notifPrefs.promotions
            it[keyNotifyFlyers] = notifPrefs.flyers
            it[keyNotifyFavStores] = notifPrefs.favStores
            it[keyNotifyExpiring] = notifPrefs.expiring
            it[keyNotifyCoupons] = notifPrefs.coupons
            it[keyNotifyAnnouncements] = notifPrefs.announcements
        }
    }

    suspend fun setFavouriteStoreIds(storeIds: Set<String>) {
        context.dataStore.edit { it[keyFavStoreIds] = storeIds }
    }

    suspend fun setPendingFcmToken(token: String?) {
        context.dataStore.edit { prefs ->
            if (token.isNullOrBlank()) prefs.remove(keyPendingFcmToken)
            else prefs[keyPendingFcmToken] = token
        }
    }

    suspend fun recordRecentlyViewed(offerId: String) {
        if (offerId.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[keyRecentlyViewed]
                ?.split(",")
                ?.filter { it.isNotBlank() && it != offerId }
                .orEmpty()
            val updated = (listOf(offerId) + current).take(12)
            prefs[keyRecentlyViewed] = updated.joinToString(",")
        }
    }
}
