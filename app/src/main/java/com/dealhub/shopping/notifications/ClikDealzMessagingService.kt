package com.dealhub.shopping.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.dealhub.shopping.data.local.AppPreferencesStore
import com.dealhub.shopping.data.models.NotificationType
import com.dealhub.shopping.navigation.Routes
import com.dealhub.shopping.utils.AppLanguage
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await

class ClikDealzMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed FCM token")
        serviceScope.launch {
            val prefsStore = AppPreferencesStore(applicationContext)
            prefsStore.setPendingFcmToken(token)
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@launch
            try {
                val dbId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                db.collection("users").document(uid)
                    .update(mapOf("fcmToken" to token, "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
                prefsStore.setPendingFcmToken(null)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to sync FCM token: ${e.message}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val type = NotificationType.fromRaw(data["type"])
        val storeId = data["storeId"]

        val prefs = runCatching {
            runBlocking { AppPreferencesStore(applicationContext).currentPreferences() }
        }.getOrNull()

        if (prefs != null && !NotificationTopicManager.shouldDeliverNotification(
                type = type,
                storeId = storeId,
                prefs = prefs.notificationPrefs,
                favouriteStoreIds = prefs.favouriteStoreIds
            )
        ) {
            Log.d(TAG, "Suppressed push notification for disabled category=$type")
            return
        }

        val isArabic = prefs?.language == AppLanguage.AR
        val title = when {
            isArabic && !data["titleAr"].isNullOrBlank() -> data["titleAr"]!!
            !isArabic && !data["titleEn"].isNullOrBlank() -> data["titleEn"]!!
            else -> message.notification?.title ?: data["title"] ?: getString(R.string.app_name)
        }
        val body = when {
            isArabic && !data["bodyAr"].isNullOrBlank() -> data["bodyAr"]!!
            !isArabic && !data["bodyEn"].isNullOrBlank() -> data["bodyEn"]!!
            else -> message.notification?.body ?: data["body"]
        } ?: return

        val resolvedRoute = resolveTargetRoute(data, type)
        showNotification(
            title = title,
            body = body,
            type = type,
            targetRoute = resolvedRoute,
            notificationId = data["notificationId"]
        )
    }

    private fun showNotification(
        title: String,
        body: String,
        type: NotificationType,
        targetRoute: String,
        notificationId: String?
    ) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureNotificationChannels(manager)
        val channelId = channelIdForType(type)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_ROUTE, targetRoute)
            if (!notificationId.isNullOrBlank()) {
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            }
        }
        val requestCode = targetRoute.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    companion object {
        private const val TAG = "ClikDealzFCM"
        const val EXTRA_TARGET_ROUTE = "clikdealz_target_route"
        const val EXTRA_NOTIFICATION_ID = "clikdealz_notification_id"

        const val CHANNEL_OFFERS = "clikdealz_offers"
        const val CHANNEL_FLYERS = "clikdealz_flyers"
        const val CHANNEL_COUPONS = "clikdealz_coupons"
        const val CHANNEL_FAV_STORES = "clikdealz_fav_stores"
        const val CHANNEL_PROMOTIONS = "clikdealz_promotions"

        fun channelIdForType(type: NotificationType): String = when (type) {
            NotificationType.NEW_OFFER, NotificationType.EXPIRING -> CHANNEL_OFFERS
            NotificationType.NEW_FLYER -> CHANNEL_FLYERS
            NotificationType.COUPON -> CHANNEL_COUPONS
            NotificationType.FAV_STORE -> CHANNEL_FAV_STORES
            NotificationType.PROMOTION, NotificationType.ANNOUNCEMENT -> CHANNEL_PROMOTIONS
        }

        fun ensureNotificationChannels(manager: NotificationManager) {
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_OFFERS,
                    "New Offers & Expiring Deals",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Price drops, daily deals, and expiring offers." },
                NotificationChannel(
                    CHANNEL_FLYERS,
                    "New Digital Flyers",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Weekly supermarket and retail catalogs." },
                NotificationChannel(
                    CHANNEL_COUPONS,
                    "Coupons & Promo Codes",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Exclusive voucher codes and limited-time promo drops." },
                NotificationChannel(
                    CHANNEL_FAV_STORES,
                    "Favourite Stores",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Updates from stores you follow." },
                NotificationChannel(
                    CHANNEL_PROMOTIONS,
                    "Promotions & Announcements",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = "Seasonal sales and platform updates." }
            )
            manager.createNotificationChannels(channels)
        }

        fun resolveTargetRoute(data: Map<String, String>, type: NotificationType): String {
            val explicit = data["targetRoute"]?.trim().orEmpty()
            if (explicit.isNotBlank()) return explicit
            val offerId = data["offerId"]?.trim().orEmpty()
            if (offerId.isNotBlank()) return Routes.offerDetail(offerId)
            val flyerId = data["flyerId"]?.trim().orEmpty()
            if (flyerId.isNotBlank()) return Routes.flyerViewer(flyerId)
            val storeId = data["storeId"]?.trim().orEmpty()
            if (storeId.isNotBlank()) return Routes.storeDetail(storeId)
            return when (type) {
                NotificationType.NEW_OFFER, NotificationType.EXPIRING, NotificationType.PROMOTION -> Routes.OFFERS
                NotificationType.NEW_FLYER -> Routes.FLYERS
                NotificationType.COUPON -> Routes.COUPONS
                NotificationType.FAV_STORE -> Routes.STORES
                NotificationType.ANNOUNCEMENT -> Routes.NOTIFICATIONS
            }
        }
    }
}
