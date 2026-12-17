package com.dealhub.shopping.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.dealhub.shopping.data.repositories.AdminRepository
import com.dealhub.shopping.data.repositories.AiCategorySuggestion
import com.dealhub.shopping.data.repositories.AiOfferDraft
import com.dealhub.shopping.data.repositories.AiRepository
import com.dealhub.shopping.data.repositories.CatalogRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: AdminRepository,
    private val catalogRepo: CatalogRepository,
    private val aiRepo: AiRepository
) : ViewModel() {

    companion object {
        private const val STOP_MS = 5000L
    }

    val currentAdminUid: String get() = adminRepo.currentAdminUid()
    val currentAdminEmail: String get() = adminRepo.currentAdminEmail()
    val isBootstrapAdmin: Boolean get() = adminRepo.isBootstrapSuperAdminEmail()

    private fun <T> Flow<T>.safeAdminFlow(initial: T): StateFlow<T> =
        this.catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), initial)

    val users: StateFlow<List<UserProfile>> = adminRepo.observeAllUsers().safeAdminFlow(emptyList())
    val adminUsers: StateFlow<List<AdminUser>> = adminRepo.observeAllAdminUsers().safeAdminFlow(emptyList())
    val roles: StateFlow<List<RoleDefinition>> = adminRepo.observeAllRoles().safeAdminFlow(emptyList())
    val offers: StateFlow<List<Offer>> = adminRepo.observeAllOffers().safeAdminFlow(emptyList())
    val flyers: StateFlow<List<Flyer>> = adminRepo.observeAllFlyers().safeAdminFlow(emptyList())
    val coupons: StateFlow<List<Coupon>> = adminRepo.observeAllCoupons().safeAdminFlow(emptyList())
    val submissions: StateFlow<List<BusinessSubmission>> = adminRepo.observeAllSubmissions().safeAdminFlow(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = adminRepo.observeAuditLogs().safeAdminFlow(emptyList())
    val analytics: StateFlow<List<AnalyticsMetric>> = adminRepo.observeAnalytics().safeAdminFlow(emptyList())
    val broadcasts: StateFlow<List<NotificationItem>> = adminRepo.observeBroadcastNotifications().safeAdminFlow(emptyList())

    val countries: StateFlow<List<Country>> = adminRepo.observeAllCountries().safeAdminFlow(emptyList())
    val regions: StateFlow<List<Region>> = adminRepo.observeAllRegions().safeAdminFlow(emptyList())
    val categories: StateFlow<List<Category>> = adminRepo.observeAllCategories().safeAdminFlow(emptyList())
    val stores: StateFlow<List<Store>> = adminRepo.observeAllStores().safeAdminFlow(emptyList())
    val storeBranches: StateFlow<List<StoreBranch>> = adminRepo.observeAllStoreBranches().safeAdminFlow(emptyList())
    val products: StateFlow<List<Product>> = adminRepo.observeAllProducts().safeAdminFlow(emptyList())
    val banners: StateFlow<List<HomepageBanner>> = adminRepo.observeAllBanners().safeAdminFlow(emptyList())
    val appSettings: StateFlow<AppSettings?> = catalogRepo.observeAppSettings().safeAdminFlow(null)

    private val _selectedCountryFilter = MutableStateFlow<String?>(null)
    val selectedCountryFilter: StateFlow<String?> = _selectedCountryFilter.asStateFlow()

    private val _isUploadingMedia = MutableStateFlow(false)
    val isUploadingMedia: StateFlow<Boolean> = _isUploadingMedia.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _aiOfferDraft = MutableStateFlow<UiState<AiOfferDraft>?>(null)
    val aiOfferDraft: StateFlow<UiState<AiOfferDraft>?> = _aiOfferDraft.asStateFlow()

    private val _aiCategorySuggestion = MutableStateFlow<UiState<AiCategorySuggestion>?>(null)
    val aiCategorySuggestion: StateFlow<UiState<AiCategorySuggestion>?> = _aiCategorySuggestion.asStateFlow()

    fun setCountryFilter(countryId: String?) {
        _selectedCountryFilter.value = countryId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearAiDraft() {
        _aiOfferDraft.value = null
    }

    fun clearAiCategorySuggestion() {
        _aiCategorySuggestion.value = null
    }

    fun updateUserStatus(userId: String, status: String) {
        viewModelScope.launch {
            adminRepo.updateUserStatus(userId, status)
                .onSuccess { _statusMessage.value = "User updated to $status" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun assignAdminRole(
        uid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        active: Boolean,
        assignedCountries: List<String> = listOf("qa")
    ) {
        viewModelScope.launch {
            adminRepo.assignAdminRole(uid, email, displayName, role, active, assignedCountries)
                .onSuccess { _statusMessage.value = "Role ${role.name} saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun saveStore(store: Store) {
        viewModelScope.launch {
            adminRepo.saveStore(store)
                .onSuccess { _statusMessage.value = "Store saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save store failed" }
        }
    }

    fun saveStoreBranch(branch: StoreBranch) {
        viewModelScope.launch {
            adminRepo.saveStoreBranch(branch)
                .onSuccess { _statusMessage.value = "Branch saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save branch failed" }
        }
    }

    fun saveProduct(product: Product) {
        viewModelScope.launch {
            adminRepo.saveProduct(product)
                .onSuccess { _statusMessage.value = "Product saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save product failed" }
        }
    }

    fun importProductsCsv(csvText: String, countryId: String = _selectedCountryFilter.value ?: "qa") {
        val currency = countries.value.firstOrNull { it.id == countryId }?.currencyCode ?: "QAR"
        viewModelScope.launch {
            adminRepo.importProductsCsv(csvText, countryId, currency)
                .onSuccess { count -> _statusMessage.value = "Imported $count products ($countryId)" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "CSV import failed" }
        }
    }

    fun saveOffer(offer: Offer) {
        viewModelScope.launch {
            adminRepo.saveOffer(offer)
                .onSuccess { _statusMessage.value = "Offer saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save offer failed" }
        }
    }

    fun duplicateOffer(offer: Offer) {
        val copy = offer.copy(
            id = "",
            titleEn = "${offer.titleEn} (Copy)",
            titleAr = "${offer.titleAr} (نسخة)",
            published = false,
            status = "DRAFT"
        )
        saveOffer(copy)
    }

    fun setOfferStatus(offerId: String, status: String, published: Boolean) {
        viewModelScope.launch {
            adminRepo.setOfferStatus(offerId, status, published)
                .onSuccess { _statusMessage.value = "Offer marked $status" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun approveOffer(offerId: String) = setOfferStatus(offerId, "APPROVED", false)
    fun publishOffer(offerId: String) = setOfferStatus(offerId, "PUBLISHED", true)
    fun unpublishOffer(offerId: String) = setOfferStatus(offerId, "DRAFT", false)
    fun rejectOffer(offerId: String) = setOfferStatus(offerId, "REJECTED", false)

    fun saveFlyer(flyer: Flyer) {
        viewModelScope.launch {
            adminRepo.saveFlyer(flyer)
                .onSuccess { _statusMessage.value = "Flyer saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save flyer failed" }
        }
    }

    fun setFlyerStatus(flyerId: String, approved: Boolean, published: Boolean, status: String) {
        viewModelScope.launch {
            adminRepo.setFlyerStatus(flyerId, approved, published, status)
                .onSuccess { _statusMessage.value = "Flyer marked $status" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun saveCoupon(coupon: Coupon) {
        viewModelScope.launch {
            adminRepo.saveCoupon(coupon)
                .onSuccess { _statusMessage.value = "Coupon saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun setCouponStatus(couponId: String, approved: Boolean, published: Boolean) {
        viewModelScope.launch {
            adminRepo.setCouponStatus(couponId, approved, published)
                .onSuccess {
                    _statusMessage.value = if (approved && published) "Coupon approved & published" else "Coupon updated"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            adminRepo.saveCategory(category)
                .onSuccess { _statusMessage.value = "Category saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun saveCountry(country: Country) {
        viewModelScope.launch {
            adminRepo.saveCountry(country)
                .onSuccess { _statusMessage.value = "Country saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun saveRegion(region: Region) {
        viewModelScope.launch {
            adminRepo.saveRegion(region)
                .onSuccess { _statusMessage.value = "Region saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Save region failed" }
        }
    }

    fun saveBanner(banner: HomepageBanner) {
        viewModelScope.launch {
            adminRepo.saveBanner(banner)
                .onSuccess { _statusMessage.value = "Banner saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        viewModelScope.launch {
            adminRepo.saveAppSettings(settings)
                .onSuccess { _statusMessage.value = "App settings updated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun sendBroadcast(type: String, titleEn: String, titleAr: String, bodyEn: String, bodyAr: String) {
        viewModelScope.launch {
            adminRepo.sendBroadcastNotification(type, titleEn, titleAr, bodyEn, bodyAr)
                .onSuccess { _statusMessage.value = "Notification broadcast saved" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun reviewSubmission(submissionId: String, status: String) {
        viewModelScope.launch {
            adminRepo.reviewSubmission(submissionId, status)
                .onSuccess { _statusMessage.value = "Submission $status" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed" }
        }
    }

    fun deleteItem(collection: String, id: String) {
        viewModelScope.launch {
            adminRepo.deleteDocument(collection, id)
                .onSuccess { _statusMessage.value = "Deleted from $collection" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun uploadMedia(folder: String, fileName: String, uri: Uri, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            _isUploadingMedia.value = true
            adminRepo.uploadFileToStorage(folder, fileName, uri)
                .onSuccess { url ->
                    _isUploadingMedia.value = false
                    _statusMessage.value = "Uploaded to Firebase Storage"
                    onUploaded(url)
                }
                .onFailure {
                    _isUploadingMedia.value = false
                    _statusMessage.value = it.localizedMessage ?: "Upload failed"
                }
        }
    }

    fun generateAiOfferDraft(
        productName: String,
        storeName: String,
        originalPrice: Double,
        discountedPrice: Double,
        currency: String
    ) {
        viewModelScope.launch {
            _aiOfferDraft.value = UiState.Loading
            aiRepo.generateAdminOfferDraft(productName, storeName, originalPrice, discountedPrice, currency)
                .onSuccess { _aiOfferDraft.value = UiState.Success(it) }
                .onFailure { _aiOfferDraft.value = UiState.Error(it.localizedMessage ?: "AI draft failed") }
        }
    }

    fun suggestCategoryForProduct(title: String, notes: String) {
        viewModelScope.launch {
            _aiCategorySuggestion.value = UiState.Loading
            aiRepo.suggestCategory(title, notes)
                .onSuccess { _aiCategorySuggestion.value = UiState.Success(it) }
                .onFailure { _aiCategorySuggestion.value = UiState.Error(it.localizedMessage ?: "AI category failed") }
        }
    }
}
