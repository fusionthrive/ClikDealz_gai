package com.dealhub.shopping.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.Country
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.theme.ErrorRed
import com.dealhub.shopping.ui.theme.SuccessGreen
import com.dealhub.shopping.ui.theme.SuccessGreenContainer
import com.dealhub.shopping.ui.theme.TealContainer
import com.dealhub.shopping.ui.theme.TealSecondary
import com.dealhub.shopping.ui.theme.WarningAmber
import com.dealhub.shopping.ui.theme.WarningAmberContainer
import com.dealhub.shopping.utils.LocalAppStrings
import kotlin.math.ceil

data class PagedItems<T>(
    val items: List<T>,
    val page: Int,
    val totalPages: Int,
    val totalItems: Int
)

fun <T> paginate(
    items: List<T>,
    page: Int,
    pageSize: Int = 8
): PagedItems<T> {
    val safePageSize = pageSize.coerceAtLeast(1)
    val totalItems = items.size
    val totalPages = if (totalItems == 0) 1 else ceil(totalItems.toDouble() / safePageSize).toInt()
    val safePage = page.coerceIn(1, totalPages)
    val startIndex = (safePage - 1) * safePageSize
    val endIndex = (startIndex + safePageSize).coerceAtMost(totalItems)
    val slice = if (startIndex < totalItems) items.subList(startIndex, endIndex) else emptyList()
    return PagedItems(
        items = slice,
        page = safePage,
        totalPages = totalPages,
        totalItems = totalItems
    )
}

data class AdminTableColumn(
    val title: String,
    val weight: Float,
    val alignEnd: Boolean = false
)

@Composable
fun AdminStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val normalized = status.trim().uppercase()
    val (bg, fg) = when (normalized) {
        "PUBLISHED", "ACTIVE", "TRUE" -> SuccessGreenContainer to SuccessGreen
        "APPROVED" -> TealContainer to TealSecondary
        "PENDING", "DRAFT" -> WarningAmberContainer to WarningAmber
        "REJECTED", "SUSPENDED", "DEACTIVATED", "EXPIRED", "FALSE" ->
            MaterialTheme.colorScheme.errorContainer to ErrorRed
        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = normalized.ifBlank { "UNKNOWN" },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun <T> AdminResponsiveTable(
    items: List<T>,
    columns: List<AdminTableColumn>,
    testTagPrefix: String,
    emptyMessage: String,
    modifier: Modifier = Modifier,
    desktopRowContent: @Composable RowScope.(T) -> Unit,
    mobileCardContent: @Composable (T) -> Unit
) {
    val layout = LocalAdaptiveLayout.current
    if (items.isEmpty()) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_empty"),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
        return
    }

    if (layout.isTabletOrDesktop) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_data_table"),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    columns.forEach { col ->
                        Text(
                            text = col.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (col.alignEnd) TextAlign.End else TextAlign.Start,
                            modifier = Modifier.weight(col.weight)
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                items.forEachIndexed { index, item ->
                    val rowBg = if (index % 2 == 1) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                    } else {
                        Color.Transparent
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        desktopRowContent(item)
                    }
                    if (index < items.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .testTag("${testTagPrefix}_mobile_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items.forEach { item ->
                mobileCardContent(item)
            }
        }
    }
}

