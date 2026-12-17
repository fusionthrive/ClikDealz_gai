package com.dealhub.shopping.data.repositories

import com.dealhub.shopping.data.local.CachedCategoryEntity
import com.dealhub.shopping.data.local.CachedOfferEntity
import com.dealhub.shopping.data.local.CachedStoreEntity
import com.dealhub.shopping.data.local.ClikDealzCacheDao
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.Brand
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.HomepageBanner
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Product
import com.dealhub.shopping.data.models.Region
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.StoreBranch
import com.dealhub.shopping.data.remote.OperationType
import com.dealhub.shopping.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.tasks.await

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val cacheDao: ClikDealzCacheDao,
    private val auth: FirebaseAuth
) {
    private fun <T> Flow<T>.logFirestoreErrors(path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    fun observeCountries(): Flow<List<Country>> =
        db.collection("countries")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Country::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors("countries")

    fun observeRegions(countryId: String): Flow<List<Region>> =
        db.collection("regions")
            .whereEqualTo("active", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Region::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors("regions")

    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .onEach { list ->
                if (list.isNotEmpty()) {
                    cacheDao.upsertCategories(
                        list.map {
                            CachedCategoryEntity(
                                id = it.id,
                                nameEn = it.nameEn,
                                nameAr = it.nameAr,
                                iconKey = it.iconKey,
                                colorHex = it.colorHex,
                                sortOrder = it.sortOrder
                            )
                        }
                    )
                }
            }
            .logFirestoreErrors("categories")

    fun observeCachedCategories(): Flow<List<Category>> =
        cacheDao.observeCategories().map { rows ->
            rows.map {
                Category(
                    id = it.id,
                    nameEn = it.nameEn,
                    nameAr = it.nameAr,
                    iconKey = it.iconKey,
                    colorHex = it.colorHex,
                    sortOrder = it.sortOrder,
                    active = true
                )
            }
        }

    fun observeBrands(): Flow<List<Brand>> =
        db.collection("brands")
            .whereEqualTo("active", true)
            .snapshots()
            .map { it.toObjects(Brand::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("brands")

    fun observeStores(countryId: String): Flow<List<Store>> =
        db.collection("stores")
            .whereEqualTo("active", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { it.toObjects(Store::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .onEach { list ->
                if (list.isNotEmpty()) {
                    cacheDao.upsertStores(
                        list.map {
                            CachedStoreEntity(
                                id = it.id,
                                nameEn = it.nameEn,
                                nameAr = it.nameAr,
                                descriptionEn = it.descriptionEn,
                                descriptionAr = it.descriptionAr,
                                logoUrl = it.logoUrl,
                                countryId = it.countryId,
                                addressEn = it.addressEn,
                                addressAr = it.addressAr,
                                phone = it.phone,
                                website = it.website,
                                openingHours = it.openingHours,
                                popular = it.popular
                            )
                        }
                    )
                }
            }
            .logFirestoreErrors("stores")

    fun observeCachedStores(countryId: String): Flow<List<Store>> =
        cacheDao.observeStoresByCountry(countryId).map { rows ->
            rows.map {
                Store(
                    id = it.id,
                    nameEn = it.nameEn,
                    nameAr = it.nameAr,
                    descriptionEn = it.descriptionEn,
                    descriptionAr = it.descriptionAr,
                    logoUrl = it.logoUrl,
                    countryId = it.countryId,
                    addressEn = it.addressEn,
                    addressAr = it.addressAr,
                    phone = it.phone,
                    website = it.website,
                    openingHours = it.openingHours,
                    popular = it.popular,
                    active = true
                )
            }
        }

    fun observeStoreBranches(storeId: String): Flow<List<StoreBranch>> =
        db.collection("storeBranches")
            .whereEqualTo("active", true)
            .whereEqualTo("storeId", storeId)
            .snapshots()
            .map { it.toObjects(StoreBranch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("storeBranches")

    fun observeProducts(countryId: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("active", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { it.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors("products")

    fun observePublishedOffers(countryId: String): Flow<List<Offer>> =
        db.collection("offers")
            .whereEqualTo("published", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Offer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.status == "PUBLISHED" && it.isNotExpired(now) }
            }
            .onEach { list ->
                if (list.isNotEmpty()) {
                    val now = System.currentTimeMillis()
                    cacheDao.upsertOffers(
                        list.map {
                            CachedOfferEntity(
                                id = it.id,
                                titleEn = it.titleEn,
                                titleAr = it.titleAr,
                                descriptionEn = it.descriptionEn,
                                descriptionAr = it.descriptionAr,
                                brandName = it.brandName,
                                categoryId = it.categoryId,
                                storeId = it.storeId,
                                storeNameEn = it.storeNameEn,
                                storeNameAr = it.storeNameAr,
                                countryId = it.countryId,
                                imageUrl = it.imageUrls.firstOrNull().orEmpty(),
                                originalPrice = it.originalPrice,
                                discountedPrice = it.discountedPrice,
                                discountPercent = it.discountPercent,
                                currency = it.currency,
                                externalUrl = it.externalUrl,
                                featured = it.featured,
                                trending = it.trending,
                                expiresAtMillis = it.expiresAtMillis,
                                cachedAtMillis = now
                            )
                        }
                    )
                }
            }
            .logFirestoreErrors("offers")

    fun observeCachedOffers(countryId: String): Flow<List<Offer>> =
        cacheDao.observeOffersByCountry(countryId).map { rows ->
            rows.map {
                Offer(
                    id = it.id,
                    titleEn = it.titleEn,
                    titleAr = it.titleAr,
                    descriptionEn = it.descriptionEn,
                    descriptionAr = it.descriptionAr,
                    brandName = it.brandName,
                    categoryId = it.categoryId,
                    storeId = it.storeId,
                    storeNameEn = it.storeNameEn,
                    storeNameAr = it.storeNameAr,
                    countryId = it.countryId,
                    imageUrls = if (it.imageUrl.isNotBlank()) listOf(it.imageUrl) else emptyList(),
                    originalPrice = it.originalPrice,
                    discountedPrice = it.discountedPrice,
                    discountPercent = it.discountPercent,
                    currency = it.currency,
                    externalUrl = it.externalUrl,
                    featured = it.featured,
                    trending = it.trending,
                    published = true,
                    status = "PUBLISHED",
                    expiresAtMillis = it.expiresAtMillis
                )
            }
        }

    fun observeActiveFlyers(countryId: String): Flow<List<Flyer>> =
        db.collection("flyers")
            .whereEqualTo("approved", true)
            .whereEqualTo("published", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Flyer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.isActive(now) }
            }
            .logFirestoreErrors("flyers")

    fun observeActiveCoupons(countryId: String): Flow<List<Coupon>> =
        db.collection("coupons")
            .whereEqualTo("approved", true)
            .whereEqualTo("published", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { snap ->
                val now = System.currentTimeMillis()
                snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.isNotExpired(now) }
            }
            .logFirestoreErrors("coupons")

    fun observeBanners(countryId: String): Flow<List<HomepageBanner>> =
        db.collection("homepageBanners")
            .whereEqualTo("active", true)
            .whereEqualTo("countryId", countryId)
            .snapshots()
            .map { snap ->
                snap.toObjects(HomepageBanner::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .logFirestoreErrors("homepageBanners")

    fun observeAppSettings(): Flow<AppSettings?> =
        db.collection("appSettings")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull()
            }
            .logFirestoreErrors("appSettings")

    suspend fun recordOfferAnalytics(countryId: String, field: String) {
        if (auth.currentUser == null) return
        val allowedFields = setOf("totalViews", "totalClicks", "totalCouponCopies")
        if (field !in allowedFields) return
        val cleanCountry = countryId.trim().lowercase()
        if (!cleanCountry.matches(Regex("^[a-z]{2,10}$"))) return

        val docRef = db.collection("analytics").document("metrics_$cleanCountry")
        try {
            docRef.update(
                mapOf(
                    field to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                runCatching {
                    docRef.set(
                        mapOf(
                            "countryId" to cleanCountry,
                            "totalViews" to if (field == "totalViews") 1L else 0L,
                            "totalClicks" to if (field == "totalClicks") 1L else 0L,
                            "totalCouponCopies" to if (field == "totalCouponCopies") 1L else 0L,
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        } catch (_: Exception) {
            // Best-effort telemetry; never interrupt customer browsing
        }
    }
}
