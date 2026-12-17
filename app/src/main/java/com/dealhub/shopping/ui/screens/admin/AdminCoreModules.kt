package com.dealhub.shopping.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AnalyticsMetric
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.AuditLog
import com.dealhub.shopping.data.models.BusinessSubmission
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Product
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.ui.components.ClikDealzWidthClass
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.theme.ErrorRed
import com.dealhub.shopping.ui.theme.GoldMetallic
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.ui.theme.SuccessGreen
import com.dealhub.shopping.ui.theme.TealSecondary
import com.dealhub.shopping.ui.theme.WarningAmber
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.exportCsvAndShare

private data class AdminKpiItem(
    val label: String,
    val value: Int,
    val accent: Color
)

@Composable
fun AdminDashboardTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    adminEmail: String,
    adminUid: String,
    isBootstrapAdmin: Boolean,
    assignedCountries: List<String>,
    countries: List<Country>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    users: List<UserProfile>,
    stores: List<Store>,
    products: List<Product>,
    offers: List<Offer>,
    flyers: List<Flyer>,
    coupons: List<Coupon>,
    submissions: List<BusinessSubmission>,
    auditLogs: List<AuditLog>,
    isSeeding: Boolean,
    onSeedCatalog: () -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    val now = System.currentTimeMillis()
    val filteredStores = stores.filter { selectedCountryFilter == null || it.countryId == selectedCountryFilter }
    val filteredProducts = products.filter { selectedCountryFilter == null || it.countryId == selectedCountryFilter }
    val filteredOffers = offers.filter { selectedCountryFilter == null || it.countryId == selectedCountryFilter }
    val filteredFlyers = flyers.filter { selectedCountryFilter == null || it.countryId == selectedCountryFilter }
    val filteredCoupons = coupons.filter { selectedCountryFilter == null || it.countryId == selectedCountryFilter }
    val filteredSubs = submissions.filter { selectedCountryFilter == null || it.countryId == selectedCountryFilter }

    val activeOffers = filteredOffers.count { it.published && it.isNotExpired(now) }
    val expiredOffers = filteredOffers.count { !it.isNotExpired(now) }
    val pendingOffers = filteredOffers.count { it.status == "PENDING" || it.status == "DRAFT" }
    val pendingFlyers = filteredFlyers.count { !it.approved }
    val pendingSubs = filteredSubs.count { it.status == "PENDING" }
    val pendingCoupons = filteredCoupons.count { !it.approved }
    val totalPending = pendingOffers + pendingFlyers + pendingSubs + pendingCoupons

    var auditSearch by remember { mutableStateOf("") }
    var auditPage by remember { mutableIntStateOf(1) }
    val filteredLogs = remember(auditLogs, auditSearch) {
        auditLogs.filter {
            auditSearch.isBlank() ||
                it.action.contains(auditSearch, ignoreCase = true) ||
                it.entityType.contains(auditSearch, ignoreCase = true) ||
                it.summary.contains(auditSearch, ignoreCase = true) ||
                it.actorEmail.contains(auditSearch, ignoreCase = true)
        }
    }
    val pagedLogs = remember(filteredLogs, auditPage) { paginate(filteredLogs, auditPage, pageSize = 8) }

    val kpis = listOf(
        AdminKpiItem(if (isArabic) "المستخدمون" else "Total Users", users.size, NavyPrimary),
        AdminKpiItem(if (isArabic) "المتاجر" else "Total Stores", filteredStores.size, TealSecondary),
        AdminKpiItem(if (isArabic) "المنتجات" else "Total Products", filteredProducts.size, NavyPrimary),
        AdminKpiItem(if (isArabic) "العروض" else "Total Offers", filteredOffers.size, OrangeAccent),
        AdminKpiItem(if (isArabic) "العروض النشطة" else "Active Offers", activeOffers, SuccessGreen),
        AdminKpiItem(if (isArabic) "العروض المنتهية" else "Expired Offers", expiredOffers, ErrorRed),
        AdminKpiItem(if (isArabic) "الكتالوجات" else "Total Flyers", filteredFlyers.size, GoldMetallic),
        AdminKpiItem(if (isArabic) "بانتظار الاعتماد" else "Pending Approvals", totalPending, WarningAmber),
        AdminKpiItem(if (isArabic) "الكوبونات" else "Total Coupons", filteredCoupons.size, TealSecondary)
    )
    val kpiColumns = when (layout.widthClass) {
        ClikDealzWidthClass.COMPACT -> 2
        ClikDealzWidthClass.MEDIUM -> 3
        ClikDealzWidthClass.EXPANDED -> 5
    }
    val kpiRows = kpis.chunked(kpiColumns)

    val auditColumns = listOf(
        AdminTableColumn(if (isArabic) "الإجراء" else "Action", 1.1f),
        AdminTableColumn(if (isArabic) "الكيان" else "Entity", 1.1f),
        AdminTableColumn(if (isArabic) "الملخص" else "Summary", 2.0f),
        AdminTableColumn(if (isArabic) "المنفذ" else "Actor", 1.3f)
    )

    LazyColumn(
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("admin_dashboard_tab")
    ) {
        item {
            if (layout.isExpanded && adminRole == AdminRole.SUPER_ADMIN) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    AdminAuthStatusCard(
                        adminRole = adminRole,
                        adminEmail = adminEmail,
                        adminUid = adminUid,
                        isBootstrapAdmin = isBootstrapAdmin,
                        assignedCountries = assignedCountries,
                        isArabic = isArabic,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onSeedCatalog,
                        enabled = !isSeeding,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .width(240.dp)
                            .heightIn(min = 56.dp)
                            .testTag("admin_seed_catalog_button")
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.seedStarterCatalog)
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminAuthStatusCard(
                        adminRole = adminRole,
                        adminEmail = adminEmail,
                        adminUid = adminUid,
                        isBootstrapAdmin = isBootstrapAdmin,
                        assignedCountries = assignedCountries,
                        isArabic = isArabic
                    )
                    if (adminRole == AdminRole.SUPER_ADMIN) {
                        Button(
                            onClick = onSeedCatalog,
                            enabled = !isSeeding,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_seed_catalog_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.seedStarterCatalog)
                        }
                    }
                }
            }
        }

        item {
            AdminCountryFilterBar(
                countries = countries,
                selectedCountryId = selectedCountryFilter,
                onSelectCountry = onSelectCountryFilter,
                isArabic = isArabic
            )
        }

        if (totalPending > 0) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isArabic) "قائمة المراجعة والاعتماد ($totalPending)" else "Approval Queue Summary ($totalPending)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Offers Draft/Pending: $pendingOffers • Flyers: $pendingFlyers • Coupons: $pendingCoupons • Business Submissions: $pendingSubs",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                kpiRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { kpi ->
                            Card(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(4.dp)
                                            .background(kpi.accent, RoundedCornerShape(999.dp))
                                    )
                                    Text(
                                        text = kpi.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = kpi.value.toString(),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        repeat(kpiColumns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            if (layout.isTabletOrDesktop) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OfferStatusDonutChart(
                        offers = filteredOffers,
                        isArabic = isArabic,
                        modifier = Modifier.weight(1f)
                    )
                    CatalogDistributionBarChart(
                        storesCount = filteredStores.size,
                        productsCount = filteredProducts.size,
                        offersCount = filteredOffers.size,
                        flyersCount = filteredFlyers.size,
                        couponsCount = filteredCoupons.size,
                        isArabic = isArabic,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OfferStatusDonutChart(
                        offers = filteredOffers,
                        isArabic = isArabic
                    )
                    CatalogDistributionBarChart(
                        storesCount = filteredStores.size,
                        productsCount = filteredProducts.size,
                        offersCount = filteredOffers.size,
                        flyersCount = filteredFlyers.size,
                        couponsCount = filteredCoupons.size,
                        isArabic = isArabic
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "سجل التدقيق الإداري" else "Admin Audit Logs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                AdminSearchAndPaginationBar(
                    searchQuery = auditSearch,
                    onSearchChange = {
                        auditSearch = it
                        auditPage = 1
                    },
                    searchLabel = if (isArabic) "بحث في سجل التدقيق" else "Search audit actions, actors, entities...",
                    currentPage = pagedLogs.page,
                    totalPages = pagedLogs.totalPages,
                    totalItems = pagedLogs.totalItems,
                    isArabic = isArabic,
                    onPageChange = { auditPage = it },
                    testTagPrefix = "dashboard_audit"
                )
            }
        }

        item {
            AdminResponsiveTable(
                items = pagedLogs.items,
                columns = auditColumns,
                testTagPrefix = "dashboard_audit",
                emptyMessage = if (isArabic) "لا توجد سجلات تدقيق مطابقة" else "No matching audit logs",
                desktopRowContent = { log ->
                    Box(modifier = Modifier.weight(1.1f)) {
                        AdminStatusBadge(status = log.action)
                    }
                    Text(
                        text = "${log.entityType} • ${log.entityId.take(10)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.1f)
                    )
                    Text(
                        text = log.summary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(2.0f)
                    )
                    Text(
                        text = log.actorEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.3f)
                    )
                },
                mobileCardContent = { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AdminStatusBadge(status = log.action)
                                Text(
                                    text = "${log.entityType} • ${log.entityId.take(12)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = log.actorEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReportsTab(
    isArabic: Boolean,
    countries: List<Country>,
    users: List<UserProfile>,
    stores: List<Store>,
    offers: List<Offer>,
    flyers: List<Flyer>,
    coupons: List<Coupon>,
    analytics: List<AnalyticsMetric>,
    auditLogs: List<AuditLog>
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var logSearch by remember { mutableStateOf("") }
    var logEntityFilter by remember { mutableStateOf("ALL") }
    var logPage by remember { mutableIntStateOf(1) }

    val entities = listOf("ALL", "offers", "stores", "products", "flyers", "coupons", "users", "adminUsers")
    val filteredLogs = remember(auditLogs, logSearch, logEntityFilter) {
        auditLogs.filter { log ->
            val matchEntity = logEntityFilter == "ALL" || log.entityType.equals(logEntityFilter, ignoreCase = true)
            val matchSearch = logSearch.isBlank() ||
                log.action.contains(logSearch, ignoreCase = true) ||
                log.summary.contains(logSearch, ignoreCase = true) ||
                log.actorEmail.contains(logSearch, ignoreCase = true)
            matchEntity && matchSearch
        }
    }
    val pagedLogs = remember(filteredLogs, logPage) { paginate(filteredLogs, logPage, pageSize = 10) }

    val reportColumns = listOf(
        AdminTableColumn(if (isArabic) "الإجراء" else "Action", 1.1f),
        AdminTableColumn(if (isArabic) "الكيان" else "Target", 1.2f),
        AdminTableColumn(if (isArabic) "الوصف" else "Summary", 2.0f),
        AdminTableColumn(if (isArabic) "المسؤول" else "Actor", 1.3f)
    )

    LazyColumn(
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.testTag("admin_reports_tab")
    ) {
        item {
            Text(
                text = if (isArabic) "التقارير والتحليلات وسجل التدقيق" else "Engagement Reports & Audit Trail",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            if (layout.isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RegionalEngagementChart(
                        analytics = analytics,
                        countries = countries,
                        isArabic = isArabic,
                        modifier = Modifier.weight(1.3f)
                    )
                    OfferStatusDonutChart(
                        offers = offers,
                        isArabic = isArabic,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RegionalEngagementChart(
                        analytics = analytics,
                        countries = countries,
                        isArabic = isArabic
                    )
                    OfferStatusDonutChart(
                        offers = offers,
                        isArabic = isArabic
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Users: ${users.size} • Stores: ${stores.size} • Offers: ${offers.size} • Flyers: ${flyers.size} • Coupons: ${coupons.size}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        countries.forEach { c ->
                            val cOffers = offers.count { it.countryId == c.id }
                            val cStores = stores.count { it.countryId == c.id }
                            val cFlyers = flyers.count { it.countryId == c.id }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${c.flagEmoji} ${c.localizedName(isArabic)}: $cStores stores • $cOffers offers • $cFlyers flyers",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val csv = buildString {
                            appendLine("id,titleEn,storeNameEn,countryId,categoryId,originalPrice,discountedPrice,discountPercent,currency,status,published")
                            offers.forEach { o ->
                                appendLine("${o.id},\"${o.titleEn}\",\"${o.storeNameEn}\",${o.countryId},${o.categoryId},${o.originalPrice},${o.discountedPrice},${o.discountPercent},${o.currency},${o.status},${o.published}")
                            }
                        }
                        exportCsvAndShare(context, "clikdealz_offers_report.csv", csv)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.exportCsv} (Offers)")
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("userId,displayName,email,country,region,status")
                            users.forEach { u ->
                                appendLine("${u.userId},\"${u.displayName}\",${u.email},${u.preferredCountryId},${u.preferredRegionId},${u.status}")
                            }
                        }
                        exportCsvAndShare(context, "clikdealz_users_report.csv", csv)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.exportCsv} (Users)")
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("id,nameEn,countryId,phone,openingHours,popular,active")
                            stores.forEach { s ->
                                appendLine("${s.id},\"${s.nameEn}\",${s.countryId},\"${s.phone}\",\"${s.openingHours}\",${s.popular},${s.active}")
                            }
                        }
                        exportCsvAndShare(context, "clikdealz_stores_report.csv", csv)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.exportCsv} (Stores)")
                }
                OutlinedButton(
                    onClick = {
                        val csv = buildString {
                            appendLine("id,actorEmail,action,entityType,entityId,summary")
                            auditLogs.forEach { l ->
                                appendLine("${l.id},${l.actorEmail},${l.action},${l.entityType},${l.entityId},\"${l.summary}\"")
                            }
                        }
                        exportCsvAndShare(context, "clikdealz_audit_logs.csv", csv)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.exportCsv} (Audit)")
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isArabic) "سجل التدقيق الكامل (${auditLogs.size})" else "Full Audit Log Report (${auditLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(entities) { ent ->
                        FilterChip(
                            selected = logEntityFilter == ent,
                            onClick = {
                                logEntityFilter = ent
                                logPage = 1
                            },
                            label = { Text(ent) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                AdminSearchAndPaginationBar(
                    searchQuery = logSearch,
                    onSearchChange = {
                        logSearch = it
                        logPage = 1
                    },
                    searchLabel = if (isArabic) "بحث في سجلات التدقيق" else "Filter audit logs by actor or summary",
                    currentPage = pagedLogs.page,
                    totalPages = pagedLogs.totalPages,
                    totalItems = pagedLogs.totalItems,
                    isArabic = isArabic,
                    onPageChange = { logPage = it },
                    testTagPrefix = "reports_audit"
                )
            }
        }

        item {
            AdminResponsiveTable(
                items = pagedLogs.items,
                columns = reportColumns,
                testTagPrefix = "reports_audit",
                emptyMessage = if (isArabic) "لا توجد سجلات" else "No audit log entries match the current filter.",
                desktopRowContent = { log ->
                    Box(modifier = Modifier.weight(1.1f)) {
                        AdminStatusBadge(status = log.action)
                    }
                    Text(
                        text = "${log.entityType}/${log.entityId.take(10)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.2f)
                    )
                    Text(
                        text = log.summary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(2.0f)
                    )
                    Text(
                        text = log.actorEmail,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1.3f)
                    )
                },
                mobileCardContent = { log ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AdminStatusBadge(status = log.action)
                                Text("${log.entityType}/${log.entityId}", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(log.summary, style = MaterialTheme.typography.bodySmall)
                            Text(log.actorEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun AdminSettingsTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    countries: List<Country>,
    currentSettings: AppSettings,
    onSaveSettings: (AppSettings) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var appName by remember(currentSettings) { mutableStateOf(currentSettings.appName) }
    var defaultCountry by remember(currentSettings) { mutableStateOf(currentSettings.defaultCountryId) }
    var defaultCurrency by remember(currentSettings) { mutableStateOf(currentSettings.defaultCurrency) }
    var defaultLang by remember(currentSettings) { mutableStateOf(currentSettings.defaultLanguage) }
    var maintenance by remember(currentSettings) { mutableStateOf(currentSettings.maintenanceMode) }
    var annEn by remember(currentSettings) { mutableStateOf(currentSettings.announcementEn) }
    var annAr by remember(currentSettings) { mutableStateOf(currentSettings.announcementAr) }
    var faqEn by remember(currentSettings) { mutableStateOf(currentSettings.faqTextEn) }
    var faqAr by remember(currentSettings) { mutableStateOf(currentSettings.faqTextAr) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(layout.horizontalPadding)
            .testTag("admin_settings_tab"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 960.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!adminRole.canEditSettings()) {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Text(
                            if (isArabic) "تعديل إعدادات التطبيق يتطلب صلاحية المدير العام"
                            else "Only Super Admin can save global app settings."
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (layout.isTabletOrDesktop) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = appName,
                                onValueChange = { appName = it },
                                label = { Text("App Name") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = defaultCountry,
                                onValueChange = { defaultCountry = it },
                                label = { Text("Default Country ID") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = defaultCurrency,
                                onValueChange = { defaultCurrency = it },
                                label = { Text("Default Currency") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = appName,
                            onValueChange = { appName = it },
                            label = { Text("App Name") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = defaultCountry,
                            onValueChange = { defaultCountry = it },
                            label = { Text("Default Country ID") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = defaultCurrency,
                            onValueChange = { defaultCurrency = it },
                            label = { Text("Default Currency") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(if (isArabic) "الدولة الافتراضية" else "Default Country", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = defaultCountry == c.id,
                                onClick = {
                                    defaultCountry = c.id
                                    defaultCurrency = c.currencyCode
                                },
                                label = { Text("${c.flagEmoji} ${c.localizedName(isArabic)} (${c.currencyCode})") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = defaultLang == "en",
                            onClick = { defaultLang = "en" },
                            label = { Text("EN") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        FilterChip(
                            selected = defaultLang == "ar",
                            onClick = { defaultLang = "ar" },
                            label = { Text("AR") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "وضع الصيانة" else "Maintenance Mode", fontWeight = FontWeight.Bold)
                        Switch(checked = maintenance, onCheckedChange = { maintenance = it })
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (layout.isTabletOrDesktop) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = annEn,
                                onValueChange = { annEn = it },
                                label = { Text("Announcement (EN)") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = annAr,
                                onValueChange = { annAr = it },
                                label = { Text("Announcement (AR)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = faqEn,
                                onValueChange = { faqEn = it },
                                label = { Text("FAQ (EN)") },
                                modifier = Modifier.weight(1f),
                                minLines = 2
                            )
                            OutlinedTextField(
                                value = faqAr,
                                onValueChange = { faqAr = it },
                                label = { Text("FAQ (AR)") },
                                modifier = Modifier.weight(1f),
                                minLines = 2
                            )
                        }
                    } else {
                        OutlinedTextField(value = annEn, onValueChange = { annEn = it }, label = { Text("Announcement (EN)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = annAr, onValueChange = { annAr = it }, label = { Text("Announcement (AR)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = faqEn, onValueChange = { faqEn = it }, label = { Text("FAQ (EN)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        OutlinedTextField(value = faqAr, onValueChange = { faqAr = it }, label = { Text("FAQ (AR)") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    }
                }
            }

            Button(
                onClick = {
                    onSaveSettings(
                        currentSettings.copy(
                            appName = appName,
                            defaultCountryId = defaultCountry,
                            defaultCurrency = defaultCurrency,
                            defaultLanguage = defaultLang,
                            maintenanceMode = maintenance,
                            announcementEn = annEn,
                            announcementAr = annAr,
                            faqTextEn = faqEn,
                            faqTextAr = faqAr
                        )
                    )
                },
                enabled = adminRole.canEditSettings(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("admin_save_settings_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(strings.saveLabel)
            }
        }
    }
}
