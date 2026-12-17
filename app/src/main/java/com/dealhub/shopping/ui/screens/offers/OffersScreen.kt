package com.dealhub.shopping.ui.screens.offers

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Region
import com.dealhub.shopping.data.models.ShoppingList
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.OfferProductCard
import com.dealhub.shopping.ui.components.SkeletonOffersRow
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.ui.theme.SuccessGreen
import com.dealhub.shopping.ui.theme.SuccessGreenContainer
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.daysRemaining
import com.dealhub.shopping.utils.formatExpiryDate
import com.dealhub.shopping.utils.formatPrice
import com.dealhub.shopping.utils.openExternalUrl
import com.dealhub.shopping.utils.shareText
import com.dealhub.shopping.viewmodels.OfferFilterState
import com.dealhub.shopping.viewmodels.OfferSortOption
import com.dealhub.shopping.viewmodels.UiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OffersScreen(
    isArabic: Boolean,
    selectedRegionId: String,
    offersState: UiState<List<Offer>>,
    categories: List<Category>,
    stores: List<Store>,
    filterState: OfferFilterState,
    favouriteIds: Set<String>,
    onUpdateFilter: ((OfferFilterState) -> OfferFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onOfferClick: (Offer) -> Unit,
    onToggleFavourite: (Offer) -> Unit,
    onOpenStores: () -> Unit,
    onOpenCoupons: () -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var showFilterSheet by remember { mutableStateOf(false) }

    val activeFilterCount = remember(filterState) {
        var count = 0
        if (filterState.categoryId != null) count++
        if (filterState.storeId != null) count++
        if (filterState.featuredOnly) count++
        if (filterState.expiringOnly) count++
        if (filterState.minDiscount > 0) count++
        if (filterState.maxPrice != null) count++
        count
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("offers_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = adaptive.maxContentWidth)
                .fillMaxSize()
        ) {
            // Persistent left filter rail on Desktop / Large Tablet (>= 840.dp)
            if (adaptive.isExpanded) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .width(284.dp)
                        .fillMaxHeight()
                        .padding(start = adaptive.horizontalPadding, top = 12.dp, bottom = 12.dp)
                        .testTag("offers_filter_sidebar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(strings.filterTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            if (activeFilterCount > 0) {
                                TextButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(strings.clearFilters)
                                }
                            }
                        }

                        HorizontalDivider()

                        OfferFilterControlsBody(
                            isArabic = isArabic,
                            categories = categories,
                            stores = stores,
                            filterState = filterState,
                            onUpdateFilter = onUpdateFilter,
                            onClearFilters = onClearFilters,
                            isInlineSidebar = true
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                // Quick Filter & Navigation Bar
                LazyRow(
                    contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!adaptive.isExpanded) {
                        item {
                            FilterChip(
                                selected = activeFilterCount > 0 || showFilterSheet,
                                onClick = { showFilterSheet = true },
                                label = {
                                    Text(
                                        if (activeFilterCount > 0) "${strings.filterTitle} ($activeFilterCount)"
                                        else strings.filterTitle
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("offers_filter_button")
                            )
                        }
                    }
                    item {
                        FilterChip(
                            selected = !filterState.featuredOnly && !filterState.expiringOnly && filterState.sortOption == OfferSortOption.LATEST,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(featuredOnly = false, expiringOnly = false, sortOption = OfferSortOption.LATEST)
                                }
                            },
                            label = { Text(strings.latestOffers) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.sortOption == OfferSortOption.HIGHEST_DISCOUNT,
                            onClick = { onUpdateFilter { it.copy(sortOption = OfferSortOption.HIGHEST_DISCOUNT) } },
                            label = { Text(strings.bestDiscounts) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.featuredOnly,
                            onClick = { onUpdateFilter { it.copy(featuredOnly = !it.featuredOnly) } },
                            label = { Text(strings.featuredLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.expiringOnly,
                            onClick = { onUpdateFilter { it.copy(expiringOnly = !it.expiringOnly) } },
                            label = { Text(strings.expiringSoon) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenStores,
                            label = { Text(strings.storesTitle) },
                            leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenCoupons,
                            label = { Text(strings.couponsTitle) },
                            leadingIcon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                when (offersState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize().padding(top = 16.dp)) { SkeletonOffersRow() }
                    is UiState.Error -> ErrorStateView(offersState.message)
                    is UiState.Success -> {
                        val now = System.currentTimeMillis()
                        val filtered = offersState.data.filter { offer ->
                            val matchesRegion = offer.regionIds.isEmpty() || selectedRegionId.isBlank() || offer.regionIds.contains(selectedRegionId)
                            val matchesCategory = filterState.categoryId == null || offer.categoryId == filterState.categoryId
                            val matchesStore = filterState.storeId == null || offer.storeId == filterState.storeId
                            val matchesFeatured = !filterState.featuredOnly || offer.featured
                            val matchesExpiring = !filterState.expiringOnly || (offer.expiresAtMillis - now) <= 3 * 86_400_000L
                            val matchesDiscount = offer.discountPercent >= filterState.minDiscount
                            val matchesPrice = filterState.maxPrice == null || offer.discountedPrice <= filterState.maxPrice
                            matchesRegion && matchesCategory && matchesStore && matchesFeatured && matchesExpiring && matchesDiscount && matchesPrice
                        }.let { list ->
                            when (filterState.sortOption) {
                                OfferSortOption.LATEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                                OfferSortOption.LOWEST_PRICE -> list.sortedBy { it.discountedPrice }
                                OfferSortOption.HIGHEST_PRICE -> list.sortedByDescending { it.discountedPrice }
                                OfferSortOption.HIGHEST_DISCOUNT -> list.sortedByDescending { it.discountPercent }
                            }
                        }

                        // Result summary bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = adaptive.horizontalPadding, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${filtered.size} ${strings.dealsFoundSuffix}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("offers_results_count")
                            )
                            if (activeFilterCount > 0) {
                                TextButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(strings.clearFilters)
                                }
                            }
                        }

                        if (filtered.isEmpty()) {
                            EmptyStateView(
                                title = strings.emptyTitle,
                                subtitle = strings.emptySubtitle,
                                actionLabel = strings.clearFilters,
                                onAction = onClearFilters
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(adaptive.gridMinCardWidth),
                                contentPadding = PaddingValues(
                                    horizontal = adaptive.horizontalPadding,
                                    vertical = 12.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { offer ->
                                    OfferProductCard(
                                        offer = offer,
                                        isArabic = isArabic,
                                        isFavourite = favouriteIds.contains(offer.id),
                                        onToggleFavourite = { onToggleFavourite(offer) },
                                        onClick = { onOfferClick(offer) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.filterTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            onClearFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(strings.clearFilters)
                    }
                }

                OfferFilterControlsBody(
                    isArabic = isArabic,
                    categories = categories,
                    stores = stores,
                    filterState = filterState,
                    onUpdateFilter = onUpdateFilter,
                    onClearFilters = onClearFilters,
                    isInlineSidebar = false,
                    onDone = { showFilterSheet = false }
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfferFilterControlsBody(
    isArabic: Boolean,
    categories: List<Category>,
    stores: List<Store>,
    filterState: OfferFilterState,
    onUpdateFilter: ((OfferFilterState) -> OfferFilterState) -> Unit,
    onClearFilters: () -> Unit,
    isInlineSidebar: Boolean,
    onDone: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var discountSlider by remember(filterState.minDiscount) { mutableFloatStateOf(filterState.minDiscount.toFloat()) }
    var maxPriceSlider by remember(filterState.maxPrice) { mutableFloatStateOf((filterState.maxPrice ?: 5000.0).toFloat()) }

    // Sort Options
    Text(
        text = if (isArabic) "الترتيب حسب" else "Sort By",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            OfferSortOption.LATEST to strings.sortLatest,
            OfferSortOption.LOWEST_PRICE to strings.sortLowestPrice,
            OfferSortOption.HIGHEST_PRICE to strings.sortHighestPrice,
            OfferSortOption.HIGHEST_DISCOUNT to strings.sortHighestDiscount
        ).forEach { (opt, label) ->
            FilterChip(
                selected = filterState.sortOption == opt,
                onClick = { onUpdateFilter { it.copy(sortOption = opt) } },
                label = { Text(label) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    // Discount slider
    Text("${strings.bestDiscounts}: >= ${discountSlider.toInt()}%", style = MaterialTheme.typography.labelLarge)
    Slider(
        value = discountSlider,
        onValueChange = {
            discountSlider = it
            if (isInlineSidebar) {
                onUpdateFilter { f -> f.copy(minDiscount = it.toInt()) }
            }
        },
        valueRange = 0f..80f
    )

    // Max price slider
    val priceDisplay = if (maxPriceSlider >= 4950f) strings.allLabel else "<= ${maxPriceSlider.toInt()}"
    Text(
        text = if (isArabic) "الحد الأقصى للسعر: $priceDisplay" else "Max Price: $priceDisplay",
        style = MaterialTheme.typography.labelLarge
    )
    Slider(
        value = maxPriceSlider,
        onValueChange = {
            maxPriceSlider = it
            if (isInlineSidebar) {
                onUpdateFilter { f -> f.copy(maxPrice = if (it >= 4950f) null else it.toDouble()) }
            }
        },
        valueRange = 50f..5000f
    )

    // Categories
    Text(strings.navCategories, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = filterState.categoryId == null,
            onClick = { onUpdateFilter { it.copy(categoryId = null) } },
            label = { Text(strings.allLabel) },
            modifier = Modifier.heightIn(min = 48.dp)
        )
        categories.forEach { cat ->
            FilterChip(
                selected = filterState.categoryId == cat.id,
                onClick = {
                    onUpdateFilter { it.copy(categoryId = if (it.categoryId == cat.id) null else cat.id) }
                },
                label = { Text(cat.localizedName(isArabic)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    // Stores
    Text(strings.storesTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = filterState.storeId == null,
            onClick = { onUpdateFilter { it.copy(storeId = null) } },
            label = { Text(strings.allLabel) },
            modifier = Modifier.heightIn(min = 48.dp)
        )
        stores.forEach { store ->
            FilterChip(
                selected = filterState.storeId == store.id,
                onClick = {
                    onUpdateFilter { it.copy(storeId = if (it.storeId == store.id) null else store.id) }
                },
                label = { Text(store.localizedName(isArabic)) },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }

    if (!isInlineSidebar) {
        Button(
            onClick = {
                onUpdateFilter {
                    it.copy(
                        minDiscount = discountSlider.toInt(),
                        maxPrice = if (maxPriceSlider >= 4950f) null else maxPriceSlider.toDouble()
                    )
                }
                onDone()
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(strings.saveLabel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfferDetailScreen(
    offer: Offer,
    isArabic: Boolean,
    regions: List<Region>,
    isFavourite: Boolean,
    shoppingLists: List<ShoppingList>,
    onViewed: () -> Unit,
    onExternalClick: () -> Unit,
    onToggleFavourite: () -> Unit,
    onOpenStore: (String) -> Unit,
    onAddToShoppingList: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    val scope = rememberCoroutineScope()
    var showListPicker by remember { mutableStateOf(false) }

    LaunchedEffect(offer.id) {
        onViewed()
    }

    val images = offer.imageUrls.ifEmpty { listOf("") }
    val pagerState = rememberPagerState(pageCount = { images.size })
    val savingsAmount = (offer.originalPrice - offer.discountedPrice).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(offer.localizedStoreName(isArabic), maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavourite) {
                        Icon(
                            imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favourite",
                            tint = if (isFavourite) OrangeAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = {
                        shareText(
                            context,
                            offer.localizedTitle(isArabic),
                            "${offer.localizedTitle(isArabic)} — ${formatPrice(offer.discountedPrice, offer.currency, isArabic)} at ${offer.localizedStoreName(isArabic)}"
                        )
                    }) {
                        Icon(Icons.Default.Share, contentDescription = strings.share)
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1140.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(adaptive.horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                if (adaptive.isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OfferGalleryBox(
                                images = images,
                                pagerState = pagerState,
                                offer = offer,
                                isArabic = isArabic,
                                offSuffix = strings.offSuffix,
                                height = 340.dp
                            )
                            if (images.size > 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(images.indices.toList()) { idx ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                width = if (pagerState.currentPage == idx) 2.dp else 1.dp,
                                                color = if (pagerState.currentPage == idx) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline
                                            ),
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                                        ) {
                                            AsyncImage(
                                                model = images[idx],
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OfferInfoPanel(
                                offer = offer,
                                isArabic = isArabic,
                                savingsAmount = savingsAmount,
                                regions = regions,
                                onOpenStore = { onOpenStore(offer.storeId) },
                                onAddToList = { showListPicker = true },
                                onVisitOffer = {
                                    onExternalClick()
                                    openExternalUrl(context, offer.externalUrl)
                                }
                            )
                        }
                    }
                } else {
                    OfferGalleryBox(
                        images = images,
                        pagerState = pagerState,
                        offer = offer,
                        isArabic = isArabic,
                        offSuffix = strings.offSuffix,
                        height = 260.dp
                    )
                    OfferInfoPanel(
                        offer = offer,
                        isArabic = isArabic,
                        savingsAmount = savingsAmount,
                        regions = regions,
                        onOpenStore = { onOpenStore(offer.storeId) },
                        onAddToList = { showListPicker = true },
                        onVisitOffer = {
                            onExternalClick()
                            openExternalUrl(context, offer.externalUrl)
                        }
                    )
                }
            }
        }
    }

    if (showListPicker) {
        AlertDialog(
            onDismissRequest = { showListPicker = false },
            title = { Text(strings.shoppingLists) },
            text = {
                if (shoppingLists.isEmpty()) {
                    Text(if (isArabic) "أنشئ قائمة تسوق أولاً من حسابك." else "Create a shopping list first from Shopping Lists.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shoppingLists.forEach { list ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddToShoppingList(list.id, offer.localizedTitle(isArabic), offer.localizedStoreName(isArabic))
                                        showListPicker = false
                                    }
                            ) {
                                Text(list.title, modifier = Modifier.padding(14.dp), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showListPicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }
}

@Composable
private fun OfferGalleryBox(
    images: List<String>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    offer: Offer,
    isArabic: Boolean,
    offSuffix: String,
    height: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
            val url = images[idx]
            if (url.isNotBlank()) {
                AsyncImage(
                    model = url,
                    contentDescription = offer.localizedTitle(isArabic),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
        if (offer.discountPercent > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                color = OrangeAccent,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    "-${offer.discountPercent}% $offSuffix",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        if (images.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(images.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (pagerState.currentPage == i) Color.White else Color.White.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
private fun OfferInfoPanel(
    offer: Offer,
    isArabic: Boolean,
    savingsAmount: Double,
    regions: List<Region>,
    onOpenStore: () -> Unit,
    onAddToList: () -> Unit,
    onVisitOffer: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = offer.localizedTitle(isArabic),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = formatPrice(offer.discountedPrice, offer.currency, isArabic),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            if (offer.originalPrice > offer.discountedPrice) {
                Text(
                    text = formatPrice(offer.originalPrice, offer.currency, isArabic),
                    style = MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.LineThrough),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (savingsAmount >= 1.0) {
                Surface(color = SuccessGreenContainer, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = "${strings.saveAmountPrefix} ${formatPrice(savingsAmount, offer.currency, isArabic)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SuccessGreen,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(18.dp))
                    val daysLeft = daysRemaining(offer.expiresAtMillis)
                    Text(
                        text = "${strings.validUntilLabel}: ${formatExpiryDate(offer.expiresAtMillis, isArabic)} ($daysLeft d)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                val regionNames = offer.regionIds.mapNotNull { rid ->
                    regions.firstOrNull { it.id == rid }?.localizedName(isArabic)
                }
                if (regionNames.isNotEmpty()) {
                    Text(
                        text = "${strings.regionLabel}: ${regionNames.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenStore),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(offer.localizedStoreName(isArabic), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                        }
                        if (offer.brandName.isNotBlank()) {
                            Text(offer.brandName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text(strings.viewDetails, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelLarge)
            }
        }

        Text(
            text = offer.localizedDescription(isArabic).ifBlank { offer.localizedTitle(isArabic) },
            style = MaterialTheme.typography.bodyLarge
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onAddToList,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.addItem, maxLines = 1)
            }
            if (offer.externalUrl.isNotBlank()) {
                Button(
                    onClick = onVisitOffer,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.openStoreLink, maxLines = 1)
                }
            }
        }
    }
}
