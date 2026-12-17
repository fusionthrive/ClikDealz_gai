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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Storefront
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
import com.dealhub.shopping.data.models.AdminUser
import com.dealhub.shopping.data.models.BusinessSubmission
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.data.models.Region
import com.dealhub.shopping.data.models.RoleDefinition
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.data.models.StoreBranch
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.utils.LocalAppStrings

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUsersTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    users: List<UserProfile>,
    adminUsers: List<AdminUser>,
    roles: List<RoleDefinition>,
    countries: List<Country>,
    onUpdateUserStatus: (String, String) -> Unit,
    onAssignAdminRole: (String, String, String, AdminRole, Boolean, List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var page by remember { mutableIntStateOf(1) }
    var selectedUserForRole by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = remember(users, search, statusFilter) {
        users.filter { u ->
            val matchStatus = statusFilter == "ALL" || u.status.equals(statusFilter, ignoreCase = true)
            val matchSearch = search.isBlank() ||
                u.displayName.contains(search, true) ||
                u.email.contains(search, true)
            matchStatus && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val userColumns = listOf(
        AdminTableColumn(if (isArabic) "المستخدم" else "User", 1.8f),
        AdminTableColumn(if (isArabic) "الدولة / الصلاحية" else "Country / Role", 1.2f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.9f),
        AdminTableColumn(if (isArabic) "الإجراءات" else "Actions", 2.1f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_users_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "ACTIVE", "SUSPENDED", "DEACTIVATED")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = {
                            statusFilter = st
                            page = 1
                        },
                        label = { Text(st) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
        item {
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = {
                    search = it
                    page = 1
                },
                searchLabel = if (isArabic) "بحث عن مستخدم" else "Search users by name or email",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "users"
            )
        }

        if (adminUsers.isNotEmpty()) {
            item {
                Text(
                    text = if (isArabic) "فريق الإدارة والأدوار (${adminUsers.size})" else "Verified Admin Team (${adminUsers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                val chunked = adminUsers.chunked(if (layout.isTabletOrDesktop) 2 else 1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunked.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { adm ->
                                Card(
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = adm.displayName.ifBlank { adm.email },
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            AdminStatusBadge(status = adm.role)
                                        }
                                        Text(
                                            text = "${adm.email} • Active=${adm.active} • Countries=${adm.assignedCountries.joinToString()}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                            if (layout.isTabletOrDesktop && pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (roles.isNotEmpty()) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    roles.forEach { rd ->
                        FilterChip(
                            selected = false,
                            onClick = {},
                            label = { Text("${if (isArabic) rd.nameAr else rd.nameEn} (${rd.permissions.size})") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = userColumns,
                testTagPrefix = "users",
                emptyMessage = if (isArabic) "لا يوجد مستخدمون مطابقون" else "No matching users found.",
                desktopRowContent = { user ->
                    val uid = user.userId.ifBlank { user.id }
                    val existingAdmin = adminUsers.firstOrNull { it.uid == uid }
                    Column(modifier = Modifier.weight(1.8f)) {
                        Text(
                            text = user.displayName.ifBlank { user.email },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(modifier = Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(user.preferredCountryId.uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        if (existingAdmin != null) {
                            Text(
                                text = existingAdmin.role,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(0.9f)) {
                        AdminStatusBadge(status = user.status)
                    }
                    FlowRow(
                        modifier = Modifier.weight(2.1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onUpdateUserStatus(uid, "ACTIVE") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Active") }
                        OutlinedButton(
                            onClick = { onUpdateUserStatus(uid, "SUSPENDED") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Suspend") }
                        OutlinedButton(
                            onClick = { onUpdateUserStatus(uid, "DEACTIVATED") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Deactivate") }
                        if (adminRole.canAssignRoles()) {
                            Button(
                                onClick = { selectedUserForRole = user },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Assign Role") }
                        }
                    }
                },
                mobileCardContent = { user ->
                    val uid = user.userId.ifBlank { user.id }
                    val existingAdmin = adminUsers.firstOrNull { it.uid == uid }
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName.ifBlank { user.email },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${user.email} • ${user.preferredCountryId.uppercase()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                AdminStatusBadge(status = user.status)
                            }
                            if (existingAdmin != null) {
                                Text(
                                    text = "Admin: ${existingAdmin.role} (active=${existingAdmin.active}, countries=${existingAdmin.assignedCountries.joinToString()})",
                                    color = MaterialTheme.colorScheme.secondary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onUpdateUserStatus(uid, "ACTIVE") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Active") }
                                OutlinedButton(
                                    onClick = { onUpdateUserStatus(uid, "SUSPENDED") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Suspend") }
                                OutlinedButton(
                                    onClick = { onUpdateUserStatus(uid, "DEACTIVATED") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) { Text("Deactivate") }
                                if (adminRole.canAssignRoles()) {
                                    Button(
                                        onClick = { selectedUserForRole = user },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) { Text("Assign Role") }
                                }
                            }
                        }
                    }
                }
            )
        }
    }

    selectedUserForRole?.let { target ->
        val uid = target.userId.ifBlank { target.id }
        val existingAdmin = adminUsers.firstOrNull { it.uid == uid }
        var chosenRole by remember(target) {
            mutableStateOf(AdminRole.fromRaw(existingAdmin?.role).takeIf { it != AdminRole.CUSTOMER } ?: AdminRole.MODERATOR)
        }
        var active by remember(target) { mutableStateOf(existingAdmin?.active ?: true) }
        var assigned by remember(target) {
            mutableStateOf(existingAdmin?.assignedCountries?.ifEmpty { listOf("qa") } ?: listOf("qa"))
        }

        AlertDialog(
            onDismissRequest = { selectedUserForRole = null },
            title = { Text("Assign Admin Role: ${target.displayName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Role", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AdminRole.entries.filter { it != AdminRole.CUSTOMER }.forEach { r ->
                            FilterChip(
                                selected = chosenRole == r,
                                onClick = { chosenRole = r },
                                label = { Text(r.titleEn) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Admin Active")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                    Text("Assigned Countries", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        countries.forEach { c ->
                            val selected = c.id in assigned
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    assigned = if (selected) {
                                        (assigned - c.id).ifEmpty { listOf(c.id) }
                                    } else {
                                        assigned + c.id
                                    }
                                },
                                label = { Text("${c.flagEmoji} ${c.code}") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAssignAdminRole(uid, target.email, target.displayName, chosenRole, active, assigned)
                        selectedUserForRole = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { selectedUserForRole = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminStoresTab(
    isArabic: Boolean,
    adminRole: AdminRole,
    stores: List<Store>,
    branches: List<StoreBranch>,
    countries: List<Country>,
    regions: List<Region>,
    submissions: List<BusinessSubmission>,
    selectedCountryFilter: String?,
    onSelectCountryFilter: (String?) -> Unit,
    isUploadingMedia: Boolean,
    onUploadMedia: (String, String, Uri, (String) -> Unit) -> Unit,
    onSaveStore: (Store) -> Unit,
    onSaveBranch: (StoreBranch) -> Unit,
    onDeleteStore: (String) -> Unit,
    onDeleteBranch: (String) -> Unit,
    onReviewSubmission: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val layout = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var editingStore by remember { mutableStateOf<Store?>(null) }
    var managingBranchesFor by remember { mutableStateOf<Store?>(null) }
    var deleteTarget by remember { mutableStateOf<Store?>(null) }

    val filtered = remember(stores, search, selectedCountryFilter) {
        stores.filter { s ->
            val matchCountry = selectedCountryFilter == null || s.countryId == selectedCountryFilter
            val matchSearch = search.isBlank() ||
                s.nameEn.contains(search, true) ||
                s.nameAr.contains(search, true) ||
                s.addressEn.contains(search, true)
            matchCountry && matchSearch
        }
    }
    val paged = remember(filtered, page) { paginate(filtered, page, pageSize = 8) }

    val storeColumns = listOf(
        AdminTableColumn(if (isArabic) "المتجر" else "Store", 1.8f),
        AdminTableColumn(if (isArabic) "الدولة" else "Country", 0.7f),
        AdminTableColumn(if (isArabic) "الفروع" else "Branches", 0.8f),
        AdminTableColumn(if (isArabic) "الحالة" else "Status", 0.8f),
        AdminTableColumn(if (isArabic) "الإجراءات" else "Actions", 1.2f, alignEnd = true)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_stores_tab"),
        contentPadding = PaddingValues(layout.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    editingStore = Store(countryId = selectedCountryFilter ?: "qa", regionIds = listOf("qa_doha"), active = true, popular = true)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("admin_add_store_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "إضافة متجر جديد" else "Add Store")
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
            AdminSearchAndPaginationBar(
                searchQuery = search,
                onSearchChange = {
                    search = it
                    page = 1
                },
                searchLabel = if (isArabic) "بحث في المتاجر" else "Search stores by name or address",
                currentPage = paged.page,
                totalPages = paged.totalPages,
                totalItems = paged.totalItems,
                isArabic = isArabic,
                onPageChange = { page = it },
                testTagPrefix = "stores"
            )
        }

        val pendingSubs = submissions.filter { it.status == "PENDING" }
        if (pendingSubs.isNotEmpty()) {
            item {
                Text(
                    if (isArabic) "طلبات المتاجر والعروض المعلقة (${pendingSubs.size})" else "Pending Business Submissions (${pendingSubs.size})",
                    fontWeight = FontWeight.Bold
                )
            }
            items(pendingSubs, key = { it.id }) { sub ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${sub.submissionType}: ${sub.title} (${sub.countryId.uppercase()})", fontWeight = FontWeight.Bold)
                        Text(sub.notes, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onReviewSubmission(sub.id, "APPROVED") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(strings.approveLabel) }
                            OutlinedButton(
                                onClick = { onReviewSubmission(sub.id, "REJECTED") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text(strings.rejectLabel) }
                        }
                    }
                }
            }
        }

        item {
            AdminResponsiveTable(
                items = paged.items,
                columns = storeColumns,
                testTagPrefix = "stores",
                emptyMessage = if (isArabic) "لا توجد متاجر مطابقة" else "No stores match the current filter.",
                desktopRowContent = { store ->
                    val branchCount = branches.count { it.storeId == store.id }
                    Column(modifier = Modifier.weight(1.8f)) {
                        Text(store.localizedName(isArabic), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            store.localizedAddress(isArabic),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(store.countryId.uppercase(), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.7f))
                    Text(
                        text = branchCount.toString(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        modifier = Modifier.weight(0.8f)
                    )
                    Box(modifier = Modifier.weight(0.8f)) {
                        AdminStatusBadge(status = if (store.active) "ACTIVE" else "INACTIVE")
                    }
                    Row(
                        modifier = Modifier.weight(1.2f),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { managingBranchesFor = store }) {
                            Icon(Icons.Default.Storefront, contentDescription = "Manage branches")
                        }
                        IconButton(onClick = { editingStore = store }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit store")
                        }
                        if (adminRole.canDeleteEntities()) {
                            IconButton(onClick = { deleteTarget = store }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                            }
                        }
                    }
                },
                mobileCardContent = { store ->
                    val branchCount = branches.count { it.storeId == store.id }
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(store.localizedName(isArabic), fontWeight = FontWeight.Bold)
                                Text(
                                    "${store.countryId.uppercase()} • Branches: $branchCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                AdminStatusBadge(status = if (store.active) "ACTIVE" else "INACTIVE")
                            }
                            Row {
                                IconButton(onClick = { managingBranchesFor = store }) {
                                    Icon(Icons.Default.Storefront, contentDescription = "Manage branches")
                                }
                                IconButton(onClick = { editingStore = store }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit store")
                                }
                                if (adminRole.canDeleteEntities()) {
                                    IconButton(onClick = { deleteTarget = store }) {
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

    editingStore?.let { current ->
        var nameEn by remember(current) { mutableStateOf(current.nameEn) }
        var nameAr by remember(current) { mutableStateOf(current.nameAr) }
        var descEn by remember(current) { mutableStateOf(current.descriptionEn) }
        var descAr by remember(current) { mutableStateOf(current.descriptionAr) }
        var addrEn by remember(current) { mutableStateOf(current.addressEn.ifBlank { "Doha, Qatar" }) }
        var addrAr by remember(current) { mutableStateOf(current.addressAr) }
        var phone by remember(current) { mutableStateOf(current.phone.ifBlank { "+974 " }) }
        var website by remember(current) { mutableStateOf(current.website) }
        var hours by remember(current) { mutableStateOf(current.openingHours) }
        var logoUrl by remember(current) { mutableStateOf(current.logoUrl) }
        var countryId by remember(current) { mutableStateOf(current.countryId) }
        var popular by remember(current) { mutableStateOf(current.popular) }
        var active by remember(current) { mutableStateOf(current.active) }

        AlertDialog(
            onDismissRequest = { editingStore = null },
            title = { Text(if (current.id.isBlank()) "New Store" else "Edit Store") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (EN) *") })
                    OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Name (AR)") })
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
                    AdminStorageUploadRow(
                        label = "Logo URL",
                        urlValue = logoUrl,
                        onUrlChange = { logoUrl = it },
                        folder = "stores/logos",
                        fileNamePrefix = "store_logo",
                        onUploadMedia = onUploadMedia,
                        isUploading = isUploadingMedia,
                        isArabic = isArabic
                    )
                    OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (EN)") }, minLines = 2)
                    OutlinedTextField(value = descAr, onValueChange = { descAr = it }, label = { Text("Description (AR)") }, minLines = 2)
                    OutlinedTextField(value = addrEn, onValueChange = { addrEn = it }, label = { Text("Address (EN)") })
                    OutlinedTextField(value = addrAr, onValueChange = { addrAr = it }, label = { Text("Address (AR)") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") })
                    OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text("Website") })
                    OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Opening Hours") })
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Popular Store")
                        Switch(checked = popular, onCheckedChange = { popular = it })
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
                            onSaveStore(
                                current.copy(
                                    nameEn = nameEn,
                                    nameAr = nameAr.ifBlank { nameEn },
                                    descriptionEn = descEn,
                                    descriptionAr = descAr.ifBlank { descEn },
                                    logoUrl = logoUrl,
                                    countryId = countryId,
                                    addressEn = addrEn,
                                    addressAr = addrAr.ifBlank { addrEn },
                                    phone = phone,
                                    website = website,
                                    openingHours = hours,
                                    popular = popular,
                                    active = active
                                )
                            )
                            editingStore = null
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingStore = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    managingBranchesFor?.let { store ->
        val storeBranches = branches.filter { it.storeId == store.id }
        val countryRegions = regions.filter { it.countryId == store.countryId }
        var editingBranch by remember(store) { mutableStateOf<StoreBranch?>(null) }

        AlertDialog(
            onDismissRequest = { managingBranchesFor = null },
            title = { Text("Branches: ${store.localizedName(isArabic)}") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            editingBranch = StoreBranch(
                                storeId = store.id,
                                countryId = store.countryId,
                                regionId = countryRegions.firstOrNull()?.id ?: "${store.countryId}_main",
                                openingHours = store.openingHours,
                                active = true
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Branch")
                    }
                    storeBranches.forEach { br ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(br.localizedName(isArabic), fontWeight = FontWeight.Bold)
                                    Text("${br.regionId} • ${br.phone}", style = MaterialTheme.typography.bodySmall)
                                }
                                Row {
                                    IconButton(onClick = { editingBranch = br }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit branch")
                                    }
                                    if (adminRole.canDeleteEntities()) {
                                        IconButton(onClick = { onDeleteBranch(br.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete branch")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { managingBranchesFor = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Done") }
            }
        )

        editingBranch?.let { br ->
            var nameEn by remember(br) { mutableStateOf(br.nameEn) }
            var nameAr by remember(br) { mutableStateOf(br.nameAr) }
            var addrEn by remember(br) { mutableStateOf(br.addressEn) }
            var phone by remember(br) { mutableStateOf(br.phone) }
            var regionId by remember(br) { mutableStateOf(br.regionId) }
            var active by remember(br) { mutableStateOf(br.active) }

            AlertDialog(
                onDismissRequest = { editingBranch = null },
                title = { Text(if (br.id.isBlank()) "New Branch" else "Edit Branch") },
                text = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Branch Name (EN) *") })
                        OutlinedTextField(value = nameAr, onValueChange = { nameAr = it }, label = { Text("Branch Name (AR)") })
                        if (countryRegions.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                countryRegions.forEach { r ->
                                    FilterChip(
                                        selected = regionId == r.id,
                                        onClick = { regionId = r.id },
                                        label = { Text(r.localizedName(isArabic)) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(value = addrEn, onValueChange = { addrEn = it }, label = { Text("Address") })
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") })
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
                                onSaveBranch(
                                    br.copy(
                                        nameEn = nameEn,
                                        nameAr = nameAr.ifBlank { nameEn },
                                        regionId = regionId,
                                        addressEn = addrEn,
                                        addressAr = addrEn,
                                        phone = phone,
                                        active = active
                                    )
                                )
                                editingBranch = null
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(strings.saveLabel) }
                },
                dismissButton = {
                    TextButton(
                        onClick = { editingBranch = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(strings.cancelLabel) }
                }
            )
        }
    }

    deleteTarget?.let { target ->
        ConfirmDeleteDialog(
            title = if (isArabic) "حذف المتجر" else "Delete Store",
            message = "Delete ${target.localizedName(isArabic)} permanently?",
            isArabic = isArabic,
            onConfirm = {
                onDeleteStore(target.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}
