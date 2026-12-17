package com.dealhub.shopping.ui.screens.stores

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.StoreBranch
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.OfferProductCard
import com.dealhub.shopping.ui.components.SkeletonOffersRow
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.openExternalUrl
import com.dealhub.shopping.viewmodels.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoresDirectoryScreen(
    isArabic: Boolean,
    storesState: UiState<List<Store>>,
    favouriteStoreIds: Set<String>,
    onStoreClick: (Store) -> Unit,
    onToggleFavouriteStore: (Store) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var query by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.storesTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    .widthIn(max = adaptive.maxContentWidth)
                    .fillMaxSize()
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchHint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = adaptive.horizontalPadding, vertical = 12.dp)
                )

                when (storesState) {
                    is UiState.Loading -> SkeletonOffersRow()
                    is UiState.Error -> ErrorStateView(storesState.message)
                    is UiState.Success -> {
                        val filtered = storesState.data.filter {
                            query.isBlank() ||
                                it.nameEn.contains(query, ignoreCase = true) ||
                                it.nameAr.contains(query, ignoreCase = true)
                        }
                        if (filtered.isEmpty()) {
                            EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(if (adaptive.isTabletOrDesktop) 310.dp else 280.dp),
                                contentPadding = PaddingValues(
                                    horizontal = adaptive.horizontalPadding,
                                    vertical = 8.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filtered, key = { it.id }) { store ->
                                    val isFav = favouriteStoreIds.contains(store.id)
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { onStoreClick(store) }
                                            .testTag("store_card_${store.id}"),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (store.logoUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = store.logoUrl,
                                                    contentDescription = store.localizedName(isArabic),
                                                    modifier = Modifier
                                                        .size(58.dp)
                                                        .clip(CircleShape),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.size(58.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Default.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(
                                                        store.localizedName(isArabic),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                                                }
                                                Text(
                                                    store.localizedAddress(isArabic),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    store.openingHours,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            IconButton(onClick = { onToggleFavouriteStore(store) }) {
                                                Icon(
                                                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                                    contentDescription = strings.followStore,
                                                    tint = if (isFav) OrangeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreDetailScreen(
    store: Store,
    branches: List<StoreBranch>,
    offers: List<Offer>,
    flyers: List<Flyer>,
    coupons: List<Coupon>,
    isArabic: Boolean,
    isFollowing: Boolean,
    favouriteOfferIds: Set<String>,
    onToggleFollow: () -> Unit,
    onToggleFavouriteOffer: (Offer) -> Unit,
    onOfferClick: (Offer) -> Unit,
    onFlyerClick: (Flyer) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    val storeOffers = offers.filter { it.storeId == store.id }
    val storeFlyers = flyers.filter { it.storeId == store.id }
    val storeCoupons = coupons.filter { it.storeId == store.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(store.localizedName(isArabic)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = adaptive.maxContentWidth)
                    .fillMaxSize()
                    .testTag("store_detail_screen"),
                contentPadding = PaddingValues(adaptive.horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                if (store.logoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = store.logoUrl,
                                        contentDescription = store.localizedName(isArabic),
                                        modifier = Modifier.size(72.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(72.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(34.dp))
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(store.localizedName(isArabic), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                        Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        store.localizedDescription(isArabic),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Quick Metrics Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StoreMetricPill(storeOffers.size.toString(), strings.activeOffers, Modifier.weight(1f))
                                StoreMetricPill(storeFlyers.size.toString(), strings.navFlyers, Modifier.weight(1f))
                                StoreMetricPill(storeCoupons.size.toString(), strings.couponsTitle, Modifier.weight(1f))
                                StoreMetricPill(branches.size.toString(), strings.branches, Modifier.weight(1f))
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(store.localizedAddress(isArabic), style = MaterialTheme.typography.bodyMedium)
                            }
                            if (store.phone.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Text(store.phone, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = OrangeAccent)
                                Text("${strings.openingHours}: ${store.openingHours}", style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onToggleFollow,
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFollowing) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                ) {
                                    Icon(if (isFollowing) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isFollowing) strings.followingStore else strings.followStore, maxLines = 1)
                                }
                                if (store.website.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { openExternalUrl(context, store.website) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "الموقع" else "Website", maxLines = 1)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        openExternalUrl(context, "https://maps.google.com/?q=${store.latitude},${store.longitude}")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isArabic) "الخريطة" else "Map", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (branches.isNotEmpty()) {
                    item {
                        Text(strings.branches, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    items(branches, key = { it.id }) { branch ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(branch.localizedName(isArabic), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(branch.localizedAddress(isArabic), style = MaterialTheme.typography.bodySmall)
                                Text("${branch.openingHours} • ${branch.phone}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (storeOffers.isNotEmpty()) {
                    item {
                        Text(strings.activeOffers, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        if (adaptive.isTabletOrDesktop) {
                            val cols = adaptive.dealColumns
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                storeOffers.chunked(cols).forEach { rowOffers ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                                        rowOffers.forEach { offer ->
                                            OfferProductCard(
                                                offer = offer,
                                                isArabic = isArabic,
                                                isFavourite = favouriteOfferIds.contains(offer.id),
                                                onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                                onClick = { onOfferClick(offer) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(cols - rowOffers.size) { Spacer(Modifier.weight(1f)) }
                                    }
                                }
                            }
                        } else {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(storeOffers, key = { it.id }) { offer ->
                                    OfferProductCard(
                                        offer = offer,
                                        isArabic = isArabic,
                                        isFavourite = favouriteOfferIds.contains(offer.id),
                                        onToggleFavourite = { onToggleFavouriteOffer(offer) },
                                        onClick = { onOfferClick(offer) },
                                        modifier = Modifier.width(190.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (storeFlyers.isNotEmpty()) {
                    item {
                        Text(strings.latestFlyers, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(storeFlyers, key = { it.id }) { flyer ->
                                Card(
                                    modifier = Modifier
                                        .width(180.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onFlyerClick(flyer) },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Column {
                                        AsyncImage(
                                            model = flyer.coverImageUrl,
                                            contentDescription = flyer.localizedTitle(isArabic),
                                            modifier = Modifier.fillMaxWidth().height(130.dp),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            flyer.localizedTitle(isArabic),
                                            modifier = Modifier.padding(10.dp),
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (storeCoupons.isNotEmpty()) {
                    item {
                        Text(strings.couponsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    items(storeCoupons, key = { it.id }) { cp ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(cp.localizedDiscount(isArabic), style = MaterialTheme.typography.titleMedium, color = OrangeAccent, fontWeight = FontWeight.Bold)
                                Text(cp.localizedTitle(isArabic), style = MaterialTheme.typography.titleSmall)
                                Text("${cp.code}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreMetricPill(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
