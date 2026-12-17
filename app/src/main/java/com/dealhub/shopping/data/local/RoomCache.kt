package com.dealhub.shopping.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_offers")
data class CachedOfferEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val brandName: String,
    val categoryId: String,
    val storeId: String,
    val storeNameEn: String,
    val storeNameAr: String,
    val countryId: String,
    val imageUrl: String,
    val originalPrice: Double,
    val discountedPrice: Double,
    val discountPercent: Long,
    val currency: String,
    val externalUrl: String,
    val featured: Boolean,
    val trending: Boolean,
    val expiresAtMillis: Long,
    val cachedAtMillis: Long
)

@Entity(tableName = "cached_stores")
data class CachedStoreEntity(
    @PrimaryKey val id: String,
    val nameEn: String,
    val nameAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val logoUrl: String,
    val countryId: String,
    val addressEn: String,
    val addressAr: String,
    val phone: String,
    val website: String,
    val openingHours: String,
    val popular: Boolean
)

@Entity(tableName = "cached_categories")
data class CachedCategoryEntity(
    @PrimaryKey val id: String,
    val nameEn: String,
    val nameAr: String,
    val iconKey: String,
    val colorHex: String,
    val sortOrder: Long
)

@Dao
interface ClikDealzCacheDao {
    @Query("SELECT * FROM cached_offers WHERE countryId = :countryId ORDER BY discountPercent DESC")
    fun observeOffersByCountry(countryId: String): Flow<List<CachedOfferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOffers(offers: List<CachedOfferEntity>)

    @Query("SELECT * FROM cached_stores WHERE countryId = :countryId")
    fun observeStoresByCountry(countryId: String): Flow<List<CachedStoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStores(stores: List<CachedStoreEntity>)

    @Query("SELECT * FROM cached_categories ORDER BY sortOrder ASC")
    fun observeCategories(): Flow<List<CachedCategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(categories: List<CachedCategoryEntity>)
}

@Database(
    entities = [CachedOfferEntity::class, CachedStoreEntity::class, CachedCategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ClikDealzDatabase : RoomDatabase() {
    abstract fun cacheDao(): ClikDealzCacheDao

    companion object {
        @Volatile
        private var INSTANCE: ClikDealzDatabase? = null

        fun getInstance(context: Context): ClikDealzDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClikDealzDatabase::class.java,
                    "clikdealz_cache.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
