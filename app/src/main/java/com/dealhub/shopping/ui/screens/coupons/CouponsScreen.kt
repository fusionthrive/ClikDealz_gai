package com.dealhub.shopping.ui.screens.coupons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.SkeletonOffersRow
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.copyTextToClipboard
import com.dealhub.shopping.utils.formatExpiryDate
import com.dealhub.shopping.viewmodels.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CouponsScreen(
    isArabic: Boolean,
    couponsState: UiState<List<Coupon>>,
    onCouponCopied: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var selectedCoupon by remember { mutableStateOf<Coupon?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.couponsTitle) },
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
            when (couponsState) {
                is UiState.Loading -> Box(Modifier.widthIn(max = adaptive.maxContentWidth).fillMaxSize()) { SkeletonOffersRow() }
                is UiState.Error -> Box(Modifier.widthIn(max = adaptive.maxContentWidth).fillMaxSize()) { ErrorStateView(couponsState.message) }
                is UiState.Success -> {
                    if (couponsState.data.isEmpty()) {
                        EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(if (adaptive.isTabletOrDesktop) 340.dp else 300.dp),
                            modifier = Modifier
                                .widthIn(max = adaptive.maxContentWidth)
                                .fillMaxSize()
                                .testTag("coupons_screen"),
                            contentPadding = PaddingValues(adaptive.horizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(couponsState.data, key = { it.id }) { coupon ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.42f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .background(OrangeAccent)
                                        )
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = OrangeAccent)
                                                    Text(
                                                        text = coupon.localizedDiscount(isArabic),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = OrangeAccent,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = "${strings.validUntilLabel} ${formatExpiryDate(coupon.expiresAtMillis, isArabic)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            Text(coupon.localizedTitle(isArabic), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                                                Text(coupon.localizedStoreName(isArabic), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.SemiBold)
                                            }

                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = coupon.code,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Button(
                                                        onClick = {
                                                            copyTextToClipboard(context, "Coupon", coupon.code, strings.codeCopied)
                                                            onCouponCopied(coupon.countryId)
                                                        },
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                        shape = RoundedCornerShape(12.dp)
                                                    ) {
                                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(strings.copyCode)
                                                    }
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = { selectedCoupon = coupon },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("${strings.redeemInstructions} & ${strings.termsAndConditions}")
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

    selectedCoupon?.let { coupon ->
        AlertDialog(
            onDismissRequest = { selectedCoupon = null },
            title = { Text(coupon.localizedTitle(isArabic)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.redeemInstructions, fontWeight = FontWeight.Bold)
                    Text(coupon.localizedInstructions(isArabic))
                    Text(strings.termsAndConditions, fontWeight = FontWeight.Bold)
                    Text(coupon.localizedTerms(isArabic))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { selectedCoupon = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            }
        )
    }
}
