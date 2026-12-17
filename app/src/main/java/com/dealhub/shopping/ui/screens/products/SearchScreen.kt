package com.dealhub.shopping.ui.screens.products

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.OfferProductCard
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.viewmodels.AiSearchUiState
import com.dealhub.shopping.viewmodels.OfferFilterState
import com.dealhub.shopping.viewmodels.OfferSortOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    isArabic: Boolean,
    offers: List<Offer>,
    categories: List<Category>,
    stores: List<Store> = emptyList(),
    filterState: OfferFilterState,
    aiSearchState: AiSearchUiState,
    favouriteIds: Set<String>,
    onUpdateFilter: ((OfferFilterState) -> OfferFilterState) -> Unit,
    onRunAiSearch: (String) -> Unit,
    onClearFilters: () -> Unit,
    onOfferClick: (Offer) -> Unit,
    onToggleFavourite: (Offer) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var query by remember(filterState.query) { mutableStateOf(filterState.query) }
    var useAi by remember { mutableStateOf(false) }

    val quickPrompts = remember(isArabic) {
        if (isArabic) {
            listOf(
                "عروض تلفزيونات 4K",
                "مقاضي البقالة الأسبوعية",
                "تخفيضات 30% فأكثر",
                "أجهزة منزلية بأقل من 1500"
            )
        } else {
            listOf(
                "Best 4K TV deals",
                "Weekly grocery deals",
                "At least 30% discount",
                "Kitchen deals under 500"
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.searchHint, maxLines = 1) },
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
                    .testTag("search_screen")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = adaptive.horizontalPadding, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            onUpdateFilter { f -> f.copy(query = it) }
                        },
                        placeholder = {
                            Text(if (useAi) strings.aiSearchPlaceholder else strings.searchHint)
                        },
                        leadingIcon = {
                            Icon(if (useAi) Icons.Default.AutoAwesome else Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                IconButton(onClick = {
                                    query = ""
                                    onClearFilters()
                                }) {
                                    Icon(Icons.Default.Clear, contentDescription = strings.clearFilters)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (useAi && query.isNotBlank()) {
                                    onRunAiSearch(query)
                                }
                            }
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input")
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    strings.aiSearchToggle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Switch(
                                    checked = useAi,
                                    onCheckedChange = { useAi = it },
                                    modifier = Modifier.testTag("ai_search_switch")
                                )
                            }
                            if (useAi && query.isNotBlank()) {
                                Button(
                                    onClick = { onRunAiSearch(query) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ai_search_submit"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.aiSearchToggle)
                                }
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts, key = { it }) { prompt ->
                            AssistChip(
                                onClick = {
                                    useAi = true
                                    query = prompt
                                    onUpdateFilter { it.copy(query = prompt) }
                                    onRunAiSearch(prompt)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(prompt) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    when (aiSearchState) {
                        is AiSearchUiState.Loading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                if (isArabic) "جاري البحث الذكي في العروض الحقيقية..." else "Searching verified live offers with Gemini...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        is AiSearchUiState.Error -> ErrorStateView(aiSearchState.message)
                        is AiSearchUiState.Success -> {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("ai_search_summary_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            strings.aiRecommendationsTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        aiSearchState.result.recommendationSummary,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (aiSearchState.result.keywords.isNotEmpty()) {
                                        Text(
                                            text = if (isArabic) {
                                                "الكلمات المفتاحية: ${aiSearchState.result.keywords.joinToString("، ")}"
                                            } else {
                                                "Keywords: ${aiSearchState.result.keywords.joinToString(", ")}"
                                            },
                                            style = MaterialTheme.typography.labelSmall
                                        )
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
                                                "الأسعار والخصومات أدناه مصدرها بيانات المتاجر المعتمدة فقط"
                                            } else {
                                                "All prices and discounts below come directly from verified store offers"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        AiSearchUiState.Idle -> Unit
                    }

                    val hasStructuredFilters = filterState.categoryId != null ||
                        filterState.storeId != null ||
                        filterState.maxPrice != null ||
                        filterState.minDiscount > 0
                    if (hasStructuredFilters) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            filterState.categoryId?.let { catId ->
                                val catName = categories.firstOrNull { it.id == catId }?.localizedName(isArabic) ?: catId
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(categoryId = null) } },
                                    label = { Text("$catName ×") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            filterState.storeId?.let { sId ->
                                val storeName = stores.firstOrNull { it.id == sId }?.localizedName(isArabic) ?: sId
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(storeId = null) } },
                                    label = { Text("$storeName ×") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            filterState.maxPrice?.let { cap ->
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(maxPrice = null) } },
                                    label = { Text((if (isArabic) "أقل من " else "Max ") + "${cap.toInt()} ×") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                            if (filterState.minDiscount > 0) {
                                FilterChip(
                                    selected = true,
                                    onClick = { onUpdateFilter { it.copy(minDiscount = 0) } },
                                    label = { Text("${filterState.minDiscount}%+ ×") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                // Sort options
                LazyRow(
                    contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filterState.sortOption == OfferSortOption.LATEST,
                            onClick = { onUpdateFilter { it.copy(sortOption = OfferSortOption.LATEST) } },
                            label = { Text(strings.sortLatest) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.sortOption == OfferSortOption.LOWEST_PRICE,
                            onClick = { onUpdateFilter { it.copy(sortOption = OfferSortOption.LOWEST_PRICE) } },
                            label = { Text(strings.sortLowestPrice) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.sortOption == OfferSortOption.HIGHEST_PRICE,
                            onClick = { onUpdateFilter { it.copy(sortOption = OfferSortOption.HIGHEST_PRICE) } },
                            label = { Text(strings.sortHighestPrice) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.sortOption == OfferSortOption.HIGHEST_DISCOUNT,
                            onClick = { onUpdateFilter { it.copy(sortOption = OfferSortOption.HIGHEST_DISCOUNT) } },
                            label = { Text(strings.sortHighestDiscount) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                val aiResult = (aiSearchState as? AiSearchUiState.Success)?.result
                val aiKeywords = aiResult?.keywords.orEmpty()
                val recommendedOrder = aiResult?.recommendedOfferIds.orEmpty()
                    .mapIndexed { index, id -> id to index }
                    .toMap()

                val results = offers.filter { offer ->
                    val textPool = listOf(
                        offer.titleEn, offer.titleAr, offer.brandName,
                        offer.storeNameEn, offer.storeNameAr, offer.subcategory,
                        categories.firstOrNull { it.id == offer.categoryId }?.nameEn.orEmpty(),
                        categories.firstOrNull { it.id == offer.categoryId }?.nameAr.orEmpty()
                    ).joinToString(" ").lowercase()

                    val matchesText = if (query.isBlank() && aiKeywords.isEmpty() && recommendedOrder.isEmpty()) {
                        true
                    } else if (recommendedOrder.containsKey(offer.id)) {
                        true
                    } else {
                        val terms = (listOf(query) + aiKeywords).map { it.trim().lowercase() }.filter { it.isNotBlank() }
                        terms.any { it in textPool }
                    }
                    val matchesCat = filterState.categoryId == null || offer.categoryId == filterState.categoryId
                    val matchesStore = filterState.storeId == null || offer.storeId == filterState.storeId
                    val matchesMaxPrice = filterState.maxPrice == null || offer.discountedPrice <= filterState.maxPrice
                    val matchesMinDiscount = filterState.minDiscount <= 0 || offer.discountPercent >= filterState.minDiscount
                    matchesText && matchesCat && matchesStore && matchesMaxPrice && matchesMinDiscount
                }.let { list ->
                    val sortedByOption = when (filterState.sortOption) {
                        OfferSortOption.LATEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                        OfferSortOption.LOWEST_PRICE -> list.sortedBy { it.discountedPrice }
                        OfferSortOption.HIGHEST_PRICE -> list.sortedByDescending { it.discountedPrice }
                        OfferSortOption.HIGHEST_DISCOUNT -> list.sortedByDescending { it.discountPercent }
                    }
                    if (recommendedOrder.isNotEmpty() && filterState.sortOption == OfferSortOption.LATEST) {
                        sortedByOption.sortedBy { recommendedOrder[it.id] ?: Int.MAX_VALUE }
                    } else {
                        sortedByOption
                    }
                }

                Text(
                    text = "${results.size} ${strings.dealsFoundSuffix}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = adaptive.horizontalPadding, vertical = 4.dp)
                )

                if (results.isEmpty()) {
                    EmptyStateView(strings.emptyTitle, strings.emptySubtitle, strings.clearFilters, onClearFilters)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(adaptive.gridMinCardWidth),
                        contentPadding = PaddingValues(adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(results, key = { it.id }) { offer ->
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
