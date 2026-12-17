package com.dealhub.shopping.ui.screens.home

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.HomepageBanner
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.OfferProductCard
import com.dealhub.shopping.ui.components.SectionHeader
import com.dealhub.shopping.ui.components.SkeletonOffersRow
import com.dealhub.shopping.ui.components.categoryIconFor
import com.dealhub.shopping.ui.theme.GoldMetallic
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.ui.theme.TealSecondary
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.formatExpiryDate
import com.dealhub.shopping.viewmodels.AiRecommendationsUiState
import com.dealhub.shopping.viewmodels.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    isArabic: Boolean,
    selectedRegionId: String,
    banners: List<HomepageBanner>,
    categoriesState: UiState<List<Category>>,
    storesState: UiState<List<Store>>,
    offersState: UiState<List<Offer>>,
    flyersState: UiState<List<Flyer>>,
    couponsState: UiState<List<Coupon>>,
    recentlyViewedIds: List<String>,
    favouriteIds: Set<String>,
    appSettings: AppSettings?,
    adminRole: AdminRole,
    isSeeding: Boolean,
    aiRecommendationsState: AiRecommendationsUiState = AiRecommendationsUiState.Idle,
    onRunAiRecommendations: (String) -> Unit = {},
    onClearAiRecommendations: () -> Unit = {},
    onSeedCatalog: () -> Unit,
    onOfferClick: (Offer) -> Unit,
    onToggleFavouriteOffer: (Offer) -> Unit,
    onCategoryClick: (Category) -> Unit,
    onStoreClick: (Store) -> Unit,
    onFlyerClick: (Flyer) -> Unit,
    onCouponClick: () -> Unit,
    onSeeAllOffers: () -> Unit,
    onSeeAllStores: () -> Unit,
    onSeeAllFlyers: () -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    val offers = (offersState as? UiState.Success)?.data.orEmpty()
    val regionFilteredOffers = offers.filter {
        it.regionIds.isEmpty() || selectedRegionId.isBlank() || it.regionIds.contains(selectedRegionId)
    }.ifEmpty { offers }

    val bestDeals = regionFilteredOffers.sortedByDescending { it.discountPercent }.take(8)
    val trendingDeals = regionFilteredOffers.filter { it.trending }.ifEmpty { regionFilteredOffers }.take(8)
    val latestOffers = regionFilteredOffers.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(8)
    val recommended = regionFilteredOffers.filter { it.featured }.ifEmpty { bestDeals }.take(6)
    val recentlyViewed = recentlyViewedIds.mapNotNull { id -> offers.firstOrNull { it.id == id } }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = adaptive.maxContentWidth)
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if ((offersState as? UiState.Success)?.fromCache == true) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = adaptive.horizontalPadding)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.WifiOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(strings.offlineBanner, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (appSettings != null && (appSettings.announcementEn.isNotBlank() || appSettings.announcementAr.isNotBlank())) {
                item {
                    val msg = if (isArabic) appSettings.announcementAr else appSettings.announcementEn
                    if (msg.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = adaptive.horizontalPadding),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            // Empty catalog bootstrap helper for Super Admin
            if (offersState is UiState.Success && offersState.data.isEmpty() && adminRole != AdminRole.CUSTOMER) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = adaptive.horizontalPadding),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isArabic) "قاعدة البيانات فارغة" else "Firestore Catalog Empty",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isArabic) "اضغط لإنشاء بيانات قطر ودول الخليج والفئات والمتاجر والعروض في Firestore." else "Initialize Qatar & GCC countries, 8 Qatar regions, 12 categories, stores, flyers, coupons, and offers in Firestore.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = onSeedCatalog,
                                enabled = !isSeeding,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("seed_catalog_button")
                            ) {
                                if (isSeeding) {
                                    CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text(strings.seedStarterCatalog)
                                }
                            }
                        }
                    }
                }
            }

            // 1. Promotional Hero Banners (adaptive 1-up on mobile, 2-up on tablet/desktop)
            if (banners.isNotEmpty()) {
                item {
                    val pagerState = rememberPagerState(pageCount = { banners.size })
                    val pageSize = if (adaptive.isTabletOrDesktop && banners.size > 1) {
                        PageSize.Fixed(440.dp)
                    } else {
                        PageSize.Fill
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalPager(
                            state = pagerState,
                            pageSize = pageSize,
                            contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                            pageSpacing = 12.dp
                        ) { page ->
                            val banner = banners[page]
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (adaptive.isTabletOrDesktop) 204.dp else 174.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        if (banner.targetType == "FLYERS") onSeeAllFlyers() else onSeeAllOffers()
                                    },
                                shape = RoundedCornerShape(22.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    if (banner.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = banner.imageUrl,
                                            contentDescription = banner.localizedTitle(isArabic),
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        NavyPrimary.copy(alpha = 0.90f),
                                                        TealSecondary.copy(alpha = 0.65f)
                                                    )
                                                )
                                            )
                                            .padding(20.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.align(Alignment.CenterStart),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(color = OrangeAccent, shape = RoundedCornerShape(8.dp)) {
                                                Text(
                                                    text = strings.featuredLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            Text(
                                                text = banner.localizedTitle(isArabic),
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2
                                            )
                                            Text(
                                                text = banner.localizedSubtitle(isArabic),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.White.copy(alpha = 0.92f),
                                                maxLines = 2
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            repeat(banners.size) { index ->
                                val selected = pagerState.currentPage == index
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .size(width = if (selected) 20.dp else 7.dp, height = 7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Quick commercial navigation action pills
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        HomeShortcutPill(
                            icon = Icons.Default.LocalOffer,
                            label = strings.latestOffers,
                            tint = OrangeAccent,
                            onClick = onSeeAllOffers
                        )
                    }
                    item {
                        HomeShortcutPill(
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            label = strings.newDigitalFlyers,
                            tint = TealSecondary,
                            onClick = onSeeAllFlyers
                        )
                    }
                    item {
                        HomeShortcutPill(
                            icon = Icons.Default.Storefront,
                            label = strings.storesTitle,
                            tint = NavyPrimary,
                            onClick = onSeeAllStores
                        )
                    }
                    item {
                        HomeShortcutPill(
                            icon = Icons.Default.ConfirmationNumber,
                            label = strings.couponsTitle,
                            tint = GoldMetallic,
                            onClick = onCouponClick
                        )
                    }
                }
            }

            // 2. Popular Categories
            item {
                SectionHeader(title = strings.popularCategories)
                when (categoriesState) {
                    is UiState.Loading -> SkeletonOffersRow()
                    is UiState.Error -> ErrorStateView(categoriesState.message)
                    is UiState.Success -> {
                        if (categoriesState.data.isEmpty()) {
                            EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                        } else if (adaptive.isTabletOrDesktop) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = adaptive.horizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                categoriesState.data.forEach { cat ->
                                    CategoryTile(
                                        category = cat,
                                        isArabic = isArabic,
                                        onClick = { onCategoryClick(cat) },
                                        modifier = Modifier.width(126.dp)
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(categoriesState.data, key = { it.id }) { cat ->
                                    CategoryTile(
                                        category = cat,
                                        isArabic = isArabic,
                                        onClick = { onCategoryClick(cat) },
                                        modifier = Modifier.width(88.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Today's Best Deals (Multi-col commercial grid on wide, carousel on phone)
            item {
                SectionHeader(
                    title = strings.todaysBestDeals,
                    actionLabel = strings.viewAll,
                    onActionClick = onSeeAllOffers
                )
                when (offersState) {
                    is UiState.Loading -> SkeletonOffersRow()
                    is UiState.Error -> ErrorStateView(offersState.message)
                    is UiState.Success -> {
                        if (bestDeals.isEmpty()) {
                            EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                        } else if (adaptive.isTabletOrDesktop) {
                            val cols = adaptive.dealColumns
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = adaptive.horizontalPadding),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                bestDeals.chunked(cols).forEach { rowOffers ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowOffers.forEach { offer ->
                                            OfferProductCard(
                                                offer = offer,
                                                isArabic = isArabic,
                                                isFavourite = favouriteIds.contains(offer.id),
                                                onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                                onClick = { onOfferClick(offer) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(cols - rowOffers.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(bestDeals, key = { it.id }) { offer ->
                                    OfferProductCard(
                                        offer = offer,
                                        isArabic = isArabic,
                                        isFavourite = favouriteIds.contains(offer.id),
                                        onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                        onClick = { onOfferClick(offer) },
                                        modifier = Modifier.width(190.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Popular Stores
            item {
                SectionHeader(
                    title = strings.popularStores,
                    actionLabel = strings.viewAll,
                    onActionClick = onSeeAllStores
                )
                if (storesState is UiState.Success && storesState.data.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(storesState.data, key = { it.id }) { store ->
                            Card(
                                modifier = Modifier
                                    .width(168.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onStoreClick(store) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (store.logoUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = store.logoUrl,
                                            contentDescription = store.localizedName(isArabic),
                                            modifier = Modifier
                                                .size(60.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(60.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Default.Storefront,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = store.localizedName(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = store.openingHours,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. New Digital Flyers
            if (flyersState is UiState.Success && flyersState.data.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = strings.newDigitalFlyers,
                        actionLabel = strings.viewAll,
                        onActionClick = onSeeAllFlyers
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(flyersState.data, key = { it.id }) { flyer ->
                            Card(
                                modifier = Modifier
                                    .width(184.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onFlyerClick(flyer) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(150.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                    ) {
                                        if (flyer.coverImageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = flyer.coverImageUrl,
                                                contentDescription = flyer.localizedTitle(isArabic),
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp),
                                            color = NavyPrimary.copy(alpha = 0.88f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                                Text("${flyer.pageCount}p", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            flyer.localizedStoreName(isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            flyer.localizedTitle(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${strings.validUntilLabel} ${formatExpiryDate(flyer.validUntilMillis, isArabic)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Trending Products
            if (trendingDeals.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.trendingProducts, actionLabel = strings.viewAll, onActionClick = onSeeAllOffers)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(trendingDeals, key = { "trend_${it.id}" }) { offer ->
                            OfferProductCard(
                                offer = offer,
                                isArabic = isArabic,
                                isFavourite = favouriteIds.contains(offer.id),
                                onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                onClick = { onOfferClick(offer) },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
            }

            // 7. Featured Coupons
            if (couponsState is UiState.Success && couponsState.data.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.featuredCoupons, actionLabel = strings.viewAll, onActionClick = onCouponClick)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(couponsState.data, key = { it.id }) { coupon ->
                            Card(
                                modifier = Modifier
                                    .width(236.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable(onClick = onCouponClick),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.45f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = OrangeAccent, modifier = Modifier.size(18.dp))
                                            Text(
                                                coupon.localizedDiscount(isArabic),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = OrangeAccent,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            coupon.localizedStoreName(isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        coupon.localizedTitle(isArabic),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = coupon.code,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Latest Offers
            if (latestOffers.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.latestOffers, actionLabel = strings.viewAll, onActionClick = onSeeAllOffers)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(latestOffers, key = { "latest_${it.id}" }) { offer ->
                            OfferProductCard(
                                offer = offer,
                                isArabic = isArabic,
                                isFavourite = favouriteIds.contains(offer.id),
                                onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                onClick = { onOfferClick(offer) },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
            }

            // 9. Recommended Products & Grounded Gemini Picks
            item {
                val goalOptions = remember(isArabic) {
                    if (isArabic) {
                        listOf(
                            "أفضل قيمة اليوم",
                            "متاجري المفضلة",
                            "بقالة نهاية الأسبوع",
                            "الإلكترونيات والمنزل"
                        )
                    } else {
                        listOf(
                            "Best Value Today",
                            "Favourite Stores",
                            "Weekend Groceries",
                            "Electronics & Home"
                        )
                    }
                }
                var selectedGoal by remember(isArabic) { mutableStateOf(goalOptions.first()) }
                val aiPicks = (aiRecommendationsState as? AiRecommendationsUiState.Success)
                    ?.result?.recommendedOfferIds
                    ?.mapNotNull { id -> offers.firstOrNull { it.id == id } }
                    .orEmpty()
                val displayedRecommended = if (aiPicks.isNotEmpty()) aiPicks else recommended

                SectionHeader(title = strings.recommendedProducts)

                if (offers.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = adaptive.horizontalPadding)
                            .testTag("home_ai_recommendations_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "ترشيحات Gemini الذكية" else "Gemini Shopping Picks",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (aiRecommendationsState is AiRecommendationsUiState.Success) {
                                    TextButton(
                                        onClick = onClearAiRecommendations,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(strings.resetZoomLabel)
                                    }
                                }
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(goalOptions, key = { it }) { goal ->
                                    AssistChip(
                                        onClick = {
                                            selectedGoal = goal
                                            onRunAiRecommendations(goal)
                                        },
                                        label = { Text(goal) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }

                            when (aiRecommendationsState) {
                                is AiRecommendationsUiState.Idle -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isArabic) {
                                                "احصل على ترشيحات مخصصة من العروض الحقيقية بالمتاجر."
                                            } else {
                                                "Get tailored deal picks grounded strictly in live Firestore store offers."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                                        )
                                        Button(
                                            onClick = { onRunAiRecommendations(selectedGoal) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("home_ai_recommend_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isArabic) "اسأل Gemini" else "Ask Gemini")
                                        }
                                    }
                                }
                                is AiRecommendationsUiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text(
                                            text = if (isArabic) "جاري تحليل العروض الموثقة..." else "Personalizing picks from verified deals...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                                is AiRecommendationsUiState.Error -> {
                                    ErrorStateView(
                                        message = aiRecommendationsState.message,
                                        onRetry = { onRunAiRecommendations(selectedGoal) }
                                    )
                                }
                                is AiRecommendationsUiState.Success -> {
                                    Text(
                                        text = aiRecommendationsState.result.summary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (aiRecommendationsState.result.focusTags.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            aiRecommendationsState.result.focusTags.forEach { tag ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Verified,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (isArabic) {
                                                "الأسعار والخصومات معتمدة مباشرة من المتاجر"
                                            } else {
                                                "Prices & discounts shown below are verified directly from Firestore"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (displayedRecommended.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.testTag("home_ai_recommendations_row"),
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayedRecommended, key = { "rec_${it.id}" }) { offer ->
                            OfferProductCard(
                                offer = offer,
                                isArabic = isArabic,
                                isFavourite = favouriteIds.contains(offer.id),
                                onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                onClick = { onOfferClick(offer) },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
            }

            // 10. Recently Viewed Products
            if (recentlyViewed.isNotEmpty()) {
                item {
                    SectionHeader(title = strings.recentlyViewed)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyViewed, key = { "recent_${it.id}" }) { offer ->
                            OfferProductCard(
                                offer = offer,
                                isArabic = isArabic,
                                isFavourite = favouriteIds.contains(offer.id),
                                onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                onClick = { onOfferClick(offer) },
                                modifier = Modifier.width(190.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        shadowElevation = 1.dp,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(shape = CircleShape, color = tint.copy(alpha = 0.14f), modifier = Modifier.size(28.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CategoryTile(
    category: Category,
    isArabic: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = categoryIconFor(category.iconKey),
                        contentDescription = category.localizedName(isArabic),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = category.localizedName(isArabic),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
