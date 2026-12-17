package com.dealhub.shopping.ui.screens.categories

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.OfferProductCard
import com.dealhub.shopping.ui.components.SkeletonOffersRow
import com.dealhub.shopping.ui.components.categoryIconFor
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.viewmodels.UiState

@Composable
fun CategoriesScreen(
    isArabic: Boolean,
    categoriesState: UiState<List<Category>>,
    offers: List<Offer>,
    onCategoryClick: (Category) -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    when (categoriesState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize().padding(top = 24.dp)) { SkeletonOffersRow() }
        is UiState.Error -> ErrorStateView(categoriesState.message)
        is UiState.Success -> {
            if (categoriesState.data.isEmpty()) {
                EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(adaptive.gridMinCardWidth),
                        modifier = Modifier
                            .widthIn(max = adaptive.maxContentWidth)
                            .fillMaxSize()
                            .testTag("categories_screen"),
                        contentPadding = PaddingValues(adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(categoriesState.data, key = { it.id }) { cat ->
                            val count = offers.count { it.categoryId == cat.id }
                            val accent = remember(cat.colorHex) {
                                runCatching { Color(android.graphics.Color.parseColor(cat.colorHex)) }
                                    .getOrNull()
                            } ?: MaterialTheme.colorScheme.primary
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onCategoryClick(cat) }
                                    .testTag("category_card_${cat.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = accent.copy(alpha = 0.14f),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = categoryIconFor(cat.iconKey),
                                                    contentDescription = cat.localizedName(isArabic),
                                                    tint = accent
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = cat.localizedName(isArabic),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val subs = cat.localizedSubcategories(isArabic)
                                    if (subs.isNotEmpty()) {
                                        Text(
                                            text = subs.take(3).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    category: Category,
    isArabic: Boolean,
    offers: List<Offer>,
    favouriteIds: Set<String>,
    onBack: () -> Unit,
    onOfferClick: (Offer) -> Unit,
    onToggleFavourite: (Offer) -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var selectedSub by remember { mutableStateOf<String?>(null) }
    val catOffers = offers.filter { offer ->
        offer.categoryId == category.id &&
            (selectedSub == null || offer.subcategory.equals(selectedSub, ignoreCase = true))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(category.localizedName(isArabic)) },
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
                val subs = category.subcategoriesEn
                val subsLabels = category.localizedSubcategories(isArabic)
                if (subs.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedSub == null,
                                onClick = { selectedSub = null },
                                label = { Text(strings.allLabel) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        items(subs.indices.toList()) { idx ->
                            val enVal = subs[idx]
                            val display = subsLabels.getOrElse(idx) { enVal }
                            FilterChip(
                                selected = selectedSub == enVal,
                                onClick = { selectedSub = if (selectedSub == enVal) null else enVal },
                                label = { Text(display) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (catOffers.isEmpty()) {
                    EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(adaptive.gridMinCardWidth),
                        contentPadding = PaddingValues(adaptive.horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(catOffers, key = { it.id }) { offer ->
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
