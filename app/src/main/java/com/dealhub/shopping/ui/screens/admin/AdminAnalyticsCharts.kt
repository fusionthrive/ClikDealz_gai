package com.dealhub.shopping.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.AnalyticsMetric
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.ui.theme.ErrorRed
import com.dealhub.shopping.ui.theme.GoldMetallic
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.ui.theme.SuccessGreen
import com.dealhub.shopping.ui.theme.TealSecondary
import com.dealhub.shopping.ui.theme.TealVibrant
import com.dealhub.shopping.ui.theme.WarningAmber
import com.dealhub.shopping.utils.LocalAppStrings

private data class ChartSlice(
    val label: String,
    val count: Int,
    val color: Color
)

@Composable
fun OfferStatusDonutChart(
    offers: List<Offer>,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val now = System.currentTimeMillis()
    val publishedCount = offers.count { it.published && it.isNotExpired(now) }
    val approvedCount = offers.count { !it.published && it.status.equals("APPROVED", true) && it.isNotExpired(now) }
    val pendingCount = offers.count { it.status.equals("PENDING", true) || it.status.equals("DRAFT", true) }
    val rejectedCount = offers.count { it.status.equals("REJECTED", true) }
    val expiredCount = offers.count { !it.isNotExpired(now) }

    val slices = listOf(
        ChartSlice(if (isArabic) "منشور" else "Published", publishedCount, SuccessGreen),
        ChartSlice(if (isArabic) "معتمد" else "Approved", approvedCount, TealSecondary),
        ChartSlice(if (isArabic) "مسودة/معلق" else "Draft / Pending", pendingCount, WarningAmber),
        ChartSlice(if (isArabic) "مرفوض" else "Rejected", rejectedCount, ErrorRed),
        ChartSlice(if (isArabic) "منتهي" else "Expired", expiredCount, MaterialTheme.colorScheme.outline)
    )
    val total = slices.sumOf { it.count }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.offerStatusChartTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .testTag("offer_status_donut_chart"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(132.dp)) {
                        val strokeWidth = 24.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        val topLeft = Offset(inset, inset)

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )

                        if (total > 0) {
                            var startAngle = -90f
                            val nonZero = slices.filter { it.count > 0 }
                            val gap = if (nonZero.size > 1) 3.5f else 0f
                            nonZero.forEach { slice ->
                                val rawSweep = (slice.count.toFloat() / total.toFloat()) * 360f
                                val sweep = (rawSweep - gap).coerceAtLeast(2f)
                                drawArc(
                                    color = slice.color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += rawSweep
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = total.toString(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.navOffers,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slices.forEach { slice ->
                        val pct = if (total > 0) ((slice.count * 100f) / total).toInt() else 0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(slice.color, CircleShape)
                                )
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${slice.count} ($pct%)",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CatalogDistributionBarChart(
    storesCount: Int,
    productsCount: Int,
    offersCount: Int,
    flyersCount: Int,
    couponsCount: Int,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val bars = listOf(
        Triple(if (isArabic) "المتاجر" else "Stores", storesCount, NavyPrimary),
        Triple(if (isArabic) "المنتجات" else "Products", productsCount, TealSecondary),
        Triple(if (isArabic) "العروض" else "Offers", offersCount, OrangeAccent),
        Triple(if (isArabic) "الكتالوجات" else "Flyers", flyersCount, GoldMetallic),
        Triple(if (isArabic) "الكوبونات" else "Coupons", couponsCount, TealVibrant)
    )
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1).toFloat()

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.catalogBreakdownTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .testTag("catalog_bar_chart")
            ) {
                val steps = 3
                for (i in 0..steps) {
                    val y = size.height * (i.toFloat() / steps.toFloat())
                    drawLine(
                        color = gridColor.copy(alpha = 0.6f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val slotWidth = size.width / bars.size.toFloat()
                val barWidth = (slotWidth * 0.48f).coerceAtMost(42.dp.toPx())
                bars.forEachIndexed { idx, (_, count, color) ->
                    val ratio = (count.toFloat() / maxVal).coerceIn(0f, 1f)
                    val barHeight = (ratio * (size.height - 12.dp.toPx())).coerceAtLeast(if (count > 0) 8.dp.toPx() else 3.dp.toPx())
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x, size.height - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                bars.forEach { (label, count, color) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.Bold,
                            color = color
                        )
                        Text(
                            text = label,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegionalEngagementChart(
    analytics: List<AnalyticsMetric>,
    countries: List<Country>,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val visibleMetrics = analytics.take(7)
    val maxMetric = visibleMetrics
        .flatMap { listOf(it.totalViews, it.totalClicks, it.totalCouponCopies) }
        .maxOrNull()
        ?.coerceAtLeast(1L)
        ?.toFloat() ?: 1f

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.engagementChartTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChartLegendPill(if (isArabic) "المشاهدات" else "Views", NavyPrimary)
                ChartLegendPill(if (isArabic) "النقرات" else "Clicks", TealSecondary)
                ChartLegendPill(if (isArabic) "نسخ الكوبون" else "Coupon Copies", OrangeAccent)
            }

            if (visibleMetrics.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isArabic) "لا توجد بيانات تفاعل مسجلة بعد." else "No engagement telemetry recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .testTag("regional_engagement_chart")
                ) {
                    for (i in 0..3) {
                        val y = size.height * (i.toFloat() / 3f)
                        drawLine(
                            color = gridColor.copy(alpha = 0.55f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val groupWidth = size.width / visibleMetrics.size.toFloat()
                    val innerBarW = (groupWidth * 0.2f).coerceIn(6.dp.toPx(), 18.dp.toPx())
                    val innerGap = 3.dp.toPx()
                    val totalGroupBarsW = innerBarW * 3 + innerGap * 2

                    visibleMetrics.forEachIndexed { idx, metric ->
                        val startX = idx * groupWidth + (groupWidth - totalGroupBarsW) / 2f
                        val values = listOf(
                            metric.totalViews to NavyPrimary,
                            metric.totalClicks to TealSecondary,
                            metric.totalCouponCopies to OrangeAccent
                        )
                        values.forEachIndexed { bIdx, (rawVal, color) ->
                            val barH = ((rawVal.toFloat() / maxMetric) * (size.height - 10.dp.toPx()))
                                .coerceAtLeast(if (rawVal > 0L) 6.dp.toPx() else 2.dp.toPx())
                            val x = startX + bIdx * (innerBarW + innerGap)
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, size.height - barH),
                                size = Size(innerBarW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    visibleMetrics.forEach { m ->
                        val country = countries.firstOrNull { it.id.equals(m.countryId, true) }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${country?.flagEmoji ?: ""} ${m.countryId.uppercase()}".trim(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${m.totalViews}/${m.totalClicks}/${m.totalCouponCopies}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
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

@Composable
private fun ChartLegendPill(label: String, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
