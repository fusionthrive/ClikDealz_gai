package com.dealhub.shopping.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dealhub.shopping.data.local.AppPreferencesStore
import com.dealhub.shopping.data.local.NotificationPreferences
import com.dealhub.shopping.data.local.UserAppPreferences
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Favourite
import com.dealhub.shopping.data.models.FavouriteType
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.HomepageBanner
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Region
import com.dealhub.shopping.data.models.ShoppingList
import com.dealhub.shopping.data.models.ShoppingListItem
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.StoreBranch
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.data.repositories.AdminRepository
import com.dealhub.shopping.data.repositories.AiRecommendationResult
import com.dealhub.shopping.data.repositories.AiRepository
import com.dealhub.shopping.data.repositories.AiSearchResult
import com.dealhub.shopping.data.repositories.CatalogRepository
import com.dealhub.shopping.data.repositories.UserRepository
import com.dealhub.shopping.notifications.NotificationTopicManager
import com.dealhub.shopping.utils.AppLanguage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T, val fromCache: Boolean = false) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiSearchUiState {
    data object Idle : AiSearchUiState
    data object Loading : AiSearchUiState
    data class Success(val result: AiSearchResult) : AiSearchUiState
    data class Error(val message: String) : AiSearchUiState
}

sealed interface AiRecommendationsUiState {
    data object Idle : AiRecommendationsUiState
    data object Loading : AiRecommendationsUiState
    data class Success(val result: AiRecommendationResult) : AiRecommendationsUiState
    data class Error(val message: String) : AiRecommendationsUiState
}

enum class OfferSortOption {
    LATEST, LOWEST_PRICE, HIGHEST_PRICE, HIGHEST_DISCOUNT
}

