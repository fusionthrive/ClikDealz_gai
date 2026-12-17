package com.dealhub.shopping.ui.screens.admin

import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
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
import com.dealhub.shopping.data.models.Offer
import com.dealhub.shopping.data.models.Product
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.repositories.AiCategorySuggestion
import com.dealhub.shopping.data.repositories.AiOfferDraft
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.formatExpiryDate
import com.dealhub.shopping.utils.formatPrice
import com.dealhub.shopping.viewmodels.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminProductsTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    products: List<Product>,
    categories: List<Category>,
    stores: List<Store>,
    countries: List<Country>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    isUploadingMedia: Boolean,
    onUploadMedia: (String, String, Uri, (String) -> Unit) -> Unit,
    aiCategorySuggestion: UiState<AiCategorySuggestion>?,
    onSuggestCategory: (String, String) -> Unit,
    onClearAiCategory: () -> Unit,
    onSaveProduct: (Product) -> Unit,
    onImportCsv: (String, String) -> Unit,
    onDeleteProduct: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deleteTarget by remember { mutableStateOf<Product?>(null) }
    var showCsv by remember { mutableStateOf(false) }

    val filtered = remember(products, search, selectedCountryFilter, categoryFilter) {
        products.filter { p ->
            val matchCountry = selectedCountryFilter == null || p.countryId == selectedCountryFilter
            val matchCat = categoryFilter == null || p.categoryId == categoryFilter
            val matchSearch = search.isBlank() ||
                p.nameEn.contains(search, true) ||
                p.nameAr.contains(search, true) ||
                p.brandName.contains(search, true)
            matchCountry && matchCat && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val productColumns = listOf(
        AdminTableColumn(if (isArabic) "المنتج" else "Product / Brand", 1.9f),
        AdminTableColumn(if (isArabic) "الفئة" else "Category", 0.9f),
        AdminTableColumn(if (isArabic) "الدولة" else "Country", 0.6f),
        AdminTableColumn(if (isArabic) "السعر" else "Base Price", 0.9f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 0.9f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_products_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        onClearAiCategory()
                        val defaultCountry = selectedCountryFilter ?: "qa"
                        val defaultCurr = countries.firstOrNull { it.id == defaultCountry }?.currencyCode ?: "QAR"
                        editingProduct = Product(
                            countryId = defaultCountry,
                            currency = defaultCurr,
                            categoryId = categories.firstOrNull()?.id ?: "grocery",
                            storeId = stores.firstOrNull { it.countryId == defaultCountry }?.id
                                ?: stores.firstOrNull()?.id ?: "store_lulu_qa",
                            active = true
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("admin_add_product_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Product")
                }
                OutlinedButton(
                    onClick = { showCsv = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.importCsv)
                }
            }
        }
        item {
            AdminCountryFilterBar(
                countries = countries,
                selectedCountryId = selectedCountryFilter,
                onSelectCountry = {
                    onSelectCountryFilter(it)
                    page = 1
                },
                isArabic = isArabic
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null; page = 1 },
                        label = { Text(strings.allLabel) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat.id,
                        onClick = { categoryFilter = cat.id; page = 1 },
                        label = { Text(cat.localizedName(isArabic)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        item {
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = { search = it; page = 1 },
                searchLabel = if (isArabic) "بحث في المنتجات" else "Search products by name or brand",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "products"
            )
        }

        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = productColumns,
                testTagPrefix = "products",
                emptyMessage = if (isArabic) "لا توجد منتجات مطابقة" else "No products match the current filter.",
                desktopRowContent = { prod ->
                    Column(modifier = Modifier.weight(1.9f)) {
                        Text(prod.localizedName(isArabic), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(prod.brandName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Text(prod.categoryId, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(prod.countryId.uppercase(), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.6f))
                    Text(
                        text = formatPrice(prod.basePrice, prod.currency, isArabic),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.9f)
                    )
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (prod.active) "ACTIVE" else "INACTIVE")
                    }
                    Row(modifier = Modifier.weight(0.9f), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = {
                            onClearAiCategory()
                            editingProduct = prod
                        }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit product")
                        }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { deleteTarget = prod }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                            }
                        }
                    }
                },
                mobileCardContent = { prod ->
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
                                Text(prod.localizedName(isArabic), fontWeight = FontWeight.Bold)
                                Text(
                                    "${prod.brandName} • ${prod.categoryId} • ${prod.countryId.uppercase()} • ${formatPrice(prod.basePrice, prod.currency, isArabic)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    onClearAiCategory()
                                    editingProduct = prod
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit product")
                                }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { deleteTarget = prod }) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                                    }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    editingProduct?.let { current ->
        var nameEn by remember(current) { mutableStateOf(current.nameEn) }
        var nameAr by remember(current) { mutableStateOf(current.nameAr) }
        var descEn by remember(current) { mutableStateOf(current.descriptionEn) }
        var brand by remember(current) { mutableStateOf(current.brandName) }
        var price by remember(current) { mutableStateOf(if (current.basePrice > 0) current.basePrice.toString() else "99") }
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var currency by remember(current) { mutableStateOf(current.currency) }
        var categoryId by remember(current) { mutableStateOf(current.categoryId.ifBlank { "grocery" }) }
        var subcategory by remember(current) { mutableStateOf(current.subcategory) }
        var storeId by remember(current) { mutableStateOf(current.storeId.ifBlank { stores.firstOrNull()?.id ?: "store_lulu_qa" }) }
        var imageUrl by remember(current) { mutableStateOf(current.imageUrls.firstOrNull().orEmpty()) }
        var trending by remember(current) { mutableStateOf(current.trending) }
        var active by remember(current) { mutableStateOf(current.active) }

        LaunchedEffect(aiCategorySuggestion) {
            if (aiCategorySuggestion is UiState.Success) {
                categoryId = aiCategorySuggestion.data.categoryId
                subcategory = aiCategorySuggestion.data.subcategory
            }
        }

        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text(if (current.id.isBlank()) "Add Product" else "Edit Product") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN) *") })
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Name (AR)") })
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") })
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Base Price ($currency)") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = countryId == c.id,
                                onClick = {
                                    countryId = c.id
                                    currency = c.currencyCode
                                },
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
                    OutlinedButton(
                        onClick = { onSuggestCategory(nameEn, brand) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Suggest Category")
                    }
                    if (aiCategorySuggestion is UiState.Loading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    OutlinedTextField(value = categoryId, onValueChange = { categoryId = it }, label = { Text("Category ID") })
                    OutlinedTextField(value = subcategory, onValueChange = { subcategory = it }, label = { Text("Subcategory") })
                    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (EN)") }, minLines = 2)
                    AdminStorageUploadRow(
                        label = "Product Image URL",
                        urlValue = imageUrl,
                        onUrlChange = { imageUrl = it },
                        folder = "products/items",
                        fileNamePrefix = "product",
                        onUploadMedia = onUploadMedia,
                        isUploading = isUploadingMedia,
                        isArabic = isArabic
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Trending")
                        Switch(checked = trending, onCheckedChange = { trending = it })
                    }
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
                            onSaveProduct(
                                current.copy(
                                    nameEn = nameEn,
                                    nameAr = nameAr.ifBlank { nameEn },
                                    descriptionEn = descEn,
                                    descriptionAr = descEn,
                                    brandName = brand,
                                    basePrice = price.toDoubleOrNull() ?: 0.0,
                                    categoryId = categoryId,
                                    subcategory = subcategory,
                                    storeId = storeId,
                                    countryId = countryId,
                                    currency = currency,
                                    imageUrls = if (imageUrl.isNotBlank()) listOf(imageUrl.trim()) else emptyList(),
                                    trending = trending,
                                    active = active
                                )
                            )
                            editingProduct = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingProduct = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showCsv) {
        var csv by remember { mutableStateOf("nameEn,nameAr,brand,price,categoryId,storeId\nBasmati Rice 5kg,أرز بسمتي 5 كغ,India Gate,38.0,grocery,store_lulu_qa") }
        AlertDialog(
            onDismissRequest = { showCsv = false },
            title = { Text(strings.importCsv) },
            text = {
                OutlinedTextField(value = csv, onValueChange = { csv = it }, minLines = 5, label = { Text("CSV Rows") })
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportCsv(csv, selectedCountryFilter ?: "qa")
                        showCsv = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.importCsv) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCsv = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Product",
            message = "Delete ${target.localizedName(isArabic)} permanently?",
            isArabic = isArabic,
            onConfirm = {
                onDeleteProduct(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminOffersTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    offers: List<Offer>,
    stores: List<Store>,
    categories: List<Category>,
    countries: List<Country>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    isUploadingMedia: Boolean,
    onUploadMedia: (String, String, Uri, (String) -> Unit) -> Unit,
    aiOfferDraft: UiState<AiOfferDraft>?,
    onGenerateAiDraft: (String, String, Double, Double, String) -> Unit,
    onClearAiDraft: () -> Unit,
    onSaveOffer: (Offer) -> Unit,
    onDuplicateOffer: (Offer) -> Unit,
    onSetOfferStatus: (String, String, Boolean) -> Unit,
    onDeleteOffer: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var page by remember { mutableIntStateOf(1) }
    var editingOffer by remember { mutableStateOf<Offer?>(null) }
    var deleteTarget by remember { mutableStateOf<Offer?>(null) }

    val statuses = listOf("ALL", "DRAFT", "PENDING", "APPROVED", "PUBLISHED", "REJECTED", "EXPIRED")
    val filtered = remember(offers, search, statusFilter, selectedCountryFilter) {
        offers.filter { o ->
            val matchCountry = selectedCountryFilter == null || o.countryId == selectedCountryFilter
            val matchStatus = statusFilter == "ALL" || o.status.equals(statusFilter, ignoreCase = true)
            val matchSearch = search.isBlank() ||
                o.titleEn.contains(search, true) ||
                o.titleAr.contains(search, true) ||
                o.storeNameEn.contains(search, true) ||
                o.brandName.contains(search, true)
            matchCountry && matchStatus && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val offerColumns = listOf(
        AdminTableColumn(if (isArabic) "العرض والمتجر" else "Offer & Store", 1.8f),
        AdminTableColumn(if (isArabic) "الخصم" else "Pricing", 0.9f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "الانتهاء" else "Expires", 0.9f),
        AdminTableColumn(if (isArabic) "إجراءات" else "Actions", 2.2f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_offers_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    onClearAiDraft()
                    val defaultCountry = selectedCountryFilter ?: "qa"
                    val curr = countries.firstOrNull { it.id == defaultCountry }?.currencyCode ?: "QAR"
                    val st = stores.firstOrNull { it.countryId == defaultCountry } ?: stores.firstOrNull()
                    editingOffer = Offer(
                        countryId = defaultCountry,
                        currency = curr,
                        storeId = st?.id ?: "store_lulu_qa",
                        storeNameEn = st?.nameEn ?: "LuLu Hypermarket Qatar",
                        storeNameAr = st?.nameAr ?: "لولو هايبرماركت قطر",
                        categoryId = categories.firstOrNull()?.id ?: "grocery",
                        originalPrice = 200.0,
                        discountedPrice = 140.0,
                        discountPercent = 30L,
                        status = "DRAFT",
                        published = false,
                        expiresAtMillis = System.currentTimeMillis() + 14 * 86_400_000L
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_add_offer_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "إنشاء عرض جديد" else "Create New Offer")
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
                items(statuses) { st ->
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
                searchLabel = if (isArabic) "بحث في العروض" else "Search offers by title, store, or brand",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "offers"
            )
        }

        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = offerColumns,
                testTagPrefix = "offers",
                emptyMessage = if (isArabic) "لا توجد عروض مطابقة" else "No offers match the current filter.",
                desktopRowContent = { offer ->
                    Column(modifier = Modifier.weight(1.8f)) {
                        Text(offer.localizedTitle(isArabic), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${offer.localizedStoreName(isArabic)} (${offer.countryId.uppercase()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(0.9f)) {
                        Text(
                            text = "-${offer.discountPercent}%",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = formatPrice(offer.discountedPrice, offer.currency, isArabic),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (offer.published) "PUBLISHED" else offer.status)
                    }
                    Text(
                        text = formatExpiryDate(offer.expiresAtMillis, isArabic),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(0.9f)
                    )
                    FlowRow(
                        modifier = Modifier.weight(2.2f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onSetOfferStatus(offer.id, "APPROVED", false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.approveLabel) }
                        Button(
                            onClick = { onSetOfferStatus(offer.id, "PUBLISHED", true) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.publishLabel) }
                        OutlinedButton(
                            onClick = { onSetOfferStatus(offer.id, "DRAFT", false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.unpublishLabel) }
                        OutlinedButton(
                            onClick = { onSetOfferStatus(offer.id, "REJECTED", false) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text(strings.rejectLabel) }
                        IconButton(onClick = {
                            onClearAiDraft()
                            editingOffer = offer
                        }) { Icon(Icons.Default.Edit, contentDescription = "Edit offer") }
                        IconButton(onClick = { onDuplicateOffer(offer) }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate offer")
                        }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { deleteTarget = offer }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                            }
                        }
                    }
                },
                mobileCardContent = { offer ->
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
                                Text(
                                    offer.localizedTitle(isArabic),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                AdminStatusBadge(status = if (offer.published) "PUBLISHED" else offer.status)
                            }
                            Text(
                                "${offer.storeNameEn} (${offer.countryId.uppercase()}) • -${offer.discountPercent}% • Exp: ${formatExpiryDate(offer.expiresAtMillis, isArabic)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onSetOfferStatus(offer.id, "APPROVED", false) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.approveLabel) }
                                Button(
                                    onClick = { onSetOfferStatus(offer.id, "PUBLISHED", true) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.publishLabel) }
                                OutlinedButton(
                                    onClick = { onSetOfferStatus(offer.id, "DRAFT", false) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.unpublishLabel) }
                                OutlinedButton(
                                    onClick = { onSetOfferStatus(offer.id, "REJECTED", false) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text(strings.rejectLabel) }
                                IconButton(onClick = {
                                    onClearAiDraft()
                                    editingOffer = offer
                                }) { Icon(Icons.Default.Edit, contentDescription = "Edit offer") }
                                IconButton(onClick = { onDuplicateOffer(offer) }) { Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate offer") }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { deleteTarget = offer }) { Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel) }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    editingOffer?.let { current ->
        var titleEn by remember(current) { mutableStateOf(current.titleEn) }
        var titleAr by remember(current) { mutableStateOf(current.titleAr) }
        var descEn by remember(current) { mutableStateOf(current.descriptionEn) }
        var descAr by remember(current) { mutableStateOf(current.descriptionAr) }
        var brand by remember(current) { mutableStateOf(current.brandName) }
        var origPrice by remember(current) { mutableStateOf(current.originalPrice.toString()) }
        var discPrice by remember(current) { mutableStateOf(current.discountedPrice.toString()) }
        var externalUrl by remember(current) { mutableStateOf(current.externalUrl) }
        var imageUrl by remember(current) { mutableStateOf(current.imageUrls.firstOrNull().orEmpty()) }
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var currency by remember(current) { mutableStateOf(current.currency) }
        var selectedStoreId by remember(current) { mutableStateOf(current.storeId) }
        var selectedCatId by remember(current) { mutableStateOf(current.categoryId) }
        var featured by remember(current) { mutableStateOf(current.featured) }
        var trending by remember(current) { mutableStateOf(current.trending) }
        var expiryDays by remember(current) { mutableStateOf("14") }

        val selectedStore = stores.firstOrNull { it.id == selectedStoreId }

        LaunchedEffect(aiOfferDraft) {
            if (aiOfferDraft is UiState.Success) {
                titleEn = aiOfferDraft.data.titleEn
                titleAr = aiOfferDraft.data.titleAr
                descEn = aiOfferDraft.data.descriptionEn
                descAr = aiOfferDraft.data.descriptionAr
            }
        }

        AlertDialog(
            onDismissRequest = { editingOffer = null },
            title = { Text(if (current.id.isBlank()) "Create Offer (Draft for Approval)" else "Edit Offer") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (EN) *") })
                    OutlinedTextField(value = titleAr, onValueChange = { titleAr = it }, label = { Text("Title (AR)") })
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") })
                    OutlinedTextField(value = origPrice, onValueChange = { origPrice = it }, label = { Text("Original Price ($currency)") })
                    OutlinedTextField(value = discPrice, onValueChange = { discPrice = it }, label = { Text("Discounted Price ($currency)") })
                    OutlinedTextField(value = expiryDays, onValueChange = { expiryDays = it }, label = { Text("Extend / Valid Days") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(countries, key = { it.id }) { c ->
                            FilterChip(
                                selected = countryId == c.id,
                                onClick = { countryId = c.id; currency = c.currencyCode },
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
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = selectedCatId == cat.id,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.localizedName(isArabic)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onGenerateAiDraft(
                                titleEn.ifBlank { "Special Retail Offer" },
                                selectedStore?.nameEn ?: "LuLu Qatar",
                                origPrice.toDoubleOrNull() ?: 200.0,
                                discPrice.toDoubleOrNull() ?: 140.0,
                                currency
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("AI Draft Bilingual Copy")
                    }
                    if (aiOfferDraft is UiState.Loading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Text(
                        "Note: Offers remain DRAFT/unapproved until explicitly approved & published.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (EN)") }, minLines = 2)
                    OutlinedTextField(value = descAr, onValueChange = { descAr = it }, label = { Text("Description (AR)") }, minLines = 2)
                    OutlinedTextField(value = externalUrl, onValueChange = { externalUrl = it }, label = { Text("External Store Link") })
                    AdminStorageUploadRow(
                        label = "Offer Image URL",
                        urlValue = imageUrl,
                        onUrlChange = { imageUrl = it },
                        folder = "products/offers",
                        fileNamePrefix = "offer",
                        onUploadMedia = onUploadMedia,
                        isUploading = isUploadingMedia,
                        isArabic = isArabic
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Featured")
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Trending")
                        Switch(checked = trending, onCheckedChange = { trending = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val oPrice = origPrice.toDoubleOrNull() ?: 0.0
                        val dPrice = discPrice.toDoubleOrNull() ?: 0.0
                        val pct = if (oPrice > 0 && dPrice < oPrice) (((oPrice - dPrice) / oPrice) * 100).toLong().coerceIn(0L, 99L) else 0L
                        val days = expiryDays.toLongOrNull()?.coerceIn(1L, 365L) ?: 14L
                        if (titleEn.trim().length >= 2) {
                            onSaveOffer(
                                current.copy(
                                    titleEn = titleEn,
                                    titleAr = titleAr.ifBlank { titleEn },
                                    descriptionEn = descEn,
                                    descriptionAr = descAr.ifBlank { descEn },
                                    brandName = brand,
                                    categoryId = selectedCatId,
                                    storeId = selectedStore?.id ?: current.storeId.ifBlank { "store_lulu_qa" },
                                    storeNameEn = selectedStore?.nameEn ?: current.storeNameEn.ifBlank { "LuLu Hypermarket Qatar" },
                                    storeNameAr = selectedStore?.nameAr ?: current.storeNameAr.ifBlank { "لولو هايبرماركت قطر" },
                                    countryId = countryId,
                                    imageUrls = if (imageUrl.isNotBlank()) listOf(imageUrl.trim()) else current.imageUrls,
                                    originalPrice = oPrice,
                                    discountedPrice = dPrice,
                                    discountPercent = pct,
                                    currency = currency,
                                    externalUrl = externalUrl,
                                    featured = featured,
                                    trending = trending,
                                    expiresAtMillis = if (current.id.isBlank() || expiryDays != "14") {
                                        System.currentTimeMillis() + days * 86_400_000L
                                    } else {
                                        current.expiresAtMillis
                                    }
                                )
                            )
                            editingOffer = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingOffer = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Offer",
            message = "Delete ${target.localizedTitle(isArabic)} permanently?",
            isArabic = isArabic,
            onConfirm = {
                onDeleteOffer(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
