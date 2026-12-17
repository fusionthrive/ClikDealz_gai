package com.dealhub.shopping.notifications

import android.util.Log
import com.dealhub.shopping.data.local.NotificationPreferences
import com.dealhub.shopping.data.models.NotificationType
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

interface FcmTopicClient {
    suspend fun getToken(): String?
    suspend fun subscribe(topic: String)
    suspend fun unsubscribe(topic: String)
}

class FirebaseFcmTopicClient : FcmTopicClient {
    override suspend fun getToken(): String? = runCatching {
        FirebaseMessaging.getInstance().token.await()
    }.getOrNull()

    override suspend fun subscribe(topic: String) {
        FirebaseMessaging.getInstance().subscribeToTopic(topic).await()
    }

    override suspend fun unsubscribe(topic: String) {
        FirebaseMessaging.getInstance().unsubscribeFromTopic(topic).await()
    }
}

class NotificationTopicManager(
    private val topicClient: FcmTopicClient = FirebaseFcmTopicClient()
) {
    companion object {
        private const val TAG = "ClikDealzTopics"

        private val SUPPORTED_COUNTRIES = listOf("qa", "sa", "ae", "kw", "bh", "om", "eg")

        fun sanitizeTopicPart(raw: String): String =
            raw.trim().lowercase().replace(Regex("[^a-z0-9_\\-.~%]"), "_").ifBlank { "default" }

        fun regionalTopic(countryId: String, type: NotificationType): String {
            val cleanCountry = sanitizeTopicPart(countryId.ifBlank { "qa" })
            val suffix = when (type) {
                NotificationType.NEW_OFFER -> "offers"
                NotificationType.PROMOTION -> "promotions"
                NotificationType.NEW_FLYER -> "flyers"
                NotificationType.FAV_STORE -> "fav_stores"
                NotificationType.EXPIRING -> "expiring"
                NotificationType.COUPON -> "coupons"
                NotificationType.ANNOUNCEMENT -> "announcements"
            }
            return "clikdealz_${cleanCountry}_$suffix"
        }

        fun storeTopic(storeId: String): String =
            "clikdealz_store_${sanitizeTopicPart(storeId)}"

        fun buildDesiredTopics(
            countryId: String,
            prefs: NotificationPreferences,
            favouriteStoreIds: Set<String>
        ): Set<String> {
            val desired = mutableSetOf<String>()
            if (prefs.newOffers) desired += regionalTopic(countryId, NotificationType.NEW_OFFER)
            if (prefs.promotions) desired += regionalTopic(countryId, NotificationType.PROMOTION)
            if (prefs.flyers) desired += regionalTopic(countryId, NotificationType.NEW_FLYER)
            if (prefs.expiring) desired += regionalTopic(countryId, NotificationType.EXPIRING)
            if (prefs.coupons) desired += regionalTopic(countryId, NotificationType.COUPON)
            if (prefs.announcements) desired += regionalTopic(countryId, NotificationType.ANNOUNCEMENT)
            if (prefs.favStores) {
                favouriteStoreIds.filter { it.isNotBlank() }.forEach { storeId ->
                    desired += storeTopic(storeId)
                }
            }
            return desired
        }

        fun shouldDeliverNotification(
            type: NotificationType,
            storeId: String?,
            prefs: NotificationPreferences,
            favouriteStoreIds: Set<String>
        ): Boolean {
            if (!prefs.isTypeEnabled(type)) return false
            if (type == NotificationType.FAV_STORE && !storeId.isNullOrBlank()) {
                return favouriteStoreIds.isEmpty() || favouriteStoreIds.contains(storeId)
            }
            return true
        }
    }

    private var lastSyncedTopics: Set<String> = emptySet()
    private var lastCountryId: String? = null

    suspend fun fetchRegistrationToken(): String? = topicClient.getToken()

    suspend fun syncSubscriptions(
        countryId: String,
        prefs: NotificationPreferences,
        favouriteStoreIds: Set<String>
    ): Set<String> {
        val normalizedCountry = sanitizeTopicPart(countryId.ifBlank { "qa" })
        val desired = buildDesiredTopics(normalizedCountry, prefs, favouriteStoreIds)

        val previousCountry = lastCountryId
        val staleCountryTopics = if (previousCountry != null && previousCountry != normalizedCountry) {
            listOf(
                NotificationType.NEW_OFFER,
                NotificationType.PROMOTION,
                NotificationType.NEW_FLYER,
                NotificationType.EXPIRING,
                NotificationType.COUPON,
                NotificationType.ANNOUNCEMENT
            ).map { regionalTopic(previousCountry, it) }.toSet()
        } else {
            // Also clean any other known country topics when first syncing after country switch
            SUPPORTED_COUNTRIES
                .filter { it != normalizedCountry }
                .flatMap { other ->
                    listOf(
                        NotificationType.NEW_OFFER,
                        NotificationType.PROMOTION,
                        NotificationType.NEW_FLYER,
                        NotificationType.EXPIRING,
                        NotificationType.COUPON,
                        NotificationType.ANNOUNCEMENT
                    ).map { regionalTopic(other, it) }
                }.toSet()
        }

        val toUnsubscribe = (lastSyncedTopics - desired) + (staleCountryTopics - desired)
        val toSubscribe = desired - lastSyncedTopics

        toUnsubscribe.forEach { topic ->
            runCatching { topicClient.unsubscribe(topic) }
                .onFailure { Log.w(TAG, "Failed unsubscribe from $topic: ${it.message}") }
        }
        toSubscribe.forEach { topic ->
            runCatching { topicClient.subscribe(topic) }
                .onFailure { Log.w(TAG, "Failed subscribe to $topic: ${it.message}") }
        }

        lastSyncedTopics = desired
        lastCountryId = normalizedCountry
        return desired
    }

    suspend fun updateStoreSubscription(
        storeId: String,
        isFollowing: Boolean,
        favStoresEnabled: Boolean
    ) {
        if (storeId.isBlank()) return
        val topic = storeTopic(storeId)
        if (isFollowing && favStoresEnabled) {
            runCatching { topicClient.subscribe(topic) }
                .onSuccess { lastSyncedTopics = lastSyncedTopics + topic }
                .onFailure { Log.w(TAG, "Store subscribe failed ($topic): ${it.message}") }
        } else {
            runCatching { topicClient.unsubscribe(topic) }
                .onSuccess { lastSyncedTopics = lastSyncedTopics - topic }
                .onFailure { Log.w(TAG, "Store unsubscribe failed ($topic): ${it.message}") }
        }
    }
}
