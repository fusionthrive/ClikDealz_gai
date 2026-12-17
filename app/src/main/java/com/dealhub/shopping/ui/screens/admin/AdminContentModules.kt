package com.dealhub.shopping.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.Category
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Coupon
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.HomepageBanner
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.Region
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.utils.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFlyersTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    flyers: List<Flyer>,
    stores: List<Store>,
    countries: List<Country>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    isUploadingMedia: Boolean,
    onUploadMedia: (String, String, Uri, (String) -> Unit) -> Unit,
    onSaveFlyer: (Flyer) -> Unit,
    onSetFlyerStatus: (String, Boolean, Boolean, String) -> Unit,
    onDeleteFlyer: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var page by remember { mutableIntStateOf(1) }
    var editingFlyer by remember { mutableStateOf<Flyer?>(null) }
    var deleteTarget by remember { mutableStateOf<Flyer?>(null) }

    val filtered = remember(flyers, search, statusFilter, selectedCountryFilter) {
        flyers.filter { f ->
            val matchCountry = selectedCountryFilter == null || f.countryId == selectedCountryFilter
            val matchStatus = statusFilter == "ALL" || f.status.equals(statusFilter, ignoreCase = true)
            val matchSearch = search.isBlank() ||
                f.titleEn.contains(search, true) ||
                f.titleAr.contains(search, true) ||
                f.storeNameEn.contains(search, true)
            matchCountry && matchStatus && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val flyerColumns = listOf(
        AdminTableColumn(if (isArabic) "الكتالوج والمتجر" else "Flyer & Store", 1.9f),
        AdminTableColumn(if (isArabic) "الصفحات" else "Pages", 0.6f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 2.0f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_flyers_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    val countryId = selectedCountryFilter ?: "qa"
                    val st = stores.firstOrNull { it.countryId == countryId } ?: stores.firstOrNull()
                    editingFlyer = Flyer(
                        countryId = countryId,
                        storeId = st?.id ?: "store_lulu_qa",
                        storeNameEn = st?.nameEn ?: "LuLu Hypermarket Qatar",
                        storeNameAr = st?.nameAr ?: "لولو هايبرماركت قطر",
                        approved = false,
                        published = false,
                        status = "PENDING",
                        validUntilMillis = System.currentTimeMillis() + 14 * 86_400_000L
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_add_flyer_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "رفع كتالوج جديد" else "Create / Upload Flyer")
            }
        }
        item {
            AdminCountryFilterBar(
                countries = countries,
                selectedCountryId = selectedCountryFilter,
                onSelectCountry = { onSelectCountryFilter(it); page = 1 },
                isArabic = isArabic
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "PENDING", "PUBLISHED", "REJECTED")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st; page = 1 },
                        label = { Text(st) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        item {
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = { search = it; page = 1 },
                searchLabel = if (isArabic) "بحث في الكتالوجات" else "Search flyers by title or store",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "flyers"
            )
        }
        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = flyerColumns,
                testTagPrefix = "flyers",
                emptyMessage = if (isArabic) "لا توجد كتالوجات مطابقة" else "No flyers match the current filter.",
                desktopRowContent = { flyer ->
                    Column(modifier = Modifier.weight(1.9f)) {
                        Text(flyer.localizedTitle(isArabic), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${flyer.storeNameEn} (${flyer.countryId.uppercase()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = flyer.pageCount.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(0.6f)
                    )
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = flyer.status)
                    }
                    FlowRow(
                        modifier = Modifier.weight(2.0f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { onSetFlyerStatus(flyer.id, true, true, "PUBLISHED") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.approveLabel) }
                        OutlinedButton(
                            onClick = { onSetFlyerStatus(flyer.id, true, false, "APPROVED") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.unpublishLabel) }
                        OutlinedButton(
                            onClick = { onSetFlyerStatus(flyer.id, false, false, "REJECTED") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.rejectLabel) }
                        IconButton(onClick = { editingFlyer = flyer }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit flyer")
                        }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { deleteTarget = flyer }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                            }
                        }
                    }
                },
                mobileCardContent = { flyer ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(flyer.localizedTitle(isArabic), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                AdminStatusBadge(status = flyer.status)
                            }
                            Text(
                                "${flyer.storeNameEn} (${flyer.countryId.uppercase()}) • pages=${flyer.pageCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onSetFlyerStatus(flyer.id, true, true, "PUBLISHED") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.approveLabel) }
                                OutlinedButton(
                                    onClick = { onSetFlyerStatus(flyer.id, true, false, "APPROVED") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.unpublishLabel) }
                                OutlinedButton(
                                    onClick = { onSetFlyerStatus(flyer.id, false, false, "REJECTED") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.rejectLabel) }
                                IconButton(onClick = { editingFlyer = flyer }) { Icon(Icons.Default.Edit, contentDescription = "Edit flyer") }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { deleteTarget = flyer }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    editingFlyer?.let { current ->
        var titleEn by remember(current) { mutableStateOf(current.titleEn) }
        var titleAr by remember(current) { mutableStateOf(current.titleAr) }
        var coverUrl by remember(current) { mutableStateOf(current.coverImageUrl) }
        var pdfUrl by remember(current) { mutableStateOf(current.pdfUrl) }
        var pageCountStr by remember(current) { mutableStateOf(current.pageCount.toString()) }
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var selectedStoreId by remember(current) { mutableStateOf(current.storeId) }
        val store = stores.firstOrNull { it.id == selectedStoreId }

        val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                onUploadMedia("flyers/pdfs", "catalog.pdf", uri) { pdfUrl = it }
            }
        }

        AlertDialog(
            onDismissRequest = { editingFlyer = null },
            title = { Text(if (current.id.isBlank()) "Create Digital Flyer" else "Edit Digital Flyer") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN) *") })
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("Title (AR)") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = countryId == c.id,
                                onClick = { countryId = c.id },
                                label = { Text("${c.flagEmoji} ${c.code}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(stores.filter { it.countryId == countryId }.ifEmpty { stores }, key = { it.id }) { st ->
                            FilterChip(
                                selected = selectedStoreId == st.id,
                                onClick = { selectedStoreId = st.id },
                                label = { Text(st.nameEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    AdminStorageUploadRow(
                        label = "Cover Image URL",
                        urlValue = coverUrl,
                        onUrlChange = { coverUrl = it },
                        folder = "flyers/covers",
                        fileNamePrefix = "cover",
                        onUploadMedia = onUploadMedia,
                        isUploading = isUploadingMedia,
                        isArabic = isArabic
                    )
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        enabled = !isUploadingMedia,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Upload Flyer PDF")
                    }
                    OutlinedTextField(value = pdfUrl, onValueChange = { pdfUrl = it }, label = { Text("PDF URL") })
                    OutlinedTextField(value = pageCountStr, onValueChange = { pageCountStr = it }, label = { Text("Page Count") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleEn.trim().length >= 2) {
                            val pages = pageCountStr.toLongOrNull()?.coerceIn(1L, 200L) ?: 1L
                            val urls = buildList {
                                if (coverUrl.isNotBlank()) add(coverUrl.trim())
                                current.pageImageUrls.filter { it != coverUrl.trim() }.forEach { add(it) }
                            }
                            onSaveFlyer(
                                current.copy(
                                    titleEn = titleEn,
                                    titleAr = titleAr.ifBlank { titleEn },
                                    storeId = store?.id ?: current.storeId.ifBlank { "store_lulu_qa" },
                                    storeNameEn = store?.nameEn ?: current.storeNameEn.ifBlank { "LuLu Hypermarket Qatar" },
                                    storeNameAr = store?.nameAr ?: current.storeNameAr.ifBlank { "لولو هايبرماركت قطر" },
                                    countryId = countryId,
                                    coverImageUrl = coverUrl.trim(),
                                    pdfUrl = pdfUrl.trim(),
                                    pageImageUrls = urls,
                                    pageCount = pages
                                )
                            )
                            editingFlyer = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingFlyer = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Flyer",
            message = "Delete ${target.localizedTitle(isArabic)} permanently?",
            isArabic = isArabic,
            onConfirm = {
                onDeleteFlyer(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
fun AdminCategoriesTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    categories: List<Category>,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }

    val filtered = remember(categories, search) {
        categories.filter {
            search.isBlank() || it.nameEn.contains(search, true) || it.nameAr.contains(search, true)
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val categoryColumns = listOf(
        AdminTableColumn(if (isArabic) "الترتيب والفئة" else "Order & Category", 1.4f),
        AdminTableColumn(if (isArabic) "الفئات الفرعية" else "Subcategories", 2.0f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.7f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 0.9f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_categories_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = { editingCategory = Category(sortOrder = (categories.size + 1).toLong(), active = true) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Category")
            }
        }
        item {
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = { search = it; page = 1 },
                searchLabel = if (isArabic) "بحث في الفئات" else "Search categories",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "categories"
            )
        }
        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = categoryColumns,
                testTagPrefix = "categories",
                emptyMessage = if (isArabic) "لا توجد فئات" else "No categories match the search.",
                desktopRowContent = { cat ->
                    Text(
                        "${cat.sortOrder}. ${cat.localizedName(isArabic)}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1.4f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        cat.localizedSubcategories(isArabic).joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(2.0f)
                    )
                    Box(modifier = Modifier.weight(0.7f)) {
                        AdminStatusBadge(status = if (cat.active) "ACTIVE" else "INACTIVE")
                    }
                    Row(modifier = Modifier.weight(0.9f), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editingCategory = cat }) { Icon(Icons.Default.Edit, contentDescription = "Edit category") }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { deleteTarget = cat }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                        }
                    }
                },
                mobileCardContent = { cat ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("${cat.sortOrder}. ${cat.localizedName(isArabic)}", fontWeight = FontWeight.Bold)
                                Text(
                                    cat.localizedSubcategories(isArabic).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editingCategory = cat }) { Icon(Icons.Default.Edit, contentDescription = "Edit category") }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { deleteTarget = cat }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    editingCategory?.let { current ->
        var nameEn by remember(current) { mutableStateOf(current.nameEn) }
        var nameAr by remember(current) { mutableStateOf(current.nameAr) }
        var iconKey by remember(current) { mutableStateOf(current.iconKey.ifBlank { "category" }) }
        var colorHex by remember(current) { mutableStateOf(current.colorHex.ifBlank { "#0D2149" }) }
        var subsEn by remember(current) { mutableStateOf(current.subcategoriesEn.joinToString(", ")) }
        var subsAr by remember(current) { mutableStateOf(current.subcategoriesAr.joinToString(", ")) }
        var sortOrderStr by remember(current) { mutableStateOf(current.sortOrder.toString()) }
        var active by remember(current) { mutableStateOf(current.active) }

        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text(if (current.id.isBlank()) "New Category" else "Edit Category") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN) *") })
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Name (AR)") })
                    OutlinedTextField(value = iconKey, onValueChange = { iconKey = it }, label = { Text("Icon Key") })
                    OutlinedTextField(value = colorHex, onValueChange = { colorHex = it }, label = { Text("Color Hex") })
                    OutlinedTextField(value = subsEn, onValueChange = { subsEn = it }, label = { Text("Subcategories EN (comma-separated)") })
                    OutlinedTextField(value = subsAr, onValueChange = { subsAr = it }, label = { Text("Subcategories AR (comma-separated)") })
                    OutlinedTextField(value = sortOrderStr, onValueChange = { sortOrderStr = it }, label = { Text("Sort Order") })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameEn.trim().length >= 2) {
                            val listEn = subsEn.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            val listAr = subsAr.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty { listEn }
                            onSaveCategory(
                                current.copy(
                                    nameEn = nameEn,
                                    nameAr = nameAr.ifBlank { nameEn },
                                    iconKey = iconKey.ifBlank { "category" },
                                    colorHex = colorHex.ifBlank { "#0D2149" },
                                    subcategoriesEn = listEn,
                                    subcategoriesAr = listAr,
                                    sortOrder = sortOrderStr.toLongOrNull() ?: 1L,
                                    active = active
                                )
                            )
                            editingCategory = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingCategory = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Category",
            message = "Delete ${target.localizedName(isArabic)} permanently?",
            isArabic = isArabic,
            onConfirm = {
                onDeleteCategory(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
fun AdminCountriesTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    countries: List<Country>,
    regions: List<Region>,
    onSaveCountry: (Country) -> Unit,
    onDeleteCountry: (String) -> Unit,
    onSaveRegion: (Region) -> Unit,
    onDeleteRegion: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var regionCountryFilter by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var editingCountry by remember { mutableStateOf<Country?>(null) }
    var editingRegion by remember { mutableStateOf<Region?>(null) }

    val filteredRegions = remember(regions, search, regionCountryFilter) {
        regions.filter { r ->
            val matchCountry = regionCountryFilter == null || r.countryId == regionCountryFilter
            val matchSearch = search.isBlank() || r.nameEn.contains(search, true) || r.nameAr.contains(search, true)
            matchCountry && matchSearch
        }
    }
    val pagedRegions = remember(filteredRegions, page) { paginate(filteredRegions, page, pageSize = 8) }

    val countryColumns = listOf(
        AdminTableColumn(if (isArabic) "الدولة" else "Country", 1.5f),
        AdminTableColumn(if (isArabic) "العملة" else "Currency", 0.8f),
        AdminTableColumn(if (isArabic) "المناطق" else "Regions", 0.7f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 0.9f, alignEnd = true)
    )
    val regionColumns = listOf(
        AdminTableColumn(if (isArabic) "المنطقة" else "Region / City", 1.8f),
        AdminTableColumn(if (isArabic) "الدولة" else "Country", 0.7f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 0.9f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_countries_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { editingCountry = Country(id = "", code = "JO", nameEn = "", nameAr = "", currencyCode = "JOD", flagEmoji = "🇯🇴", sortOrder = (countries.size + 1).toLong()) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Country")
                }
                OutlinedButton(
                    onClick = {
                        editingRegion = Region(
                            countryId = regionCountryFilter ?: countries.firstOrNull()?.id ?: "qa",
                            nameEn = "",
                            nameAr = "",
                            active = true,
                            sortOrder = (regions.size + 1).toLong()
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Region")
                }
            }
        }

        item {
            Text(
                if (isArabic) "الدول والعملات (${countries.size})" else "Countries & Currencies (${countries.size})",
                fontWeight = FontWeight.Bold
            )
        }
        item {
            AdminResponsiveTable(
                items = countries,
                columns = countryColumns,
                testTagPrefix = "countries",
                emptyMessage = if (isArabic) "لا توجد دول" else "No countries configured.",
                desktopRowContent = { country ->
                    Text(
                        "${country.flagEmoji} ${country.localizedName(isArabic)}",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1.5f)
                    )
                    Text(country.currencyCode, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.8f))
                    Text(
                        regions.count { it.countryId == country.id }.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(0.7f)
                    )
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (country.active) "ACTIVE" else "INACTIVE")
                    }
                    Row(modifier = Modifier.weight(0.9f), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editingCountry = country }) { Icon(Icons.Default.Edit, contentDescription = "Edit country") }
                        if (adminRole == AdminRole.SUPER_ADMIN) {
                            IconButton(onClick = { onDeleteCountry(country.id) }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                        }
                    }
                },
                mobileCardContent = { country ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${country.flagEmoji} ${country.localizedName(isArabic)} (${country.currencyCode})", fontWeight = FontWeight.Bold)
                                Text(
                                    "ID=${country.id} • Active=${country.active} • Regions=${regions.count { it.countryId == country.id }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editingCountry = country }) { Icon(Icons.Default.Edit, contentDescription = "Edit country") }
                                if (adminRole == AdminRole.SUPER_ADMIN) {
                                    IconButton(onClick = { onDeleteCountry(country.id) }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isArabic) "المناطق والمدن (${regions.size})" else "Regions & Cities (${regions.size})",
                    fontWeight = FontWeight.Bold
                )
                AdminCountryFilterBar(
                    countries = countries,
                    selectedCountryId = regionCountryFilter,
                    onSelectCountry = { regionCountryFilter = it; page = 1 },
                    isArabic = isArabic
                )
                AdminSearchAndPaginationBar(
                    searchQuery = search,
                    onSearchChange = { search = it; page = 1 },
                    searchLabel = if (isArabic) "بحث في المناطق" else "Search regions/municipalities",
                    currentPage = pagedRegions.page,
                    totalPages = pagedRegions.totalPages,
                    totalItems = pagedRegions.totalItems,
                    isArabic = isArabic,
                    onPageChange = { page = it },
                    testTagPrefix = "regions"
                )
            }
        }

        item {
            AdminResponsiveTable(
                items = pagedRegions.items,
                columns = regionColumns,
                testTagPrefix = "regions",
                emptyMessage = if (isArabic) "لا توجد مناطق" else "No regions match the filter.",
                desktopRowContent = { region ->
                    Text(region.localizedName(isArabic), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                    Text(region.countryId.uppercase(), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.7f))
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (region.active) "ACTIVE" else "INACTIVE")
                    }
                    Row(modifier = Modifier.weight(0.9f), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editingRegion = region }) { Icon(Icons.Default.Edit, contentDescription = "Edit region") }
                        if (adminRole == AdminRole.SUPER_ADMIN) {
                            IconButton(onClick = { onDeleteRegion(region.id) }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                        }
                    }
                },
                mobileCardContent = { region ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(region.localizedName(isArabic), fontWeight = FontWeight.Bold)
                                Text(
                                    "${region.countryId.uppercase()} • Active=${region.active}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editingRegion = region }) { Icon(Icons.Default.Edit, contentDescription = "Edit region") }
                                if (adminRole == AdminRole.SUPER_ADMIN) {
                                    IconButton(onClick = { onDeleteRegion(region.id) }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    editingCountry?.let { current ->
        val isNew = current.id.isBlank()
        var code by remember(current) { mutableStateOf(current.code) }
        var nameEn by remember(current) { mutableStateOf(current.nameEn) }
        var nameAr by remember(current) { mutableStateOf(current.nameAr) }
        var currency by remember(current) { mutableStateOf(current.currencyCode) }
        var symbolAr by remember(current) { mutableStateOf(current.currencySymbolAr) }
        var flag by remember(current) { mutableStateOf(current.flagEmoji) }
        var active by remember(current) { mutableStateOf(current.active) }

        AlertDialog(
            onDismissRequest = { editingCountry = null },
            title = { Text(if (isNew) "Add Country" else "Edit Country") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("ISO Code (e.g. QA)") })
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN) *") })
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Name (AR)") })
                    OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency Code") })
                    OutlinedTextField(value = symbolAr, onValueChange = { symbolAr = it }, label = { Text("Currency Symbol (AR)") })
                    OutlinedTextField(value = flag, onValueChange = { flag = it }, label = { Text("Flag Emoji") })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameEn.trim().length >= 2 && code.trim().length >= 2) {
                            onSaveCountry(
                                current.copy(
                                    id = if (isNew) code.trim().lowercase() else current.id,
                                    code = code.trim().uppercase(),
                                    nameEn = nameEn,
                                    nameAr = nameAr.ifBlank { nameEn },
                                    currencyCode = currency.trim().uppercase(),
                                    currencySymbolAr = symbolAr,
                                    flagEmoji = flag,
                                    active = active
                                )
                            )
                            editingCountry = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingCountry = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    editingRegion?.let { current ->
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var nameEn by remember(current) { mutableStateOf(current.nameEn) }
        var nameAr by remember(current) { mutableStateOf(current.nameAr) }
        var sortOrderStr by remember(current) { mutableStateOf(current.sortOrder.toString()) }
        var active by remember(current) { mutableStateOf(current.active) }

        AlertDialog(
            onDismissRequest = { editingRegion = null },
            title = { Text(if (current.id.isBlank()) "Add Region" else "Edit Region") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = countryId == c.id,
                                onClick = { countryId = c.id },
                                label = { Text("${c.flagEmoji} ${c.code}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Region Name (EN) *") })
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Region Name (AR)") })
                    OutlinedTextField(value = sortOrderStr, onValueChange = { sortOrderStr = it }, label = { Text("Sort Order") })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameEn.trim().length >= 2) {
                            onSaveRegion(
                                current.copy(
                                    countryId = countryId,
                                    nameEn = nameEn,
                                    nameAr = nameAr.ifBlank { nameEn },
                                    sortOrder = sortOrderStr.toLongOrNull() ?: 1L,
                                    active = active
                                )
                            )
                            editingRegion = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingRegion = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCouponsTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    coupons: List<Coupon>,
    stores: List<Store>,
    countries: List<Country>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    onSaveCoupon: (Coupon) -> Unit,
    onSetCouponStatus: (String, Boolean, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var page by remember { mutableIntStateOf(1) }
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var deleteTarget by remember { mutableStateOf<Coupon?>(null) }

    val filtered = remember(coupons, search, statusFilter, selectedCountryFilter) {
        coupons.filter { c ->
            val matchCountry = selectedCountryFilter == null || c.countryId == selectedCountryFilter
            val matchStatus = when (statusFilter) {
                "PUBLISHED" -> c.approved && c.published
                "PENDING" -> !c.approved || !c.published
                else -> true
            }
            val matchSearch = search.isBlank() ||
                c.code.contains(search, true) ||
                c.titleEn.contains(search, true) ||
                c.storeNameEn.contains(search, true)
            matchCountry && matchStatus && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val couponColumns = listOf(
        AdminTableColumn(if (isArabic) "الكود والعنوان" else "Code & Title", 1.8f),
        AdminTableColumn(if (isArabic) "الخصم" else "Discount", 0.9f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 1.8f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_coupons_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    val countryId = selectedCountryFilter ?: "qa"
                    val st = stores.firstOrNull { it.countryId == countryId } ?: stores.firstOrNull()
                    editingCoupon = Coupon(
                        countryId = countryId,
                        storeId = st?.id ?: "store_lulu_qa",
                        storeNameEn = st?.nameEn ?: "LuLu Hypermarket Qatar",
                        storeNameAr = st?.nameAr ?: "لولو هايبرماركت قطر",
                        discountLabelEn = "15% OFF",
                        discountLabelAr = "خصم 15%",
                        approved = true,
                        published = true,
                        expiresAtMillis = System.currentTimeMillis() + 30 * 86_400_000L
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Coupon")
            }
        }
        item {
            AdminCountryFilterBar(
                countries = countries,
                selectedCountryId = selectedCountryFilter,
                onSelectCountry = { onSelectCountryFilter(it); page = 1 },
                isArabic = isArabic
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "PUBLISHED", "PENDING")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st; page = 1 },
                        label = { Text(st) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        item {
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = { search = it; page = 1 },
                searchLabel = if (isArabic) "بحث في الكوبونات" else "Search coupons by code or title",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "coupons"
            )
        }
        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = couponColumns,
                testTagPrefix = "coupons",
                emptyMessage = if (isArabic) "لا توجد كوبونات مطابقة" else "No coupons match the filter.",
                desktopRowContent = { coupon ->
                    Column(modifier = Modifier.weight(1.8f)) {
                        Text("${coupon.code} — ${coupon.localizedTitle(isArabic)}", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${coupon.storeNameEn} (${coupon.countryId.uppercase()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        coupon.localizedDiscount(isArabic),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(0.9f)
                    )
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (coupon.approved && coupon.published) "PUBLISHED" else "PENDING")
                    }
                    FlowRow(
                        modifier = Modifier.weight(1.8f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { onSetCouponStatus(coupon.id, true, true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.approveLabel) }
                        OutlinedButton(
                            onClick = { onSetCouponStatus(coupon.id, false, false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.unpublishLabel) }
                        IconButton(onClick = { editingCoupon = coupon }) { Icon(Icons.Default.Edit, contentDescription = "Edit coupon") }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { deleteTarget = coupon }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                        }
                    }
                },
                mobileCardContent = { coupon ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${coupon.code} — ${coupon.localizedTitle(isArabic)}", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                AdminStatusBadge(status = if (coupon.approved && coupon.published) "PUBLISHED" else "PENDING")
                            }
                            Text(
                                "${coupon.storeNameEn} (${coupon.countryId.uppercase()}) • ${coupon.localizedDiscount(isArabic)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onSetCouponStatus(coupon.id, true, true) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.approveLabel) }
                                OutlinedButton(
                                    onClick = { onSetCouponStatus(coupon.id, false, false) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.unpublishLabel) }
                                IconButton(onClick = { editingCoupon = coupon }) { Icon(Icons.Default.Edit, contentDescription = "Edit coupon") }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { deleteTarget = coupon }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    editingCoupon?.let { current ->
        var titleEn by remember(current) { mutableStateOf(current.titleEn) }
        var titleAr by remember(current) { mutableStateOf(current.titleAr) }
        var code by remember(current) { mutableStateOf(current.code) }
        var discEn by remember(current) { mutableStateOf(current.discountLabelEn) }
        var discAr by remember(current) { mutableStateOf(current.discountLabelAr) }
        var termsEn by remember(current) { mutableStateOf(current.termsEn) }
        var instrEn by remember(current) { mutableStateOf(current.instructionsEn) }
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var storeId by remember(current) { mutableStateOf(current.storeId) }
        var approved by remember(current) { mutableStateOf(current.approved) }
        var published by remember(current) { mutableStateOf(current.published) }
        val store = stores.firstOrNull { it.id == storeId }

        AlertDialog(
            onDismissRequest = { editingCoupon = null },
            title = { Text(if (current.id.isBlank()) "Create Coupon" else "Edit Coupon") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN) *") })
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("Title (AR)") })
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Promo Code *") })
                    OutlinedTextField(value = discEn, onValueChange = { discEn = it }, label = { Text("Discount Label (EN)") })
                    OutlinedTextField(value = discAr, onValueChange = { discAr = it }, label = { Text("Discount Label (AR)") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = countryId == c.id,
                                onClick = { countryId = c.id },
                                label = { Text("${c.flagEmoji} ${c.code}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(stores.filter { it.countryId == countryId }.ifEmpty { stores }, key = { it.id }) { st ->
                            FilterChip(
                                selected = storeId == st.id,
                                onClick = { storeId = st.id },
                                label = { Text(st.nameEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = termsEn, onValueChange = { termsEn = it }, label = { Text("Terms") }, minLines = 2)
                    OutlinedTextField(value = instrEn, onValueChange = { instrEn = it }, label = { Text("Instructions") }, minLines = 2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Approved & Published")
                        Switch(checked = approved && published, onCheckedChange = { approved = it; published = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleEn.trim().length >= 2 && code.trim().length >= 2) {
                            onSaveCoupon(
                                current.copy(
                                    titleEn = titleEn,
                                    titleAr = titleAr.ifBlank { titleEn },
                                    code = code.trim().uppercase(),
                                    discountLabelEn = discEn,
                                    discountLabelAr = discAr.ifBlank { discEn },
                                    storeId = store?.id ?: current.storeId.ifBlank { "store_lulu_qa" },
                                    storeNameEn = store?.nameEn ?: current.storeNameEn.ifBlank { "LuLu Hypermarket Qatar" },
                                    storeNameAr = store?.nameAr ?: current.storeNameAr.ifBlank { "لولو هايبرماركت قطر" },
                                    countryId = countryId,
                                    termsEn = termsEn,
                                    termsAr = termsEn,
                                    instructionsEn = instrEn,
                                    instructionsAr = instrEn,
                                    approved = approved,
                                    published = published
                                )
                            )
                            editingCoupon = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingCoupon = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Coupon",
            message = "Delete coupon ${target.code} permanently?",
            isArabic = isArabic,
            onConfirm = {
                onDeleteCoupon(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminContentTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    banners: List<HomepageBanner>,
    broadcasts: List<NotificationItem>,
    countries: List<Country>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    isUploadingMedia: Boolean,
    onUploadMedia: (String, String, Uri, (String) -> Unit) -> Unit,
    onSaveBanner: (HomepageBanner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onSendBroadcast: (String, String, String, String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var editingBanner by remember { mutableStateOf<HomepageBanner?>(null) }
    var showBroadcastDialog by remember { mutableStateOf(false) }

    val filtered = remember(banners, search, selectedCountryFilter) {
        banners.filter { b ->
            val matchCountry = selectedCountryFilter == null || b.countryId == selectedCountryFilter
            val matchSearch = search.isBlank() || b.titleEn.contains(search, true) || b.subtitleEn.contains(search, true)
            matchCountry && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val bannerColumns = listOf(
        AdminTableColumn(if (isArabic) "اللافتة" else "Hero Banner", 2.0f),
        AdminTableColumn(if (isArabic) "الوجهة" else "Target", 0.9f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 0.9f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_content_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        editingBanner = HomepageBanner(
                            countryId = selectedCountryFilter ?: "qa",
                            targetType = "OFFERS",
                            accentColorHex = "#0D2149",
                            active = true,
                            sortOrder = (banners.size + 1).toLong()
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Banner")
                }
                OutlinedButton(
                    onClick = { showBroadcastDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Broadcast Alert")
                }
            }
        }
        item {
            AdminCountryFilterBar(
                countries = countries,
                selectedCountryId = selectedCountryFilter,
                onSelectCountry = { onSelectCountryFilter(it); page = 1 },
                isArabic = isArabic
            )
        }
        item {
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = { search = it; page = 1 },
                searchLabel = if (isArabic) "بحث في اللافتات" else "Search homepage banners",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "banners"
            )
        }
        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = bannerColumns,
                testTagPrefix = "banners",
                emptyMessage = if (isArabic) "لا توجد لافتات" else "No homepage banners match the filter.",
                desktopRowContent = { banner ->
                    Column(modifier = Modifier.weight(2.0f)) {
                        Text(banner.localizedTitle(isArabic), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(banner.localizedSubtitle(isArabic), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Text("${banner.countryId.uppercase()} • ${banner.targetType}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.9f))
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (banner.active) "ACTIVE" else "INACTIVE")
                    }
                    Row(modifier = Modifier.weight(0.9f), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { editingBanner = banner }) { Icon(Icons.Default.Edit, contentDescription = "Edit banner") }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { onDeleteBanner(banner.id) }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                        }
                    }
                },
                mobileCardContent = { banner ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(banner.localizedTitle(isArabic), fontWeight = FontWeight.Bold)
                                Text(
                                    "${banner.countryId.uppercase()} • ${banner.targetType} • ${banner.localizedSubtitle(isArabic)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { editingBanner = banner }) { Icon(Icons.Default.Edit, contentDescription = "Edit banner") }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { onDeleteBanner(banner.id) }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }

        if (broadcasts.isNotEmpty()) {
            item {
                Text(
                    if (isArabic) "الإشعارات العامة المرسلة (${broadcasts.size})" else "Broadcast Notifications (${broadcasts.size})",
                    fontWeight = FontWeight.Bold
                )
            }
            items(broadcasts.take(10), key = { "bc_${it.id}" }) { n ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${n.type}: ${n.localizedTitle(isArabic)}", fontWeight = FontWeight.Bold)
                        Text(n.localizedBody(isArabic), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    editingBanner?.let { current ->
        var titleEn by remember(current) { mutableStateOf(current.titleEn) }
        var titleAr by remember(current) { mutableStateOf(current.titleAr) }
        var subEn by remember(current) { mutableStateOf(current.subtitleEn) }
        var subAr by remember(current) { mutableStateOf(current.subtitleAr) }
        var imageUrl by remember(current) { mutableStateOf(current.imageUrl) }
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var targetType by remember(current) { mutableStateOf(current.targetType) }
        var accentHex by remember(current) { mutableStateOf(current.accentColorHex) }
        var sortOrderStr by remember(current) { mutableStateOf(current.sortOrder.toString()) }
        var active by remember(current) { mutableStateOf(current.active) }

        AlertDialog(
            onDismissRequest = { editingBanner = null },
            title = { Text(if (current.id.isBlank()) "New Homepage Banner" else "Edit Homepage Banner") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Banner Title (EN) *") })
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("Banner Title (AR)") })
                    OutlinedTextField(value = subEn, onValueChange = { subEn = it }, label = { Text("Banner Subtitle (EN)") })
                    OutlinedTextField(value = subAr, onValueChange = { subAr = it }, label = { Text("Banner Subtitle (AR)") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = countryId == c.id,
                                onClick = { countryId = c.id },
                                label = { Text("${c.flagEmoji} ${c.code}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OFFERS", "FLYERS", "COUPONS", "STORES").forEach { tt ->
                            FilterChip(
                                selected = targetType == tt,
                                onClick = { targetType = tt },
                                label = { Text(tt) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    AdminStorageUploadRow(
                        label = "Banner Image URL",
                        urlValue = imageUrl,
                        onUrlChange = { imageUrl = it },
                        folder = "banners/hero",
                        fileNamePrefix = "banner",
                        onUploadMedia = onUploadMedia,
                        isUploading = isUploadingMedia,
                        isArabic = isArabic
                    )
                    OutlinedTextField(value = accentHex, onValueChange = { accentHex = it }, label = { Text("Accent Color Hex") })
                    OutlinedTextField(value = sortOrderStr, onValueChange = { sortOrderStr = it }, label = { Text("Sort Order") })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleEn.trim().length >= 2) {
                            onSaveBanner(
                                current.copy(
                                    titleEn = titleEn,
                                    titleAr = titleAr.ifBlank { titleEn },
                                    subtitleEn = subEn,
                                    subtitleAr = subAr.ifBlank { subEn },
                                    imageUrl = imageUrl.trim(),
                                    countryId = countryId,
                                    targetType = targetType,
                                    accentColorHex = accentHex,
                                    sortOrder = sortOrderStr.toLongOrNull() ?: 1L,
                                    active = active
                                )
                            )
                            editingBanner = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingBanner = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showBroadcastDialog) {
        var titleEn by remember { mutableStateOf("") }
        var titleAr by remember { mutableStateOf("") }
        var bodyEn by remember { mutableStateOf("") }
        var bodyAr by remember { mutableStateOf("") }
        var notifType by remember { mutableStateOf("PROMOTION") }
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("Send Broadcast Notification") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PROMOTION", "NEW_OFFER", "NEW_FLYER", "COUPON", "ANNOUNCEMENT").forEach { t ->
                            FilterChip(
                                selected = notifType == t,
                                onClick = { notifType = t },
                                label = { Text(t) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Alert Title (EN) *") })
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("Alert Title (AR)") })
                    OutlinedTextField(value = bodyEn, onValueChange = { bodyEn = it }, label = { Text("Alert Message (EN) *") }, minLines = 2)
                    OutlinedTextField(value = bodyAr, onValueChange = { bodyAr = it }, label = { Text("Alert Message (AR)") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titleEn.isNotBlank() && bodyEn.isNotBlank()) {
                            onSendBroadcast(
                                notifType,
                                titleEn,
                                titleAr.ifBlank { titleEn },
                                bodyEn,
                                bodyAr.ifBlank { bodyEn }
                            )
                            showBroadcastDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBroadcastDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }
}
