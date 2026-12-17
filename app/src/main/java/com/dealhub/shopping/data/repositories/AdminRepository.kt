package com.dealhub.shopping.data.repositories

import android.net.Uri
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AdminUser
import com.dealhub.shopping.data.models.AnalyticsMetric
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.AuditLog
import com.dealhub.shopping.data.models.BusinessSubmission
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.HomepageBanner
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Product
import com.dealhub.shopping.data.models.Region
import com.dealhub.shopping.data.models.RoleDefinition
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.StoreBranch
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.data.remote.OperationType
import com.dealhub.shopping.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    companion object {
        const val BOOTSTRAP_SUPER_ADMIN_EMAIL = "rizwanaqlife@gmail.com"
    }

    fun currentAdminUid(): String = auth.currentUser?.uid.orEmpty()
    fun currentAdminEmail(): String = auth.currentUser?.email.orEmpty()
    fun currentAdminDisplayName(): String = auth.currentUser?.displayName.orEmpty()

    private fun requireActorUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authentication required.")

    private fun safeHttpUrlOrEmpty(raw: String): String {
        val trimmed = raw.trim().take(500)
        if (trimmed.isEmpty()) return ""
        require(trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            "URL must start with https:// or http://"
        }
        return trimmed
    }

    fun isBootstrapSuperAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(BOOTSTRAP_SUPER_ADMIN_EMAIL, ignoreCase = true)
    }

    fun observeMyAdminRecord(uid: String): Flow<AdminUser?> =
        db.collection("adminUsers").document(uid)
            .snapshots()
            .map { it.toObject(AdminUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun claimBootstrapSuperAdmin(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!isBootstrapSuperAdminEmail()) {
            return Result.failure(SecurityException("Only verified Super Admin email can claim initial admin access."))
        }
        val path = "adminUsers/${user.uid}"
        return try {
            val doc = db.document(path)
            if (!doc.get().await().exists()) {
                doc.set(
                    mapOf(
                        "uid" to user.uid,
                        "email" to (user.email ?: BOOTSTRAP_SUPER_ADMIN_EMAIL),
                        "displayName" to (user.displayName ?: "Super Admin"),
                        "role" to AdminRole.SUPER_ADMIN.name,
                        "active" to true,
                        "assignedCountries" to listOf("qa", "bh", "kw", "om", "sa", "ae", "eg"),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logAudit("CLAIM_SUPER_ADMIN", "adminUsers", user.uid, "Initial Super Admin claimed")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsers(): Flow<List<UserProfile>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("users")
        } else {
            db.collection("users").whereEqualTo("userId", uid)
        }
        return query.snapshots().map {
            it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllAdminUsers(): Flow<List<AdminUser>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("adminUsers")
        } else {
            db.collection("adminUsers").whereEqualTo("uid", uid)
        }
        return query.snapshots().map {
            it.toObjects(AdminUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllOffers(): Flow<List<Offer>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("offers")
        } else {
            db.collection("offers").whereEqualTo("published", true)
        }
        return query.snapshots().map {
            it.toObjects(Offer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllFlyers(): Flow<List<Flyer>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("flyers")
        } else {
            db.collection("flyers")
                .whereEqualTo("approved", true)
                .whereEqualTo("published", true)
        }
        return query.snapshots().map {
            it.toObjects(Flyer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllCoupons(): Flow<List<Coupon>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("coupons")
        } else {
            db.collection("coupons")
                .whereEqualTo("approved", true)
                .whereEqualTo("published", true)
        }
        return query.snapshots().map {
            it.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllSubmissions(): Flow<List<BusinessSubmission>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("businessSubmissions")
        } else {
            db.collection("businessSubmissions").whereEqualTo("submittedBy", uid)
        }
        return query.snapshots().map {
            it.toObjects(BusinessSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllStores(): Flow<List<Store>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("stores")
        } else {
            db.collection("stores").whereEqualTo("active", true)
        }
        return query.snapshots().map {
            it.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllStoreBranches(): Flow<List<StoreBranch>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("storeBranches")
        } else {
            db.collection("storeBranches").whereEqualTo("active", true)
        }
        return query.snapshots().map {
            it.toObjects(StoreBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllProducts(): Flow<List<Product>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("products")
        } else {
            db.collection("products").whereEqualTo("active", true)
        }
        return query.snapshots().map {
            it.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeAllBanners(): Flow<List<HomepageBanner>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("homepageBanners")
        } else {
            db.collection("homepageBanners").whereEqualTo("active", true)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(HomepageBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.sortOrder }
        }
    }

    fun observeAllCategories(): Flow<List<Category>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("categories")
        } else {
            db.collection("categories").whereEqualTo("active", true)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.sortOrder }
        }
    }

    fun observeAllCountries(): Flow<List<Country>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("countries")
        } else {
            db.collection("countries").whereEqualTo("active", true)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(Country::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.sortOrder }
        }
    }

    fun observeAllRegions(): Flow<List<Region>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("regions")
        } else {
            db.collection("regions").whereEqualTo("active", true)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(Region::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedWith(compareBy({ it.countryId }, { it.sortOrder }))
        }
    }

    fun observeAllRoles(): Flow<List<RoleDefinition>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("roles")
        } else {
            db.collection("roles").whereEqualTo("active", true)
        }
        return query.snapshots().map {
            it.toObjects(RoleDefinition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
    }

    fun observeBroadcastNotifications(): Flow<List<NotificationItem>> {
        if (auth.currentUser == null) return flowOf(emptyList())
        return db.collection("notifications")
            .whereEqualTo("broadcast", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> {
        val uid = auth.currentUser?.uid ?: return flowOf(emptyList())
        val query = if (isBootstrapSuperAdminEmail()) {
            db.collection("auditLogs")
        } else {
            db.collection("auditLogs").whereEqualTo("actorId", uid)
        }
        return query.snapshots().map { snap ->
            snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    fun observeAnalytics(): Flow<List<AnalyticsMetric>> {
        if (!isBootstrapSuperAdminEmail()) return flowOf(emptyList())
        return db.collection("analytics")
            .whereEqualTo("active", true)
            .snapshots()
            .map { it.toObjects(AnalyticsMetric::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
    }

    suspend fun logAudit(action: String, entityType: String, entityId: String, summary: String) {
        val user = auth.currentUser ?: return
        runCatching {
            db.collection("auditLogs").document().set(
                mapOf(
                    "actorId" to user.uid,
                    "actorEmail" to (user.email ?: "admin@clikdealz.app"),
                    "action" to action.take(80),
                    "entityType" to entityType.take(60),
                    "entityId" to entityId.take(128),
                    "summary" to summary.take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateUserStatus(userId: String, status: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireActorUid()
            db.document(path).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAudit("USER_STATUS_$status", "users", userId, "Updated user status to $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignAdminRole(
        uid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        active: Boolean,
        assignedCountries: List<String> = listOf("qa")
    ): Result<Unit> {
        val path = "adminUsers/$uid"
        return try {
            requireActorUid()
            val cleanCountries = assignedCountries.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
                .ifEmpty { listOf("qa") }
            val docRef = db.document(path)
            if (docRef.get().await().exists()) {
                docRef.update(
                    mapOf(
                        "role" to role.name,
                        "active" to active,
                        "displayName" to displayName.take(120),
                        "assignedCountries" to cleanCountries,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "uid" to uid,
                        "email" to email,
                        "displayName" to displayName.take(120),
                        "role" to role.name,
                        "active" to active,
                        "assignedCountries" to cleanCountries,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit("ASSIGN_ROLE", "adminUsers", uid, "Assigned role ${role.name} (active=$active, countries=${cleanCountries.joinToString()})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreBranch(branch: StoreBranch): Result<Unit> {
        val docRef = if (branch.id.isBlank()) db.collection("storeBranches").document() else db.collection("storeBranches").document(branch.id)
        return try {
            requireActorUid()
            val isNew = branch.id.isBlank()
            docRef.set(
                mapOf(
                    "storeId" to branch.storeId,
                    "countryId" to branch.countryId,
                    "regionId" to branch.regionId,
                    "nameEn" to branch.nameEn.trim(),
                    "nameAr" to branch.nameAr.trim().ifBlank { branch.nameEn.trim() },
                    "addressEn" to branch.addressEn.trim(),
                    "addressAr" to branch.addressAr.trim().ifBlank { branch.addressEn.trim() },
                    "phone" to branch.phone.trim(),
                    "openingHours" to branch.openingHours.trim(),
                    "latitude" to branch.latitude,
                    "longitude" to branch.longitude,
                    "active" to branch.active
                )
            ).await()
            logAudit(if (isNew) "CREATE_BRANCH" else "UPDATE_BRANCH", "storeBranches", docRef.id, "Saved branch ${branch.nameEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveStore(store: Store): Result<Unit> {
        val docRef = if (store.id.isBlank()) db.collection("stores").document() else db.collection("stores").document(store.id)
        return try {
            requireActorUid()
            val isNew = store.id.isBlank()
            if (isNew) {
                docRef.set(
                    mapOf(
                        "nameEn" to store.nameEn.trim(),
                        "nameAr" to store.nameAr.trim().ifBlank { store.nameEn.trim() },
                        "descriptionEn" to store.descriptionEn.trim(),
                        "descriptionAr" to store.descriptionAr.trim(),
                        "logoUrl" to store.logoUrl.trim(),
                        "countryId" to store.countryId,
                        "regionIds" to store.regionIds,
                        "addressEn" to store.addressEn.trim(),
                        "addressAr" to store.addressAr.trim(),
                        "phone" to store.phone.trim(),
                        "website" to store.website.trim(),
                        "openingHours" to store.openingHours.trim(),
                        "popular" to store.popular,
                        "active" to store.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "nameEn" to store.nameEn.trim(),
                        "nameAr" to store.nameAr.trim().ifBlank { store.nameEn.trim() },
                        "descriptionEn" to store.descriptionEn.trim(),
                        "descriptionAr" to store.descriptionAr.trim(),
                        "logoUrl" to store.logoUrl.trim(),
                        "countryId" to store.countryId,
                        "regionIds" to store.regionIds,
                        "addressEn" to store.addressEn.trim(),
                        "addressAr" to store.addressAr.trim(),
                        "phone" to store.phone.trim(),
                        "website" to store.website.trim(),
                        "openingHours" to store.openingHours.trim(),
                        "popular" to store.popular,
                        "active" to store.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAudit(if (isNew) "CREATE_STORE" else "UPDATE_STORE", "stores", docRef.id, "Saved store ${store.nameEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collection: String, docId: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireActorUid()
            db.document(path).delete().await()
            logAudit("DELETE", collection, docId, "Deleted $path")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product): Result<Unit> {
        val docRef = if (product.id.isBlank()) db.collection("products").document() else db.collection("products").document(product.id)
        return try {
            requireActorUid()
            val isNew = product.id.isBlank()
            val common = mapOf(
                "nameEn" to product.nameEn.trim(),
                "nameAr" to product.nameAr.trim().ifBlank { product.nameEn.trim() },
                "descriptionEn" to product.descriptionEn.trim(),
                "descriptionAr" to product.descriptionAr.trim(),
                "brandName" to product.brandName.trim(),
                "categoryId" to product.categoryId,
                "subcategory" to product.subcategory.trim(),
                "storeId" to product.storeId,
                "countryId" to product.countryId,
                "imageUrls" to product.imageUrls,
                "basePrice" to product.basePrice,
                "currency" to product.currency,
                "trending" to product.trending,
                "active" to product.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(common + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(common).await()
            }
            logAudit(if (isNew) "CREATE_PRODUCT" else "UPDATE_PRODUCT", "products", docRef.id, "Saved product ${product.nameEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun importProductsCsv(csvText: String, defaultCountryId: String, defaultCurrency: String): Result<Int> {
        return try {
            requireActorUid()
            val lines = csvText.lines().map { it.trim() }.filter { it.isNotBlank() }
            var imported = 0
            lines.drop(1).forEach { line ->
                val cols = line.split(",").map { it.trim() }
                if (cols.size >= 4) {
                    val p = Product(
                        nameEn = cols[0],
                        nameAr = cols.getOrElse(1) { cols[0] },
                        brandName = cols.getOrElse(2) { "" },
                        basePrice = cols.getOrElse(3) { "0" }.toDoubleOrNull() ?: 0.0,
                        categoryId = cols.getOrElse(4) { "grocery" }.ifBlank { "grocery" },
                        storeId = cols.getOrElse(5) { "store_lulu_qa" }.ifBlank { "store_lulu_qa" },
                        countryId = defaultCountryId,
                        currency = defaultCurrency
                    )
                    if (saveProduct(p).isSuccess) imported++
                }
            }
            logAudit("BULK_CSV_IMPORT", "products", "csv_batch", "Imported $imported products via CSV")
            Result.success(imported)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveOffer(offer: Offer): Result<Unit> {
        val docRef = if (offer.id.isBlank()) db.collection("offers").document() else db.collection("offers").document(offer.id)
        return try {
            requireActorUid()
            require(offer.titleEn.trim().length in 2..180) { "English title must be 2–180 characters." }
            require(offer.originalPrice >= 0.0 && offer.discountedPrice >= 0.0) { "Prices cannot be negative." }
            require(offer.originalPrice == 0.0 || offer.discountedPrice <= offer.originalPrice) {
                "Discounted price cannot exceed original price."
            }
            val safeExternalUrl = safeHttpUrlOrEmpty(offer.externalUrl)
            val safeImages = offer.imageUrls.mapNotNull { url ->
                val cleaned = safeHttpUrlOrEmpty(url)
                cleaned.takeIf { it.isNotEmpty() }
            }.take(10)
            val isNew = offer.id.isBlank()
            val payload = mapOf(
                "productId" to offer.productId.take(128),
                "titleEn" to offer.titleEn.trim(),
                "titleAr" to offer.titleAr.trim().ifBlank { offer.titleEn.trim() }.take(180),
                "descriptionEn" to offer.descriptionEn.trim().take(2000),
                "descriptionAr" to offer.descriptionAr.trim().take(2000),
                "brandName" to offer.brandName.trim().take(80),
                "categoryId" to offer.categoryId.take(64),
                "subcategory" to offer.subcategory.take(80),
                "storeId" to offer.storeId.take(128),
                "storeNameEn" to offer.storeNameEn.take(120),
                "storeNameAr" to offer.storeNameAr.take(120),
                "countryId" to offer.countryId.take(64),
                "regionIds" to offer.regionIds.take(30),
                "imageUrls" to safeImages,
                "originalPrice" to offer.originalPrice,
                "discountedPrice" to offer.discountedPrice,
                "discountPercent" to offer.discountPercent.coerceIn(0L, 99L),
                "currency" to offer.currency.take(10),
                "externalUrl" to safeExternalUrl,
                "featured" to offer.featured,
                "trending" to offer.trending,
                "published" to offer.published,
                "status" to offer.status,
                "startAtMillis" to offer.startAtMillis,
                "expiresAtMillis" to offer.expiresAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(payload).await()
            }
            logAudit(if (isNew) "CREATE_OFFER" else "UPDATE_OFFER", "offers", docRef.id, "Saved offer ${offer.titleEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setOfferStatus(offerId: String, status: String, published: Boolean): Result<Unit> {
        val path = "offers/$offerId"
        return try {
            requireActorUid()
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("OFFER_STATUS_$status", "offers", offerId, "Set offer status=$status published=$published")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setFlyerStatus(flyerId: String, approved: Boolean, published: Boolean, status: String): Result<Unit> {
        val path = "flyers/$flyerId"
        return try {
            requireActorUid()
            db.document(path).update(
                mapOf(
                    "approved" to approved,
                    "published" to published,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("FLYER_STATUS_$status", "flyers", flyerId, "Set flyer approved=$approved published=$published")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFlyer(flyer: Flyer): Result<Unit> {
        val docRef = if (flyer.id.isBlank()) db.collection("flyers").document() else db.collection("flyers").document(flyer.id)
        return try {
            requireActorUid()
            val payload = mapOf(
                "titleEn" to flyer.titleEn.trim(),
                "titleAr" to flyer.titleAr.trim().ifBlank { flyer.titleEn.trim() },
                "storeId" to flyer.storeId,
                "storeNameEn" to flyer.storeNameEn,
                "storeNameAr" to flyer.storeNameAr,
                "countryId" to flyer.countryId,
                "regionIds" to flyer.regionIds,
                "coverImageUrl" to flyer.coverImageUrl,
                "pdfUrl" to flyer.pdfUrl,
                "pageImageUrls" to flyer.pageImageUrls,
                "pageCount" to flyer.pageCount.coerceAtLeast(1L),
                "approved" to flyer.approved,
                "published" to flyer.published,
                "status" to flyer.status,
                "validUntilMillis" to flyer.validUntilMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (flyer.id.isBlank()) {
                docRef.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(payload).await()
            }
            logAudit("SAVE_FLYER", "flyers", docRef.id, "Saved flyer ${flyer.titleEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon): Result<Unit> {
        val docRef = if (coupon.id.isBlank()) db.collection("coupons").document() else db.collection("coupons").document(coupon.id)
        return try {
            requireActorUid()
            val payload = mapOf(
                "titleEn" to coupon.titleEn.trim(),
                "titleAr" to coupon.titleAr.trim().ifBlank { coupon.titleEn.trim() },
                "code" to coupon.code.trim().uppercase(),
                "discountLabelEn" to coupon.discountLabelEn.trim(),
                "discountLabelAr" to coupon.discountLabelAr.trim(),
                "storeId" to coupon.storeId,
                "storeNameEn" to coupon.storeNameEn,
                "storeNameAr" to coupon.storeNameAr,
                "countryId" to coupon.countryId,
                "termsEn" to coupon.termsEn,
                "termsAr" to coupon.termsAr,
                "instructionsEn" to coupon.instructionsEn,
                "instructionsAr" to coupon.instructionsAr,
                "approved" to coupon.approved,
                "published" to coupon.published,
                "expiresAtMillis" to coupon.expiresAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coupon.id.isBlank()) {
                docRef.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(payload).await()
            }
            logAudit("SAVE_COUPON", "coupons", docRef.id, "Saved coupon ${coupon.code}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setCouponStatus(couponId: String, approved: Boolean, published: Boolean): Result<Unit> {
        val path = "coupons/$couponId"
        return try {
            requireActorUid()
            db.document(path).update(
                mapOf(
                    "approved" to approved,
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("COUPON_STATUS", "coupons", couponId, "Set coupon approved=$approved published=$published")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(category: Category): Result<Unit> {
        val docRef = if (category.id.isBlank()) db.collection("categories").document() else db.collection("categories").document(category.id)
        return try {
            requireActorUid()
            docRef.set(
                mapOf(
                    "nameEn" to category.nameEn.trim(),
                    "nameAr" to category.nameAr.trim().ifBlank { category.nameEn.trim() },
                    "iconKey" to category.iconKey,
                    "colorHex" to category.colorHex,
                    "subcategoriesEn" to category.subcategoriesEn,
                    "subcategoriesAr" to category.subcategoriesAr,
                    "active" to category.active,
                    "sortOrder" to category.sortOrder
                )
            ).await()
            logAudit("SAVE_CATEGORY", "categories", docRef.id, "Saved category ${category.nameEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCountry(country: Country): Result<Unit> {
        val docRef = if (country.id.isBlank()) db.collection("countries").document() else db.collection("countries").document(country.id)
        return try {
            requireActorUid()
            docRef.set(
                mapOf(
                    "code" to country.code.trim().uppercase(),
                    "nameEn" to country.nameEn.trim(),
                    "nameAr" to country.nameAr.trim().ifBlank { country.nameEn.trim() },
                    "currencyCode" to country.currencyCode.trim().uppercase(),
                    "currencySymbolAr" to country.currencySymbolAr.trim(),
                    "flagEmoji" to country.flagEmoji,
                    "active" to country.active,
                    "sortOrder" to country.sortOrder
                )
            ).await()
            logAudit("SAVE_COUNTRY", "countries", docRef.id, "Saved country ${country.nameEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveRegion(region: Region): Result<Unit> {
        val docRef = if (region.id.isBlank()) db.collection("regions").document() else db.collection("regions").document(region.id)
        return try {
            requireActorUid()
            val isNew = region.id.isBlank()
            docRef.set(
                mapOf(
                    "countryId" to region.countryId.trim().lowercase(),
                    "nameEn" to region.nameEn.trim(),
                    "nameAr" to region.nameAr.trim().ifBlank { region.nameEn.trim() },
                    "active" to region.active,
                    "sortOrder" to region.sortOrder
                )
            ).await()
            logAudit(if (isNew) "CREATE_REGION" else "UPDATE_REGION", "regions", docRef.id, "Saved region ${region.nameEn} (${region.countryId})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveBanner(banner: HomepageBanner): Result<Unit> {
        val docRef = if (banner.id.isBlank()) db.collection("homepageBanners").document() else db.collection("homepageBanners").document(banner.id)
        return try {
            requireActorUid()
            docRef.set(
                mapOf(
                    "titleEn" to banner.titleEn.trim(),
                    "titleAr" to banner.titleAr.trim(),
                    "subtitleEn" to banner.subtitleEn.trim(),
                    "subtitleAr" to banner.subtitleAr.trim(),
                    "imageUrl" to banner.imageUrl,
                    "countryId" to banner.countryId,
                    "targetType" to banner.targetType,
                    "targetId" to banner.targetId,
                    "accentColorHex" to banner.accentColorHex,
                    "active" to banner.active,
                    "sortOrder" to banner.sortOrder
                )
            ).await()
            logAudit("SAVE_BANNER", "homepageBanners", docRef.id, "Saved banner ${banner.titleEn}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAppSettings(settings: AppSettings): Result<Unit> {
        val docRef = db.collection("appSettings").document("global")
        return try {
            requireActorUid()
            docRef.set(
                mapOf(
                    "appName" to settings.appName.trim().ifBlank { "ClikDealz" },
                    "defaultCountryId" to settings.defaultCountryId,
                    "defaultCurrency" to settings.defaultCurrency,
                    "defaultLanguage" to settings.defaultLanguage,
                    "maintenanceMode" to settings.maintenanceMode,
                    "announcementEn" to settings.announcementEn,
                    "announcementAr" to settings.announcementAr,
                    "faqTextEn" to settings.faqTextEn,
                    "faqTextAr" to settings.faqTextAr,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("UPDATE_SETTINGS", "appSettings", "global", "Updated app settings (maintenance=${settings.maintenanceMode})")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendBroadcastNotification(
        type: String,
        titleEn: String,
        titleAr: String,
        bodyEn: String,
        bodyAr: String,
        targetRoute: String = ""
    ): Result<Unit> {
        val docRef = db.collection("notifications").document()
        return try {
            val uid = requireActorUid()
            val resolvedRoute = targetRoute.trim().ifBlank {
                when (type.uppercase()) {
                    "NEW_FLYER" -> "flyers"
                    "COUPON" -> "coupons"
                    "FAV_STORE" -> "stores"
                    "ANNOUNCEMENT" -> "notifications"
                    else -> "offers"
                }
            }.take(128)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "broadcast" to true,
                    "type" to type,
                    "titleEn" to titleEn.trim(),
                    "titleAr" to titleAr.trim().ifBlank { titleEn.trim() },
                    "bodyEn" to bodyEn.trim(),
                    "bodyAr" to bodyAr.trim().ifBlank { bodyEn.trim() },
                    "targetRoute" to resolvedRoute,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("BROADCAST_NOTIFICATION", "notifications", docRef.id, "Broadcast $type: $titleEn")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubmission(submissionId: String, status: String): Result<Unit> {
        val path = "businessSubmissions/$submissionId"
        return try {
            requireActorUid()
            db.document(path).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            logAudit("SUBMISSION_$status", "businessSubmissions", submissionId, "Marked submission $status")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun uploadFileToStorage(
        folder: String,
        fileName: String,
        uri: Uri,
        contentType: String? = null
    ): Result<String> {
        return try {
            val uid = requireActorUid()
            val cleanFolder = folder.trim().trim('/')
            require(!cleanFolder.contains("..")) { "Invalid storage folder." }
            val allowedFolders = setOf(
                "products/items",
                "products/offers",
                "stores/logos",
                "banners/hero",
                "flyers/covers",
                "flyers/pdfs",
                "avatars/$uid"
            )
            require(cleanFolder in allowedFolders) { "Unauthorized storage upload path." }

            val safeFileName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").take(80)
                .ifBlank { "upload.bin" }
            val inferredType = (contentType
                ?: if (safeFileName.endsWith(".pdf", ignoreCase = true)) "application/pdf"
                else if (safeFileName.endsWith(".png", ignoreCase = true)) "image/png"
                else if (safeFileName.endsWith(".webp", ignoreCase = true)) "image/webp"
                else "image/jpeg").lowercase()
            val allowedMimeTypes = setOf(
                "application/pdf", "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif"
            )
            require(inferredType in allowedMimeTypes) { "Unsupported media type: $inferredType" }

            val metadata = StorageMetadata.Builder()
                .setContentType(inferredType)
                .build()
            val ref = storage.reference.child("$cleanFolder/${System.currentTimeMillis()}_$safeFileName")
            ref.putFile(uri, metadata).await()
            val url = ref.downloadUrl.await().toString()
            logAudit("UPLOAD_STORAGE", "storage", ref.path, "Uploaded $safeFileName ($inferredType)")
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun seedInitialQatarCatalog(): Result<Unit> {
        return try {
            requireActorUid()
            val now = System.currentTimeMillis()
            val day = 86_400_000L

            // 1. Roles
            val roles = listOf(
                RoleDefinition("SUPER_ADMIN", "SUPER_ADMIN", "Super Admin", "مدير عام", listOf("ALL"), true),
                RoleDefinition("ADMIN", "ADMIN", "Admin", "مدير", listOf("USERS", "STORES", "OFFERS", "FLYERS", "COUPONS", "REPORTS"), true),
                RoleDefinition("CONTENT_MANAGER", "CONTENT_MANAGER", "Content Manager", "مدير المحتوى", listOf("OFFERS", "PRODUCTS", "FLYERS", "BANNERS"), true),
                RoleDefinition("COUNTRY_MANAGER", "COUNTRY_MANAGER", "Country Manager", "مدير الدولة", listOf("COUNTRIES", "REGIONS", "STORES", "OFFERS"), true),
                RoleDefinition("MODERATOR", "MODERATOR", "Moderator", "مراجع", listOf("APPROVE_OFFERS", "APPROVE_FLYERS", "SUBMISSIONS"), true),
                RoleDefinition("CUSTOMER", "CUSTOMER", "Customer", "عميل", listOf("BROWSE", "FAVOURITES", "SHOPPING_LISTS"), true)
            )
            roles.forEach { r ->
                db.collection("roles").document(r.id).set(
                    mapOf("code" to r.code, "nameEn" to r.nameEn, "nameAr" to r.nameAr, "permissions" to r.permissions, "active" to true)
                ).await()
            }

            // 2. Countries (Qatar primary + GCC + Egypt)
            val countries = listOf(
                Country("qa", "QA", "Qatar", "قطر", "QAR", "ر.ق", "🇶🇦", true, 1L),
                Country("sa", "SA", "Saudi Arabia", "السعودية", "SAR", "ر.س", "🇸🇦", true, 2L),
                Country("ae", "AE", "UAE", "الإمارات", "AED", "د.إ", "🇦🇪", true, 3L),
                Country("kw", "KW", "Kuwait", "الكويت", "KWD", "د.ك", "🇰🇼", true, 4L),
                Country("bh", "BH", "Bahrain", "البحرين", "BHD", "د.ب", "🇧🇭", true, 5L),
                Country("om", "OM", "Oman", "عمان", "OMR", "ر.ع", "🇴🇲", true, 6L),
                Country("eg", "EG", "Egypt", "مصر", "EGP", "ج.م", "🇪🇬", true, 7L)
            )
            countries.forEach { c ->
                db.collection("countries").document(c.id).set(
                    mapOf(
                        "code" to c.code, "nameEn" to c.nameEn, "nameAr" to c.nameAr,
                        "currencyCode" to c.currencyCode, "currencySymbolAr" to c.currencySymbolAr,
                        "flagEmoji" to c.flagEmoji, "active" to true, "sortOrder" to c.sortOrder
                    )
                ).await()
            }

            // 3. Regions (All 8 Qatar municipalities + primary hubs for other countries)
            val regions = listOf(
                Region("qa_doha", "qa", "Doha", "الدوحة", true, 1L),
                Region("qa_al_rayyan", "qa", "Al Rayyan", "الريان", true, 2L),
                Region("qa_al_wakrah", "qa", "Al Wakrah", "الوكرة", true, 3L),
                Region("qa_al_khor", "qa", "Al Khor", "الخور", true, 4L),
                Region("qa_al_shamal", "qa", "Al Shamal", "الشمال", true, 5L),
                Region("qa_al_shahaniya", "qa", "Al Shahaniya", "الشحانية", true, 6L),
                Region("qa_umm_salal", "qa", "Umm Salal", "أم صلال", true, 7L),
                Region("qa_al_daayen", "qa", "Al Daayen", "الضعاين", true, 8L),
                Region("sa_riyadh", "sa", "Riyadh", "الرياض", true, 1L),
                Region("sa_jeddah", "sa", "Jeddah", "جدة", true, 2L),
                Region("ae_dubai", "ae", "Dubai", "دبي", true, 1L),
                Region("ae_abudhabi", "ae", "Abu Dhabi", "أبوظبي", true, 2L),
                Region("kw_city", "kw", "Kuwait City", "مدينة الكويت", true, 1L),
                Region("bh_manama", "bh", "Manama", "المنامة", true, 1L),
                Region("om_muscat", "om", "Muscat", "مسقط", true, 1L),
                Region("eg_cairo", "eg", "Cairo", "القاهرة", true, 1L)
            )
            regions.forEach { r ->
                db.collection("regions").document(r.id).set(
                    mapOf("countryId" to r.countryId, "nameEn" to r.nameEn, "nameAr" to r.nameAr, "active" to true, "sortOrder" to r.sortOrder)
                ).await()
            }

            // 4. All 12 Categories with subcategories
            val categories = listOf(
                Category("electronics", "Electronics", "الإلكترونيات", "devices", "#0D2149", listOf("TVs & Audio", "Smartphones", "Laptops", "Home Appliances"), listOf("تلفزيونات وصوتيات", "هواتف ذكية", "لابتوب", "أجهزة منزلية"), true, 1L),
                Category("grocery", "Grocery", "البقالة والسوبرماركت", "shopping_basket", "#008B8B", listOf("Fresh Produce", "Pantry & Rice", "Dairy & Eggs", "Cleaning"), listOf("خضار وفواكه", "أرز ومواد غذائية", "ألبان وبيض", "منظفات"), true, 2L),
                Category("food_beverages", "Food and Beverages", "الأطعمة والمشروبات", "restaurant", "#E85D04", listOf("Coffee & Tea", "Dates & Sweets", "Juices", "Dining Deals"), listOf("قهوة وشاي", "تمور وحلويات", "عصائر", "عروض المطاعم"), true, 3L),
                Category("fashion", "Fashion", "الأزياء", "checkroom", "#7C3AED", listOf("Men's Wear", "Women's Wear", "Footwear", "Watches"), listOf("ملابس رجالية", "ملابس نسائية", "أحذية", "ساعات"), true, 4L),
                Category("home_living", "Home and Living", "المنزل والمعيشة", "weekend", "#0F766E", listOf("Furniture", "Cookware", "Bedding", "Lighting"), listOf("أثاث", "أواني طبخ", "مفروشات", "إضاءة"), true, 5L),
                Category("beauty", "Beauty and Personal Care", "الجمال والعناية الشخصية", "face", "#DB2777", listOf("Fragrances", "Skincare", "Hair Care", "Makeup"), listOf("عطور", "العناية بالبشرة", "العناية بالشعر", "مكياج"), true, 6L),
                Category("health", "Health", "الصحة", "medical_services", "#059669", listOf("Vitamins", "Pharmacy", "Wellness", "Medical Devices"), listOf("فيتامينات", "صيدلية", "عناية صحية", "أجهزة طبية"), true, 7L),
                Category("sports", "Sports and Fitness", "الرياضة واللياقة", "fitness_center", "#2563EB", listOf("Gym Gear", "Running", "Football", "Outdoor"), listOf("معدات رياضية", "جري", "كرة قدم", "أنشطة خارجية"), true, 8L),
                Category("baby_kids", "Baby and Kids", "الأطفال والرضع", "child_care", "#EA580C", listOf("Diapers", "Strollers", "Baby Food", "Kids Clothing"), listOf("حفاضات", "عربات أطفال", "طعام أطفال", "ملابس أطفال"), true, 9L),
                Category("toys_gifts", "Toys and Gifts", "الألعاب والهدايا", "toys", "#9333EA", listOf("STEM Toys", "Board Games", "Gift Sets"), listOf("ألعاب تعليمية", "ألعاب جماعية", "هدايا"), true, 10L),
                Category("automotive", "Automotive", "السيارات", "directions_car", "#334155", listOf("Tires", "Car Care", "Accessories"), listOf("إطارات", "عناية بالسيارة", "إكسسوارات"), true, 11L),
                Category("other", "Other", "أخرى", "category", "#475569", listOf("Stationery", "Travel", "Services"), listOf("قرطاسية", "سفر", "خدمات"), true, 12L)
            )
            categories.forEach { cat ->
                db.collection("categories").document(cat.id).set(
                    mapOf(
                        "nameEn" to cat.nameEn, "nameAr" to cat.nameAr, "iconKey" to cat.iconKey,
                        "colorHex" to cat.colorHex, "subcategoriesEn" to cat.subcategoriesEn,
                        "subcategoriesAr" to cat.subcategoriesAr, "active" to true, "sortOrder" to cat.sortOrder
                    )
                ).await()
            }

            // 5. Stores & Branches in Qatar
            val stores = listOf(
                Store(
                    id = "store_al_meera",
                    nameEn = "Al Meera Hypermarket",
                    nameAr = "الميرة هايبرماركت",
                    descriptionEn = "Qatar's national supermarket chain offering daily fresh grocery & household deals.",
                    descriptionAr = "سلسلة الميرة الوطنية في قطر للعروض اليومية على المواد الغذائية والمنزلية.",
                    logoUrl = "https://images.unsplash.com/photo-1542838132-92c53300491e?w=400",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_rayyan", "qa_al_wakrah", "qa_al_khor"),
                    addressEn = "Al Mansoura & Gulf Mall, Doha, Qatar",
                    addressAr = "المنصورة والخليج مول، الدوحة، قطر",
                    phone = "+974 4011 9999",
                    website = "https://www.almeera.com.qa",
                    openingHours = "07:30 AM - 12:00 AM",
                    popular = true
                ),
                Store(
                    id = "store_lulu_qa",
                    nameEn = "LuLu Hypermarket Qatar",
                    nameAr = "لولو هايبرماركت قطر",
                    descriptionEn = "Mega hypermarket for electronics, fresh food, appliances, and weekly saver flyers.",
                    descriptionAr = "هايبرماركت متكامل للإلكترونيات والمواد الغذائية والأجهزة المنزلية.",
                    logoUrl = "https://images.unsplash.com/photo-1578916171728-46686eac8d58?w=400",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_wakrah", "qa_al_khor", "qa_al_rayyan"),
                    addressEn = "D-Ring Road & Al Gharafa, Doha, Qatar",
                    addressAr = "الطريق الدائري الرابع والغرافة، الدوحة، قطر",
                    phone = "+974 4466 7788",
                    website = "https://www.luluhypermarket.com",
                    openingHours = "08:00 AM - 12:00 AM",
                    popular = true
                ),
                Store(
                    id = "store_monoprix_qa",
                    nameEn = "Monoprix Qatar",
                    nameAr = "مونوبري قطر",
                    descriptionEn = "Premium groceries, gourmet food, fashion, and home essentials across Doha.",
                    descriptionAr = "بقالة فاخرة وأطعمة ومستلزمات منزلية في الدوحة.",
                    logoUrl = "https://images.unsplash.com/photo-1604719312566-8912e9227c6a?w=400",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_daayen"),
                    addressEn = "Doha Festival City & West Bay, Doha",
                    addressAr = "دوحة فستيفال سيتي والخليج الغربي، الدوحة",
                    phone = "+974 4455 1122",
                    website = "https://www.monoprix.qa",
                    openingHours = "08:00 AM - 11:30 PM",
                    popular = true
                ),
                Store(
                    id = "store_fnac_qa",
                    nameEn = "Fnac & TechHub Qatar",
                    nameAr = "فناك وتيك هب قطر",
                    descriptionEn = "Latest smartphones, gaming consoles, laptops, and smart home electronics.",
                    descriptionAr = "أحدث الهواتف الذكية وأجهزة الألعاب واللابتوب والإلكترونيات.",
                    logoUrl = "https://images.unsplash.com/photo-1519389950473-47ba0277781c?w=400",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_daayen"),
                    addressEn = "Lagoona Mall & Place Vendôme, Doha",
                    addressAr = "لاجونا مول وبلاس فاندوم، الدوحة",
                    phone = "+974 4433 8800",
                    website = "https://www.fnac.qa",
                    openingHours = "10:00 AM - 11:00 PM",
                    popular = true
                )
            )
            stores.forEach { s ->
                db.collection("stores").document(s.id).set(
                    mapOf(
                        "nameEn" to s.nameEn, "nameAr" to s.nameAr,
                        "descriptionEn" to s.descriptionEn, "descriptionAr" to s.descriptionAr,
                        "logoUrl" to s.logoUrl, "countryId" to s.countryId, "regionIds" to s.regionIds,
                        "addressEn" to s.addressEn, "addressAr" to s.addressAr,
                        "phone" to s.phone, "website" to s.website, "openingHours" to s.openingHours,
                        "popular" to s.popular, "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Branches
            val branches = listOf(
                mapOf("id" to "br_lulu_dring", "storeId" to "store_lulu_qa", "countryId" to "qa", "regionId" to "qa_doha", "nameEn" to "LuLu D-Ring Road", "nameAr" to "لولو الدائري الرابع", "addressEn" to "Old Airport Area, Doha", "addressAr" to "المطار القديم، الدوحة", "phone" to "+974 4466 7788", "openingHours" to "08:00 AM - 12:00 AM", "active" to true),
                mapOf("id" to "br_lulu_wakrah", "storeId" to "store_lulu_qa", "countryId" to "qa", "regionId" to "qa_al_wakrah", "nameEn" to "LuLu Al Wakrah", "nameAr" to "لولو الوكرة", "addressEn" to "Al Wakrah Main St", "addressAr" to "شارع الوكرة الرئيسي", "phone" to "+974 4466 7799", "openingHours" to "08:00 AM - 12:00 AM", "active" to true),
                mapOf("id" to "br_almeera_mansoura", "storeId" to "store_al_meera", "countryId" to "qa", "regionId" to "qa_doha", "nameEn" to "Al Meera Al Mansoura", "nameAr" to "الميرة المنصورة", "addressEn" to "Al Mansoura, Doha", "addressAr" to "المنصورة، الدوحة", "phone" to "+974 4011 9999", "openingHours" to "07:30 AM - 12:00 AM", "active" to true),
                mapOf("id" to "br_almeera_alkhor", "storeId" to "store_al_meera", "countryId" to "qa", "regionId" to "qa_al_khor", "nameEn" to "Al Meera Al Khor", "nameAr" to "الميرة الخور", "addressEn" to "Al Khor Coastal Rd", "addressAr" to "طريق الخور الساحلي", "phone" to "+974 4011 9910", "openingHours" to "07:30 AM - 11:30 PM", "active" to true)
            )
            branches.forEach { b ->
                val id = b["id"] as String
                db.collection("storeBranches").document(id).set(b.filterKeys { it != "id" }).await()
            }

            // 6. Banners
            val banners = listOf(
                HomepageBanner("banner_1", "Qatar National Week Deals", "عروض الأسبوع الوطني في قطر", "Up to 55% OFF Electronics & Hypermarkets across Doha", "خصم حتى 55% على الإلكترونيات والهايبرماركت في الدوحة", "https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=900", "qa", "OFFERS", "", "#0D2149", true, 1L),
                HomepageBanner("banner_2", "Fresh Supermarket Flyers", "كتالوجات البقالة الطازجة", "Browse weekly digital PDF catalogs from Al Meera & LuLu", "تصفح المنشورات الأسبوعية من الميرة ولولو", "https://images.unsplash.com/photo-1542838132-92c53300491e?w=900", "qa", "FLYERS", "", "#008B8B", true, 2L)
            )
            banners.forEach { b ->
                db.collection("homepageBanners").document(b.id).set(
                    mapOf(
                        "titleEn" to b.titleEn, "titleAr" to b.titleAr,
                        "subtitleEn" to b.subtitleEn, "subtitleAr" to b.subtitleAr,
                        "imageUrl" to b.imageUrl, "countryId" to b.countryId,
                        "targetType" to b.targetType, "targetId" to b.targetId,
                        "accentColorHex" to b.accentColorHex, "active" to true, "sortOrder" to b.sortOrder
                    )
                ).await()
            }

            // 7. Published Offers in Qatar
            val offers = listOf(
                Offer(
                    id = "offer_tv_qled",
                    titleEn = "Samsung 65\" 4K QLED Smart TV",
                    titleAr = "تلفزيون سامسونج 65 بوصة 4K QLED ذكي",
                    descriptionEn = "Quantum Dot 4K HDR10+ smart TV with AirPlay & 2-year Qatar warranty.",
                    descriptionAr = "تلفزيون ذكي بدقة 4K بتقنية كوانتم دوت مع ضمان سنتين في قطر.",
                    brandName = "Samsung",
                    categoryId = "electronics",
                    subcategory = "TVs & Audio",
                    storeId = "store_lulu_qa",
                    storeNameEn = "LuLu Hypermarket Qatar",
                    storeNameAr = "لولو هايبرماركت قطر",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_wakrah", "qa_al_khor"),
                    imageUrls = listOf("https://images.unsplash.com/photo-1593359677879-a4bb92f829d1?w=700"),
                    originalPrice = 4299.0,
                    discountedPrice = 2599.0,
                    discountPercent = 40L,
                    currency = "QAR",
                    externalUrl = "https://www.luluhypermarket.com",
                    featured = true,
                    trending = true,
                    published = true,
                    status = "PUBLISHED",
                    startAtMillis = now - day,
                    expiresAtMillis = now + 7 * day
                ),
                Offer(
                    id = "offer_rice_basmati",
                    titleEn = "Royal Classic Basmati Rice 10kg",
                    titleAr = "أرز بسمتي كلاسيك فاخر 10 كجم",
                    descriptionEn = "Extra-long aged Indian basmati rice, weekend hypermarket saver pack.",
                    descriptionAr = "أرز بسمتي هندي حبة طويلة فاخر 10 كيلوجرام - عرض نهاية الأسبوع.",
                    brandName = "Royal Classic",
                    categoryId = "grocery",
                    subcategory = "Pantry & Rice",
                    storeId = "store_al_meera",
                    storeNameEn = "Al Meera Hypermarket",
                    storeNameAr = "الميرة هايبرماركت",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_rayyan", "qa_al_khor"),
                    imageUrls = listOf("https://images.unsplash.com/photo-1586201375761-83865001e31c?w=700"),
                    originalPrice = 95.0,
                    discountedPrice = 54.0,
                    discountPercent = 43L,
                    currency = "QAR",
                    externalUrl = "https://www.almeera.com.qa",
                    featured = true,
                    trending = true,
                    published = true,
                    status = "PUBLISHED",
                    startAtMillis = now - day,
                    expiresAtMillis = now + 5 * day
                ),
                Offer(
                    id = "offer_espresso_machine",
                    titleEn = "DeLonghi Magnifica Bean-to-Cup",
                    titleAr = "ماكينة قهوة ديلونجي ماجنيفيكا أوتوماتيكية",
                    descriptionEn = "Integrated burr grinder and milk frother for café-quality espresso at home.",
                    descriptionAr = "مطحنة مدمجة ورغوة حليب لتحضير الإسبريسو والكابتشينو في المنزل.",
                    brandName = "DeLonghi",
                    categoryId = "home_living",
                    subcategory = "Cookware",
                    storeId = "store_monoprix_qa",
                    storeNameEn = "Monoprix Qatar",
                    storeNameAr = "مونوبري قطر",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_daayen"),
                    imageUrls = listOf("https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?w=700"),
                    originalPrice = 2490.0,
                    discountedPrice = 1599.0,
                    discountPercent = 36L,
                    currency = "QAR",
                    externalUrl = "https://www.monoprix.qa",
                    featured = true,
                    trending = false,
                    published = true,
                    status = "PUBLISHED",
                    startAtMillis = now - day,
                    expiresAtMillis = now + 2 * day
                ),
                Offer(
                    id = "offer_wireless_anc",
                    titleEn = "Sony WH-1000XM5 ANC Headphones",
                    titleAr = "سماعات سوني WH-1000XM5 عازلة للضوضاء",
                    descriptionEn = "Industry-leading noise cancellation with 30-hour battery life.",
                    descriptionAr = "عزل ضوضاء احترافي مع بطارية تدوم حتى 30 ساعة.",
                    brandName = "Sony",
                    categoryId = "electronics",
                    subcategory = "TVs & Audio",
                    storeId = "store_fnac_qa",
                    storeNameEn = "Fnac & TechHub Qatar",
                    storeNameAr = "فناك وتيك هب قطر",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_daayen"),
                    imageUrls = listOf("https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=700"),
                    originalPrice = 1499.0,
                    discountedPrice = 999.0,
                    discountPercent = 33L,
                    currency = "QAR",
                    externalUrl = "https://www.fnac.qa",
                    featured = false,
                    trending = true,
                    published = true,
                    status = "PUBLISHED",
                    startAtMillis = now - day,
                    expiresAtMillis = now + 9 * day
                ),
                Offer(
                    id = "offer_arabic_coffee",
                    titleEn = "Premium Qatari Cardamom & Coffee Pack",
                    titleAr = "باقة القهوة العربية والهيل الفاخر",
                    descriptionEn = "Freshly roasted Arabic coffee beans with green cardamom & saffron tin.",
                    descriptionAr = "قهوة عربية محمصة طازجة مع هيل أخضر وزعفران فاخر.",
                    brandName = "Doha Roastery",
                    categoryId = "food_beverages",
                    subcategory = "Coffee & Tea",
                    storeId = "store_al_meera",
                    storeNameEn = "Al Meera Hypermarket",
                    storeNameAr = "الميرة هايبرماركت",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_rayyan", "qa_al_wakrah", "qa_umm_salal"),
                    imageUrls = listOf("https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=700"),
                    originalPrice = 120.0,
                    discountedPrice = 75.0,
                    discountPercent = 38L,
                    currency = "QAR",
                    externalUrl = "https://www.almeera.com.qa",
                    featured = true,
                    trending = true,
                    published = true,
                    status = "PUBLISHED",
                    startAtMillis = now - day,
                    expiresAtMillis = now + 1 * day
                ),
                Offer(
                    id = "offer_running_shoes",
                    titleEn = "Nike Pegasus Performance Runners",
                    titleAr = "حذاء جري نايك بيجاسوس الرياضي",
                    descriptionEn = "Breathable mesh upper with responsive React foam cushioning.",
                    descriptionAr = "تصميم خفيف ومريح للجري اليومي مع توسيد مرن.",
                    brandName = "Nike",
                    categoryId = "sports",
                    subcategory = "Running",
                    storeId = "store_lulu_qa",
                    storeNameEn = "LuLu Hypermarket Qatar",
                    storeNameAr = "لولو هايبرماركت قطر",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_rayyan"),
                    imageUrls = listOf("https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=700"),
                    originalPrice = 549.0,
                    discountedPrice = 299.0,
                    discountPercent = 46L,
                    currency = "QAR",
                    externalUrl = "https://www.luluhypermarket.com",
                    featured = true,
                    trending = false,
                    published = true,
                    status = "PUBLISHED",
                    startAtMillis = now - day,
                    expiresAtMillis = now + 6 * day
                )
            )
            offers.forEach { o ->
                db.collection("offers").document(o.id).set(
                    mapOf(
                        "productId" to o.productId,
                        "titleEn" to o.titleEn, "titleAr" to o.titleAr,
                        "descriptionEn" to o.descriptionEn, "descriptionAr" to o.descriptionAr,
                        "brandName" to o.brandName, "categoryId" to o.categoryId, "subcategory" to o.subcategory,
                        "storeId" to o.storeId, "storeNameEn" to o.storeNameEn, "storeNameAr" to o.storeNameAr,
                        "countryId" to o.countryId, "regionIds" to o.regionIds, "imageUrls" to o.imageUrls,
                        "originalPrice" to o.originalPrice, "discountedPrice" to o.discountedPrice,
                        "discountPercent" to o.discountPercent, "currency" to o.currency,
                        "externalUrl" to o.externalUrl, "featured" to o.featured, "trending" to o.trending,
                        "published" to true, "status" to "PUBLISHED",
                        "startAtMillis" to o.startAtMillis, "expiresAtMillis" to o.expiresAtMillis,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 8. Digital Flyers (approved & published)
            val flyers = listOf(
                Flyer(
                    id = "flyer_lulu_weekend",
                    titleEn = "LuLu Qatar Weekend Super Saver",
                    titleAr = "كتالوج التوفير الأسبوعي - لولو قطر",
                    storeId = "store_lulu_qa",
                    storeNameEn = "LuLu Hypermarket Qatar",
                    storeNameAr = "لولو هايبرماركت قطر",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_wakrah", "qa_al_khor"),
                    coverImageUrl = "https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=700",
                    pdfUrl = "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf",
                    pageImageUrls = listOf(
                        "https://images.unsplash.com/photo-1607082348824-0a96f2a4b9da?w=900",
                        "https://images.unsplash.com/photo-1593359677879-a4bb92f829d1?w=900",
                        "https://images.unsplash.com/photo-1542838132-92c53300491e?w=900"
                    ),
                    pageCount = 3L,
                    approved = true,
                    published = true,
                    status = "PUBLISHED",
                    validUntilMillis = now + 6 * day
                ),
                Flyer(
                    id = "flyer_almeera_fresh",
                    titleEn = "Al Meera Fresh Market Booklet",
                    titleAr = "مجلة الميرة للخضار والمنتجات الطازجة",
                    storeId = "store_al_meera",
                    storeNameEn = "Al Meera Hypermarket",
                    storeNameAr = "الميرة هايبرماركت",
                    countryId = "qa",
                    regionIds = listOf("qa_doha", "qa_al_rayyan", "qa_al_khor"),
                    coverImageUrl = "https://images.unsplash.com/photo-1542838132-92c53300491e?w=700",
                    pdfUrl = "https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf",
                    pageImageUrls = listOf(
                        "https://images.unsplash.com/photo-1542838132-92c53300491e?w=900",
                        "https://images.unsplash.com/photo-1586201375761-83865001e31c?w=900"
                    ),
                    pageCount = 2L,
                    approved = true,
                    published = true,
                    status = "PUBLISHED",
                    validUntilMillis = now + 8 * day
                )
            )
            flyers.forEach { f ->
                db.collection("flyers").document(f.id).set(
                    mapOf(
                        "titleEn" to f.titleEn, "titleAr" to f.titleAr,
                        "storeId" to f.storeId, "storeNameEn" to f.storeNameEn, "storeNameAr" to f.storeNameAr,
                        "countryId" to f.countryId, "regionIds" to f.regionIds,
                        "coverImageUrl" to f.coverImageUrl, "pdfUrl" to f.pdfUrl,
                        "pageImageUrls" to f.pageImageUrls, "pageCount" to f.pageCount,
                        "approved" to true, "published" to true, "status" to "PUBLISHED",
                        "validUntilMillis" to f.validUntilMillis,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 9. Coupons
            val coupons = listOf(
                Coupon(
                    id = "coupon_doha15",
                    titleEn = "Extra 15% Off Electronics",
                    titleAr = "خصم إضافي 15% على الإلكترونيات",
                    code = "DOHA15",
                    discountLabelEn = "15% OFF",
                    discountLabelAr = "خصم 15%",
                    storeId = "store_fnac_qa",
                    storeNameEn = "Fnac & TechHub Qatar",
                    storeNameAr = "فناك وتيك هب قطر",
                    countryId = "qa",
                    termsEn = "Valid on online and in-store orders above QAR 500.",
                    termsAr = "ساري على الطلبات بقيمة 500 ر.ق أو أكثر.",
                    instructionsEn = "Copy code DOHA15 and apply at checkout or show at cashier.",
                    instructionsAr = "انسخ الكود DOHA15 وأدخله عند الدفع أو أبرزْه عند الكاشير.",
                    approved = true,
                    published = true,
                    expiresAtMillis = now + 14 * day
                ),
                Coupon(
                    id = "coupon_meera25",
                    titleEn = "QAR 25 Off Weekly Groceries",
                    titleAr = "خصم 25 ر.ق على مقاضي الأسبوع",
                    code = "MEERA25",
                    discountLabelEn = "QAR 25 OFF",
                    discountLabelAr = "خصم 25 ر.ق",
                    storeId = "store_al_meera",
                    storeNameEn = "Al Meera Hypermarket",
                    storeNameAr = "الميرة هايبرماركت",
                    countryId = "qa",
                    termsEn = "Minimum spend QAR 250. One redemption per user.",
                    termsAr = "الحد الأدنى للطلب 250 ر.ق. استخدام واحد لكل عميل.",
                    instructionsEn = "Present MEERA25 at participating Al Meera Qatar branches.",
                    instructionsAr = "أبرز الكود MEERA25 في فروع الميرة المشاركة في قطر.",
                    approved = true,
                    published = true,
                    expiresAtMillis = now + 10 * day
                )
            )
            coupons.forEach { cp ->
                db.collection("coupons").document(cp.id).set(
                    mapOf(
                        "titleEn" to cp.titleEn, "titleAr" to cp.titleAr, "code" to cp.code,
                        "discountLabelEn" to cp.discountLabelEn, "discountLabelAr" to cp.discountLabelAr,
                        "storeId" to cp.storeId, "storeNameEn" to cp.storeNameEn, "storeNameAr" to cp.storeNameAr,
                        "countryId" to cp.countryId, "termsEn" to cp.termsEn, "termsAr" to cp.termsAr,
                        "instructionsEn" to cp.instructionsEn, "instructionsAr" to cp.instructionsAr,
                        "approved" to true, "published" to true, "expiresAtMillis" to cp.expiresAtMillis,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 10. Starter Products
            val products = listOf(
                Product("prod_tv_qled", "Samsung 65\" 4K QLED Smart TV", "تلفزيون سامسونج 65 بوصة 4K ذكي", "Quantum Dot 4K HDR10+ smart TV.", "تلفزيون ذكي بدقة 4K.", "Samsung", "electronics", "TVs & Audio", "store_lulu_qa", "qa", listOf("https://images.unsplash.com/photo-1593359677879-a4bb92f829d1?w=700"), 4299.0, "QAR", true, true),
                Product("prod_rice_basmati", "Royal Classic Basmati Rice 10kg", "أرز بسمتي كلاسيك 10 كجم", "Extra-long aged Indian basmati rice.", "أرز بسمتي هندي حبة طويلة.", "Royal Classic", "grocery", "Pantry & Rice", "store_al_meera", "qa", listOf("https://images.unsplash.com/photo-1586201375761-83865001e31c?w=700"), 95.0, "QAR", true, true),
                Product("prod_espresso_delonghi", "DeLonghi Magnifica Bean-to-Cup", "ماكينة قهوة ديلونجي ماجنيفيكا", "Automatic espresso machine with burr grinder.", "ماكينة إسبرسو أوتوماتيكية.", "DeLonghi", "home_living", "Cookware", "store_monoprix_qa", "qa", listOf("https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?w=700"), 2490.0, "QAR", false, true),
                Product("prod_sony_xm5", "Sony WH-1000XM5 ANC Headphones", "سماعات سوني WH-1000XM5", "Wireless noise-canceling headphones.", "سماعات عازلة للضوضاء.", "Sony", "electronics", "TVs & Audio", "store_fnac_qa", "qa", listOf("https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=700"), 1499.0, "QAR", true, true)
            )
            products.forEach { p ->
                db.collection("products").document(p.id).set(
                    mapOf(
                        "nameEn" to p.nameEn, "nameAr" to p.nameAr,
                        "descriptionEn" to p.descriptionEn, "descriptionAr" to p.descriptionAr,
                        "brandName" to p.brandName, "categoryId" to p.categoryId, "subcategory" to p.subcategory,
                        "storeId" to p.storeId, "countryId" to p.countryId, "imageUrls" to p.imageUrls,
                        "basePrice" to p.basePrice, "currency" to p.currency,
                        "trending" to p.trending, "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 11. Initial Analytics Metric document for Qatar
            db.collection("analytics").document("metrics_qa").set(
                mapOf(
                    "countryId" to "qa",
                    "totalViews" to 0L,
                    "totalClicks" to 0L,
                    "totalCouponCopies" to 0L,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 12. Global App Settings
            saveAppSettings(
                AppSettings(
                    id = "global",
                    appName = "ClikDealz",
                    defaultCountryId = "qa",
                    defaultCurrency = "QAR",
                    defaultLanguage = "en",
                    maintenanceMode = false,
                    announcementEn = "Welcome to ClikDealz Qatar — New Doha & Al Rayyan flyers are live!",
                    announcementAr = "مرحباً بكم في كليك ديلز قطر — كتالوجات الدوحة والريان الجديدة متاحة الآن!",
                    faqTextEn = "Q: Are offers verified?\nA: Every offer and flyer is reviewed by ClikDealz moderators before publishing.",
                    faqTextAr = "س: هل العروض موثقة؟\nج: تتم مراجعة كل عرض وكتالوج من قِبل فريق كليك ديلز قبل النشر.",
                    active = true
                )
            )

            logAudit("SEED_CATALOG", "catalog", "qa", "Initialized Qatar & GCC starter catalog in Firestore")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }
}