data class OfferFilterState(
    val query: String = "",
    val categoryId: String? = null,
    val subcategory: String? = null,
    val storeId: String? = null,
    val minDiscount: Int = 0,
    val maxPrice: Double? = null,
    val featuredOnly: Boolean = false,
    val expiringOnly: Boolean = false,
    val sortOption: OfferSortOption = OfferSortOption.LATEST
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val currentUserId: String,
    private val catalogRepo: CatalogRepository,
    private val userRepo: UserRepository,
    private val adminRepo: AdminRepository,
    private val aiRepo: AiRepository,
    private val prefsStore: AppPreferencesStore,
    private val topicManager: NotificationTopicManager = NotificationTopicManager()
) : ViewModel() {

    companion object {
        private const val TAG = "MainViewModel"
        private const val STOP_TIMEOUT_MS = 5000L
    }

    val preferences: StateFlow<UserAppPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserAppPreferences())

    private val _filterState = MutableStateFlow(OfferFilterState())
    val filterState: StateFlow<OfferFilterState> = _filterState.asStateFlow()

    private val _aiSearchState = MutableStateFlow<AiSearchUiState>(AiSearchUiState.Idle)
    val aiSearchState: StateFlow<AiSearchUiState> = _aiSearchState.asStateFlow()

    private val _aiRecommendationsState = MutableStateFlow<AiRecommendationsUiState>(AiRecommendationsUiState.Idle)
    val aiRecommendationsState: StateFlow<AiRecommendationsUiState> = _aiRecommendationsState.asStateFlow()

    private val _subscribedTopics = MutableStateFlow<Set<String>>(emptySet())
    val subscribedTopics: StateFlow<Set<String>> = _subscribedTopics.asStateFlow()

    private val _smartListSuggestions = MutableStateFlow<UiState<List<String>>?>(null)
    val smartListSuggestions: StateFlow<UiState<List<String>>?> = _smartListSuggestions.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private fun <T> Flow<T>.toSafeUiFlow(
        fallbackFlow: Flow<T>? = null,
        errorMsg: String,
        isEmpty: (T) -> Boolean = { false }
    ): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it, fromCache = false) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, errorMsg, rootError)
                if (fallbackFlow != null) {
                    fallbackFlow.collect { cached ->
                        if (isEmpty(cached)) {
                            emit(UiState.Error(rootError.message ?: errorMsg))
                        } else {
                            emit(UiState.Success(cached, fromCache = true))
                        }
                    }
                } else {
                    emit(UiState.Error(rootError.message ?: errorMsg))
                }
            }

    private fun <T> Flow<T>.toSafeUiState(
        fallbackFlow: Flow<T>? = null,
        errorMsg: String,
        isEmpty: (T) -> Boolean = { false }
    ): StateFlow<UiState<T>> =
        toSafeUiFlow(fallbackFlow = fallbackFlow, errorMsg = errorMsg, isEmpty = isEmpty)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val appSettings: StateFlow<AppSettings?> = catalogRepo.observeAppSettings()
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val countries: StateFlow<List<Country>> = catalogRepo.observeCountries()
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val regions: StateFlow<List<Region>> = preferences
        .map { it.countryId }
        .distinctUntilChanged()
        .flatMapLatest { countryId -> catalogRepo.observeRegions(countryId) }
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val categoriesState: StateFlow<UiState<List<Category>>> = catalogRepo.observeCategories()
        .toSafeUiState(
            fallbackFlow = catalogRepo.observeCachedCategories(),
            errorMsg = "Failed to load categories",
            isEmpty = { it.isEmpty() }
        )

    val banners: StateFlow<List<HomepageBanner>> = preferences
        .map { it.countryId }
        .distinctUntilChanged()
        .flatMapLatest { countryId -> catalogRepo.observeBanners(countryId) }
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val storesState: StateFlow<UiState<List<Store>>> = preferences
        .map { it.countryId }
        .distinctUntilChanged()
        .flatMapLatest { countryId ->
            catalogRepo.observeStores(countryId)
                .toSafeUiFlow(
                    fallbackFlow = catalogRepo.observeCachedStores(countryId),
                    errorMsg = "Failed to load stores",
                    isEmpty = { it.isEmpty() }
                )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val offersState: StateFlow<UiState<List<Offer>>> = preferences
        .map { it.countryId }
        .distinctUntilChanged()
        .flatMapLatest { countryId ->
            catalogRepo.observePublishedOffers(countryId)
                .toSafeUiFlow(
                    fallbackFlow = catalogRepo.observeCachedOffers(countryId),
                    errorMsg = "Failed to load offers",
                    isEmpty = { it.isEmpty() }
                )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val flyersState: StateFlow<UiState<List<Flyer>>> = preferences
        .map { it.countryId }
        .distinctUntilChanged()
        .flatMapLatest { countryId ->
            catalogRepo.observeActiveFlyers(countryId)
                .toSafeUiFlow(errorMsg = "Failed to load flyers")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val couponsState: StateFlow<UiState<List<Coupon>>> = preferences
        .map { it.countryId }
        .distinctUntilChanged()
        .flatMapLatest { countryId ->
            catalogRepo.observeActiveCoupons(countryId)
                .toSafeUiFlow(errorMsg = "Failed to load coupons")
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfile: StateFlow<UserProfile?> = userRepo.observeUserProfile(currentUserId)
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val favourites: StateFlow<List<Favourite>> = userRepo.observeFavourites(currentUserId)
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val shoppingLists: StateFlow<List<ShoppingList>> = userRepo.observeShoppingLists(currentUserId)
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = combine(
        userRepo.observeUserNotifications(currentUserId).catch { emit(emptyList()) },
        userRepo.observeBroadcastNotifications().catch { emit(emptyList()) }
    ) { personal, broadcast ->
        (personal + broadcast).distinctBy { it.id }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminRole: StateFlow<AdminRole> = adminRepo.observeMyAdminRecord(currentUserId)
        .map { record ->
            if (record != null && record.active) {
                AdminRole.fromRaw(record.role)
            } else if (adminRepo.isBootstrapSuperAdminEmail()) {
                AdminRole.SUPER_ADMIN
            } else {
                AdminRole.CUSTOMER
            }
        }
        .catch { error ->
            if (error is CancellationException &&
                generateSequence<Throwable>(error) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw error
            emit(if (adminRepo.isBootstrapSuperAdminEmail()) AdminRole.SUPER_ADMIN else AdminRole.CUSTOMER)
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            if (adminRepo.isBootstrapSuperAdminEmail()) AdminRole.SUPER_ADMIN else AdminRole.CUSTOMER
        )

    init {
        viewModelScope.launch {
            val prefs = prefsStore.currentPreferences()
            userRepo.ensureUserProfile(
                preferredLanguage = prefs.language.code,
                preferredCountryId = prefs.countryId,
                preferredRegionId = prefs.regionId
            )
            if (adminRepo.isBootstrapSuperAdminEmail()) {
                adminRepo.claimBootstrapSuperAdmin()
            }
            syncFcmToken(prefs.pendingFcmToken)
        }

        // Automatically keep local DataStore & FCM topic subscriptions synchronized
        // with user country, notification preferences, and followed favourite stores.
        viewModelScope.launch {
            combine(
                preferences.map { it.countryId }.distinctUntilChanged(),
                userProfile,
                favourites
            ) { countryId, profile, favList ->
                val notifPrefs = if (profile != null) {
                    NotificationPreferences(
                        newOffers = profile.notifyNewOffers,
                        promotions = profile.notifyPromotions,
                        flyers = profile.notifyFlyers,
                        favStores = profile.notifyFavStores,
                        expiring = profile.notifyExpiring,
                        coupons = profile.notifyCoupons,
                        announcements = profile.notifyAnnouncements
                    )
                } else {
                    prefsStore.currentPreferences().notificationPrefs
                }
                val favStoreIds = favList
                    .filter { it.targetType == FavouriteType.STORE.name }
                    .map { it.targetId }
                    .toSet()
                Triple(countryId, notifPrefs, favStoreIds)
            }
                .distinctUntilChanged()
                .collectLatest { (countryId, notifPrefs, favStoreIds) ->
                    prefsStore.setNotificationPreferences(notifPrefs)
                    prefsStore.setFavouriteStoreIds(favStoreIds)
                    _subscribedTopics.value = topicManager.syncSubscriptions(
                        countryId = countryId,
                        prefs = notifPrefs,
                        favouriteStoreIds = favStoreIds
                    )
                }
        }
    }

    private suspend fun syncFcmToken(pendingToken: String?) {
        val token = pendingToken?.takeIf { it.isNotBlank() }
            ?: topicManager.fetchRegistrationToken()
        if (!token.isNullOrBlank()) {
            userRepo.updateFcmToken(token).onSuccess {
                prefsStore.setPendingFcmToken(null)
            }
        }
    }

    fun observeStoreBranches(storeId: String): Flow<List<StoreBranch>> =
        catalogRepo.observeStoreBranches(storeId).catch { emit(emptyList()) }

    fun observeListItems(listId: String): Flow<List<ShoppingListItem>> =
        if (listId.isBlank()) flowOf(emptyList())
        else userRepo.observeShoppingListItems(listId, currentUserId).catch { emit(emptyList()) }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsStore.setLanguage(language)
            userRepo.updatePreferences(language = language.code)
        }
    }

    fun setCountryAndRegion(countryId: String, regionId: String) {
        viewModelScope.launch {
            prefsStore.setCountryAndRegion(countryId, regionId)
            userRepo.updatePreferences(countryId = countryId, regionId = regionId)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDarkMode(enabled)
        }
    }

    fun recordOfferViewed(offer: Offer) {
        viewModelScope.launch {
            prefsStore.recordRecentlyViewed(offer.id)
            catalogRepo.recordOfferAnalytics(offer.countryId, "totalViews")
        }
    }

    fun recordOfferClick(offer: Offer) {
        viewModelScope.launch {
            catalogRepo.recordOfferAnalytics(offer.countryId, "totalClicks")
        }
    }

    fun recordCouponCopy(countryId: String) {
        viewModelScope.launch {
            catalogRepo.recordOfferAnalytics(countryId, "totalCouponCopies")
        }
    }

    fun updateFilter(transform: (OfferFilterState) -> OfferFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun clearFilters() {
        _filterState.value = OfferFilterState()
        _aiSearchState.value = AiSearchUiState.Idle
    }

    fun runAiSearch(query: String) {
        if (query.isBlank()) return
        val prefs = preferences.value
        val countryName = countries.value.firstOrNull { it.id == prefs.countryId }?.nameEn ?: "Qatar"
        val liveOffers = (offersState.value as? UiState.Success)?.data.orEmpty()
        val liveCategories = (categoriesState.value as? UiState.Success)?.data.orEmpty()
        val liveStores = (storesState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _aiSearchState.value = AiSearchUiState.Loading
            try {
                val res = aiRepo.parseNaturalLanguageSearch(
                    query = query,
                    countryName = countryName,
                    isArabic = prefs.language == AppLanguage.AR,
                    liveOffers = liveOffers,
                    categories = liveCategories,
                    stores = liveStores
                )
                res.onSuccess { result ->
                    _aiSearchState.value = AiSearchUiState.Success(result)
                    _filterState.value = _filterState.value.copy(
                        query = result.keywords.firstOrNull() ?: query,
                        categoryId = result.suggestedCategoryId.takeIf { it.isNotBlank() },
                        storeId = result.suggestedStoreId.takeIf { it.isNotBlank() },
                        maxPrice = result.maxPrice,
                        minDiscount = result.minDiscount ?: 0
                    )
                }.onFailure { err ->
                    _aiSearchState.value = AiSearchUiState.Error(err.localizedMessage ?: "AI search failed")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI search timed out", e)
                _aiSearchState.value = AiSearchUiState.Error("Gemini search timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI search failed", e)
                _aiSearchState.value = AiSearchUiState.Error(e.localizedMessage ?: "AI search failed")
            }
        }
    }

    fun runHomeAiRecommendations(goalPrompt: String) {
        val prefs = preferences.value
        val countryName = countries.value.firstOrNull { it.id == prefs.countryId }?.nameEn ?: "Qatar"
        val liveOffers = (offersState.value as? UiState.Success)?.data.orEmpty()
        val liveStores = (storesState.value as? UiState.Success)?.data.orEmpty()
        val favStoreIds = favourites.value
            .filter { it.targetType == FavouriteType.STORE.name }
            .map { it.targetId }
            .toSet()
        val favStoreNames = liveStores
            .filter { it.id in favStoreIds }
            .map { it.nameEn }
        val recentlyViewedTitles = prefs.recentlyViewedIds
            .mapNotNull { id -> liveOffers.firstOrNull { it.id == id }?.titleEn }

        viewModelScope.launch {
            _aiRecommendationsState.value = AiRecommendationsUiState.Loading
            try {
                val res = aiRepo.generateGroundedRecommendations(
                    goalPrompt = goalPrompt,
                    countryName = countryName,
                    isArabic = prefs.language == AppLanguage.AR,
                    liveOffers = liveOffers,
                    favouriteStoreNames = favStoreNames,
                    recentlyViewedTitles = recentlyViewedTitles
                )
                res.onSuccess { result ->
                    _aiRecommendationsState.value = AiRecommendationsUiState.Success(result)
                }.onFailure { err ->
                    _aiRecommendationsState.value = AiRecommendationsUiState.Error(
                        err.localizedMessage ?: "AI recommendations unavailable"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI recommendations timed out", e)
                _aiRecommendationsState.value = AiRecommendationsUiState.Error(
                    "Recommendations timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI recommendations failed", e)
                _aiRecommendationsState.value = AiRecommendationsUiState.Error(
                    e.localizedMessage ?: "AI recommendations failed"
                )
            }
        }
    }

    fun clearHomeAiRecommendations() {
        _aiRecommendationsState.value = AiRecommendationsUiState.Idle
    }

    fun toggleFavourite(
        targetId: String,
        targetType: FavouriteType,
        title: String,
        subtitle: String,
        imageUrl: String
    ) {
        viewModelScope.launch {
            userRepo.toggleFavourite(targetId, targetType, title, subtitle, imageUrl)
                .onSuccess { isNowFavourite ->
                    if (targetType == FavouriteType.STORE) {
                        val currentPrefs = prefsStore.currentPreferences()
                        val updatedStores = if (isNowFavourite) {
                            currentPrefs.favouriteStoreIds + targetId
                        } else {
                            currentPrefs.favouriteStoreIds - targetId
                        }
                        prefsStore.setFavouriteStoreIds(updatedStores)
                        topicManager.updateStoreSubscription(
                            storeId = targetId,
                            isFollowing = isNowFavourite,
                            favStoresEnabled = currentPrefs.notificationPrefs.favStores
                        )
                        _actionMessage.value = if (isNowFavourite) {
                            "Following $title — store deal alerts enabled"
                        } else {
                            "Unfollowed $title"
                        }
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun updateProfile(displayName: String, phone: String?) {
        viewModelScope.launch {
            userRepo.updateProfileDetails(displayName, phone)
                .onSuccess { _actionMessage.value = "Profile saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun updateNotificationPrefs(
        newOffers: Boolean,
        promotions: Boolean,
        flyers: Boolean,
        favStores: Boolean,
        expiring: Boolean,
        coupons: Boolean,
        announcements: Boolean
    ) {
        viewModelScope.launch {
            val updated = NotificationPreferences(
                newOffers = newOffers,
                promotions = promotions,
                flyers = flyers,
                favStores = favStores,
                expiring = expiring,
                coupons = coupons,
                announcements = announcements
            )
            prefsStore.setNotificationPreferences(updated)
            val currentPrefs = prefsStore.currentPreferences()
            _subscribedTopics.value = topicManager.syncSubscriptions(
                countryId = currentPrefs.countryId,
                prefs = updated,
                favouriteStoreIds = currentPrefs.favouriteStoreIds
            )
            userRepo.updateNotificationPreferences(
                newOffers, promotions, flyers, favStores, expiring, coupons, announcements
            ).onSuccess {
                _actionMessage.value = "Notification preferences & FCM topics updated"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save"
            }
        }
    }

    fun createShoppingList(title: String) {
        viewModelScope.launch {
            userRepo.createShoppingList(title)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not create list" }
        }
    }

    fun deleteShoppingList(listId: String) {
        viewModelScope.launch {
            userRepo.deleteShoppingList(listId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun addListItem(listId: String, name: String, qty: String, storeName: String) {
        viewModelScope.launch {
            userRepo.addShoppingListItem(listId, name, qty, storeName)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not add item" }
        }
    }

    fun toggleListItem(listId: String, item: ShoppingListItem) {
        viewModelScope.launch {
            userRepo.toggleShoppingListItem(listId, item)
        }
    }

    fun deleteListItem(listId: String, item: ShoppingListItem) {
        viewModelScope.launch {
            userRepo.deleteShoppingListItem(listId, item)
        }
    }

    fun suggestSmartShoppingItems(listTitle: String, existingItems: List<String>) {
        val isArabic = preferences.value.language == AppLanguage.AR
        viewModelScope.launch {
            _smartListSuggestions.value = UiState.Loading
            aiRepo.suggestShoppingListItems(listTitle, existingItems, isArabic)
                .onSuccess { _smartListSuggestions.value = UiState.Success(it) }
                .onFailure { _smartListSuggestions.value = UiState.Error(it.localizedMessage ?: "AI suggestion failed") }
        }
    }

    fun clearSmartListSuggestions() {
        _smartListSuggestions.value = null
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            userRepo.markNotificationRead(notifId)
        }
    }

    fun submitBusinessProposal(type: String, title: String, notes: String) {
        val countryId = preferences.value.countryId
        viewModelScope.launch {
            userRepo.submitBusinessProposal(type, title, countryId, notes)
                .onSuccess { _actionMessage.value = "Submission sent for moderator review" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Submission failed" }
        }
    }

    fun seedStarterCatalog() {
        viewModelScope.launch {
            _isSeeding.value = true
            adminRepo.claimBootstrapSuperAdmin()
            adminRepo.seedInitialQatarCatalog()
                .onSuccess { _actionMessage.value = "Qatar & GCC catalog initialized in Firestore" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Seed failed" }
            _isSeeding.value = false
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
