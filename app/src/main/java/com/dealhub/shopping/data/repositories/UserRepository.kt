package com.dealhub.shopping.data.repositories

import com.dealhub.shopping.data.models.BusinessSubmission
import com.dealhub.shopping.data.models.Favourite
import com.dealhub.shopping.data.models.FavouriteType
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.ShoppingList
import com.dealhub.shopping.data.models.ShoppingListItem
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.data.remote.OperationType
import com.dealhub.shopping.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In is required.")

    suspend fun ensureUserProfile(
        preferredLanguage: String = "en",
        preferredCountryId: String = "qa",
        preferredRegionId: String = "qa_doha"
    ): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "ClikDealz Shopper"),
                    "email" to (user.email?.takeIf { it.isNotBlank() } ?: "user@clikdealz.app"),
                    "photoUrl" to user.photoUrl?.toString(),
                    "preferredLanguage" to preferredLanguage,
                    "preferredCountryId" to preferredCountryId,
                    "preferredRegionId" to preferredRegionId,
                    "status" to "ACTIVE",
                    "notifyNewOffers" to true,
                    "notifyPromotions" to true,
                    "notifyFlyers" to true,
                    "notifyFavStores" to true,
                    "notifyExpiring" to true,
                    "notifyCoupons" to true,
                    "notifyAnnouncements" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun updateProfileDetails(displayName: String, phone: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            require(displayName.trim().length in 1..120) { "Display name must be 1–120 characters." }
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!phone.isNullOrBlank()) {
                updates["phone"] = phone.trim().take(40)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        language: String? = null,
        countryId: String? = null,
        regionId: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (language != null) {
                require(language in setOf("en", "ar")) { "Unsupported language." }
                updates["preferredLanguage"] = language
            }
            if (countryId != null) {
                require(countryId.trim().length in 1..64) { "Invalid country." }
                updates["preferredCountryId"] = countryId.trim()
            }
            if (regionId != null) {
                require(regionId.trim().length in 1..64) { "Invalid region." }
                updates["preferredRegionId"] = regionId.trim()
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPreferences(
        newOffers: Boolean,
        promotions: Boolean,
        flyers: Boolean,
        favStores: Boolean,
        expiring: Boolean,
        coupons: Boolean,
        announcements: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "notifyNewOffers" to newOffers,
                    "notifyPromotions" to promotions,
                    "notifyFlyers" to flyers,
                    "notifyFavStores" to favStores,
                    "notifyExpiring" to expiring,
                    "notifyCoupons" to coupons,
                    "notifyAnnouncements" to announcements,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFcmToken(token: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanToken = token.trim().take(400)
        if (cleanToken.isBlank()) return Result.failure(IllegalArgumentException("Blank FCM token"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "fcmToken" to cleanToken,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFavourites(userId: String): Flow<List<Favourite>> =
        db.collection("favourites")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { it.toObjects(Favourite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun toggleFavourite(
        targetId: String,
        targetType: FavouriteType,
        title: String,
        subtitle: String,
        imageUrl: String
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeDocId = "${uid}_${targetType.name}_$targetId".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val docRef = db.collection("favourites").document(safeDocId)
        val safeImg = imageUrl.trim().take(500).takeIf { it.startsWith("https://") || it.startsWith("http://") }.orEmpty()
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "targetId" to targetId.take(128),
                    "targetType" to targetType.name,
                    "title" to title.take(180).ifBlank { "Saved Item" },
                    "subtitle" to subtitle.take(180),
                    "imageUrl" to safeImg,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeShoppingLists(userId: String): Flow<List<ShoppingList>> =
        db.collection("shoppingLists")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ShoppingList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    fun observeShoppingListItems(listId: String, userId: String): Flow<List<ShoppingListItem>> = flow {
        require(listId.isNotBlank() && userId.isNotBlank())
        emitAll(
            db.collection("shoppingLists").document(listId).collection("items")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ShoppingListItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.checked }
                }
        )
    }

    suspend fun createShoppingList(title: String): Result<String> {
        val uid = requireUserId()
        val trimmed = title.trim()
        val docRef = db.collection("shoppingLists").document()
        return try {
            require(trimmed.length in 1..100) { "List title must be 1–100 characters." }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to trimmed,
                    "itemCount" to 0L,
                    "completedCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingList(listId: String): Result<Unit> {
        val path = "shoppingLists/$listId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addShoppingListItem(
        listId: String,
        name: String,
        quantity: String = "1",
        storeName: String = ""
    ): Result<Unit> {
        val uid = requireUserId()
        val listRef = db.collection("shoppingLists").document(listId)
        val itemRef = listRef.collection("items").document()
        return try {
            val trimmed = name.trim()
            require(trimmed.length in 1..120) { "Item name must be 1–120 characters." }
            db.runBatch { batch ->
                batch.set(
                    itemRef,
                    mapOf(
                        "listId" to listId,
                        "userId" to uid,
                        "name" to trimmed,
                        "quantity" to quantity.trim().take(40).ifBlank { "1" },
                        "storeName" to storeName.trim().take(100),
                        "checked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    listRef,
                    mapOf(
                        "itemCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, itemRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleShoppingListItem(listId: String, item: ShoppingListItem): Result<Unit> {
        val listRef = db.collection("shoppingLists").document(listId)
        val itemRef = listRef.collection("items").document(item.id)
        return try {
            requireUserId()
            val newChecked = !item.checked
            db.runBatch { batch ->
                batch.update(
                    itemRef,
                    mapOf(
                        "checked" to newChecked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    listRef,
                    mapOf(
                        "completedCount" to FieldValue.increment(if (newChecked) 1L else -1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, itemRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingListItem(listId: String, item: ShoppingListItem): Result<Unit> {
        val listRef = db.collection("shoppingLists").document(listId)
        val itemRef = listRef.collection("items").document(item.id)
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "itemCount" to FieldValue.increment(-1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (item.checked) updates["completedCount"] = FieldValue.increment(-1L)
            db.runBatch { batch ->
                batch.delete(itemRef)
                batch.update(listRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, itemRef.path)
            Result.failure(e)
        }
    }

    fun observeUserNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeBroadcastNotifications(): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereEqualTo("broadcast", true)
            .snapshots()
            .map { it.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            db.document(path).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitBusinessProposal(
        submissionType: String,
        title: String,
        countryId: String,
        notes: String
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("businessSubmissions").document()
        return try {
            require(submissionType in setOf("STORE", "OFFER", "FLYER")) { "Invalid submission type." }
            require(title.trim().length in 2..180) { "Title must be 2–180 characters." }
            require(countryId.trim().length in 1..64) { "Invalid country." }
            docRef.set(
                mapOf(
                    "submittedBy" to uid,
                    "submissionType" to submissionType,
                    "title" to title.trim(),
                    "countryId" to countryId.trim(),
                    "notes" to notes.trim().take(1000),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