@Composable
fun AdminSearchAndPaginationBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    searchLabel: String,
    currentPage: Int,
    totalPages: Int,
    totalItems: Int,
    isArabic: Boolean,
    onPageChange: (Int) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val layout = LocalAdaptiveLayout.current
    if (layout.isTabletOrDesktop) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    label = { Text(searchLabel) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = if (isArabic) "مسح البحث" else "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_search_input")
                )

                Text(
                    text = if (isArabic) {
                        "الإجمالي: $totalItems • صفحة $currentPage / $totalPages"
                    } else {
                        "Total: $totalItems • Page $currentPage / $totalPages"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("${testTagPrefix}_page_indicator")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (currentPage > 1) onPageChange(currentPage - 1) },
                        enabled = currentPage > 1,
                        modifier = Modifier.testTag("${testTagPrefix}_prev_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = if (isArabic) "الصفحة السابقة" else "Previous page"
                        )
                    }
                    IconButton(
                        onClick = { if (currentPage < totalPages) onPageChange(currentPage + 1) },
                        enabled = currentPage < totalPages,
                        modifier = Modifier.testTag("${testTagPrefix}_next_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (isArabic) "الصفحة التالية" else "Next page"
                        )
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                label = { Text(searchLabel) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = if (isArabic) "مسح البحث" else "Clear search"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_search_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) {
                        "الإجمالي: $totalItems • صفحة $currentPage / $totalPages"
                    } else {
                        "Total: $totalItems • Page $currentPage / $totalPages"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("${testTagPrefix}_page_indicator")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { if (currentPage > 1) onPageChange(currentPage - 1) },
                        enabled = currentPage > 1,
                        modifier = Modifier.testTag("${testTagPrefix}_prev_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = if (isArabic) "الصفحة السابقة" else "Previous page"
                        )
                    }
                    IconButton(
                        onClick = { if (currentPage < totalPages) onPageChange(currentPage + 1) },
                        enabled = currentPage < totalPages,
                        modifier = Modifier.testTag("${testTagPrefix}_next_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (isArabic) "الصفحة التالية" else "Next page"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCountryFilterBar(
    countries: List<Country>,
    selectedCountryId: String?,
    onSelectCountry: (String?) -> Unit,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedCountryId == null,
                onClick = { onSelectCountry(null) },
                label = { Text(if (isArabic) "كل الدول" else "All Countries") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
        items(countries, key = { it.id }) { country ->
            FilterChip(
                selected = selectedCountryId == country.id,
                onClick = { onSelectCountry(country.id) },
                label = { Text("${country.flagEmoji} ${country.localizedName(isArabic)}") },
                modifier = Modifier.heightIn(min = 48.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAuthStatusCard(
    adminRole: AdminRole,
    adminEmail: String,
    adminUid: String,
    isBootstrapAdmin: Boolean,
    assignedCountries: List<String>,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.VerifiedUser,
                    contentDescription = if (isArabic) "صلاحية إدارية موثقة" else "Verified admin access",
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isArabic) adminRole.titleAr else adminRole.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (adminEmail.isNotBlank()) {
                        Text(
                            text = adminEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                if (isBootstrapAdmin) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isArabic) "مدير جذري" else "Root Admin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (adminUid.isNotBlank()) {
                Text(
                    text = "UID: ${adminUid.take(14)}... • Scope: ${
                        if (assignedCountries.isEmpty()) "ALL" else assignedCountries.joinToString(", ") { it.uppercase() }
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AssistChip(
                    onClick = {},
                    modifier = Modifier.heightIn(min = 48.dp),
                    label = {
                        Text(
                            if (isArabic) "${adminRole.allowedModules().size} وحدة مفعّلة"
                            else "${adminRole.allowedModules().size} Modules Enabled"
                        )
                    }
                )
                if (adminRole.canManageUsers()) {
                    AssistChip(
                        onClick = {},
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(if (isArabic) "إدارة المستخدمين" else "User Mgmt") }
                    )
                }
                if (adminRole.canAssignRoles()) {
                    AssistChip(
                        onClick = {},
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(if (isArabic) "تعيين الأدوار" else "Role RBAC") }
                    )
                }
                if (adminRole.canEditSettings()) {
                    AssistChip(
                        onClick = {},
                        modifier = Modifier.heightIn(min = 48.dp),
                        label = { Text(if (isArabic) "إعدادات النظام" else "Global Settings") }
                    )
                }
            }
        }
    }
}

@Composable
fun AdminStorageUploadRow(
    label: String,
    urlValue: String,
    onUrlChange: (String) -> Unit,
    folder: String,
    fileNamePrefix: String,
    onUploadMedia: (String, String, Uri, (String) -> Unit) -> Unit,
    isUploading: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadMedia(folder, "${fileNamePrefix}.jpg", uri) { uploadedUrl ->
                onUrlChange(uploadedUrl)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = urlValue,
            onValueChange = onUrlChange,
            label = { Text(label) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !isUploading,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
        ) {
            if (isUploading) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.CloudUpload, contentDescription = null)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (isArabic) "رفع صورة إلى Firebase Storage"
                else "Upload Image to Firebase Storage"
            )
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    isArabic: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.deleteLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(strings.cancelLabel)
            }
        }
    )
}
