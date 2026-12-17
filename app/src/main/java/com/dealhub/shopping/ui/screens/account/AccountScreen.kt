package com.dealhub.shopping.ui.screens.account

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dealhub.shopping.data.models.AdminRole
import com.dealhub.shopping.data.models.AppSettings
import com.dealhub.shopping.data.models.Favourite
import com.dealhub.shopping.data.models.FavouriteType
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.PrivacyDisclosuresDialog
import com.dealhub.shopping.ui.theme.GoldMetallic
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.ui.theme.OrangeAccent
import com.dealhub.shopping.utils.AppLanguage
import com.dealhub.shopping.utils.LocalAppStrings

@Composable
fun AccountScreen(
    userProfile: UserProfile?,
    adminRole: AdminRole,
    language: AppLanguage,
    darkMode: Boolean,
    countryLabel: String,
    regionLabel: String,
    favourites: List<Favourite>,
    unreadNotifications: Int,
    shoppingListCount: Int,
    appSettings: AppSettings?,
    onEditProfile: (String, String?) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenLocationPicker: () -> Unit,
    onOpenShoppingLists: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onRemoveFavourite: (Favourite) -> Unit,
    onOpenFavouriteOffer: (String) -> Unit,
    onOpenFavouriteStore: (String) -> Unit,
    onSubmitBusinessProposal: (String, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    val isArabic = language == AppLanguage.AR

    var showEditDialog by remember { mutableStateOf(false) }
    var showProposalDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var selectedFavTab by remember { mutableIntStateOf(0) }

    val favOffers = favourites.filter { it.targetType == FavouriteType.OFFER.name }
    val favProducts = favourites.filter { it.targetType == FavouriteType.PRODUCT.name }
    val favStores = favourites.filter { it.targetType == FavouriteType.STORE.name }

    val currentFavList = when (selectedFavTab) {
        0 -> favOffers
        1 -> favProducts
        else -> favStores
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("account_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        if (adaptive.isExpanded) {
            Row(
                modifier = Modifier
                    .widthIn(max = adaptive.maxContentWidth)
                    .fillMaxSize()
                    .padding(adaptive.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        AccountProfileHeaderCard(
                            userProfile = userProfile,
                            adminRole = adminRole,
                            isArabic = isArabic,
                            editDescription = strings.editProfile,
                            onEditClick = { showEditDialog = true }
                        )
                    }
                    if (adminRole != AdminRole.CUSTOMER) {
                        item {
                            AccountAdminConsoleCard(
                                title = strings.adminConsole,
                                subtitle = strings.adminPortalSubtitle,
                                onClick = onOpenAdminConsole
                            )
                        }
                    }
                    item {
                        AccountShortcutsCard(
                            isArabic = isArabic,
                            shoppingListCount = shoppingListCount,
                            unreadNotifications = unreadNotifications,
                            onOpenShoppingLists = onOpenShoppingLists,
                            onOpenNotifications = onOpenNotifications,
                            onOpenProposal = { showProposalDialog = true },
                            onOpenFaq = { showFaqDialog = true },
                            onOpenPrivacy = { showPrivacyDialog = true }
                        )
                    }
                    item {
                        AccountSettingsCard(
                            language = language,
                            darkMode = darkMode,
                            countryLabel = countryLabel,
                            regionLabel = regionLabel,
                            onOpenLocationPicker = onOpenLocationPicker,
                            onToggleLanguage = onToggleLanguage,
                            onToggleDarkMode = onToggleDarkMode
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("sign_out_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signOut, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AccountFavouritesTabsCard(
                            selectedFavTab = selectedFavTab,
                            onSelectTab = { selectedFavTab = it },
                            favOffersCount = favOffers.size,
                            favProductsCount = favProducts.size,
                            favStoresCount = favStores.size,
                            isCurrentEmpty = currentFavList.isEmpty()
                        )
                    }
                    items(currentFavList, key = { it.id }) { fav ->
                        AccountFavouriteRowCard(
                            fav = fav,
                            onOpen = {
                                if (fav.targetType == FavouriteType.STORE.name) {
                                    onOpenFavouriteStore(fav.targetId)
                                } else {
                                    onOpenFavouriteOffer(fav.targetId)
                                }
                            },
                            onRemove = { onRemoveFavourite(fav) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(adaptive.horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    AccountProfileHeaderCard(
                        userProfile = userProfile,
                        adminRole = adminRole,
                        isArabic = isArabic,
                        editDescription = strings.editProfile,
                        onEditClick = { showEditDialog = true }
                    )
                }

                if (adminRole != AdminRole.CUSTOMER) {
                    item {
                        AccountAdminConsoleCard(
                            title = strings.adminConsole,
                            subtitle = strings.adminPortalSubtitle,
                            onClick = onOpenAdminConsole
                        )
                    }
                }

                item {
                    AccountShortcutsCard(
                        isArabic = isArabic,
                        shoppingListCount = shoppingListCount,
                        unreadNotifications = unreadNotifications,
                        onOpenShoppingLists = onOpenShoppingLists,
                        onOpenNotifications = onOpenNotifications,
                        onOpenProposal = { showProposalDialog = true },
                        onOpenFaq = { showFaqDialog = true },
                        onOpenPrivacy = { showPrivacyDialog = true }
                    )
                }

                item {
                    AccountSettingsCard(
                        language = language,
                        darkMode = darkMode,
                        countryLabel = countryLabel,
                        regionLabel = regionLabel,
                        onOpenLocationPicker = onOpenLocationPicker,
                        onToggleLanguage = onToggleLanguage,
                        onToggleDarkMode = onToggleDarkMode
                    )
                }

                item {
                    AccountFavouritesTabsCard(
                        selectedFavTab = selectedFavTab,
                        onSelectTab = { selectedFavTab = it },
                        favOffersCount = favOffers.size,
                        favProductsCount = favProducts.size,
                        favStoresCount = favStores.size,
                        isCurrentEmpty = currentFavList.isEmpty()
                    )
                }

                items(currentFavList, key = { it.id }) { fav ->
                    AccountFavouriteRowCard(
                        fav = fav,
                        onOpen = {
                            if (fav.targetType == FavouriteType.STORE.name) {
                                onOpenFavouriteStore(fav.targetId)
                            } else {
                                onOpenFavouriteOffer(fav.targetId)
                            }
                        },
                        onRemove = { onRemoveFavourite(fav) }
                    )
                }

                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("sign_out_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(userProfile?.displayName.orEmpty()) }
        var phone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(strings.editProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isArabic) "الاسم" else "Display Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(if (isArabic) "رقم الهاتف" else "Phone Number") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onEditProfile(name, phone.ifBlank { null })
                            showEditDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showProposalDialog) {
        var proposalType by remember { mutableStateOf("STORE") }
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showProposalDialog = false },
            title = { Text(if (isArabic) "تقديم مقترح للمراجعة" else "Submit Store / Offer Proposal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STORE", "OFFER", "FLYER").forEach { t ->
                            FilterChip(
                                selected = proposalType == t,
                                onClick = { proposalType = t },
                                label = { Text(t) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isArabic) "العنوان" else "Title / Store Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(if (isArabic) "التفاصيل" else "Details & Contact Info") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.trim().length >= 2) {
                            onSubmitBusinessProposal(proposalType, title, notes)
                            showProposalDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showProposalDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showFaqDialog) {
        val faqBody = if (isArabic) {
            appSettings?.faqTextAr?.ifBlank {
                "• يتم إخفاء العروض والكوبونات المنتهية تلقائياً.\n• يمكنك تغيير الدولة والمنطقة من الشريط العلوي في أي وقت.\n• تصلك إشعارات فورية للعروض الجديدة حسب تفضيلاتك."
            } ?: ""
        } else {
            appSettings?.faqTextEn?.ifBlank {
                "• Expired offers and coupons are automatically hidden.\n• Switch Country & Region anytime from the top bar.\n• Customize your deal alerts inside Notifications."
            } ?: ""
        }
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            title = { Text(if (isArabic) "الأسئلة الشائعة" else "Frequently Asked Questions") },
            text = { Text(faqBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(
                    onClick = { showFaqDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            }
        )
    }

    if (showPrivacyDialog) {
        PrivacyDisclosuresDialog(
            isArabic = isArabic,
            onDismiss = { showPrivacyDialog = false }
        )
    }
}

@Composable
private fun AccountProfileHeaderCard(
    userProfile: UserProfile?,
    adminRole: AdminRole,
    isArabic: Boolean,
    editDescription: String,
    onEditClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!userProfile?.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = userProfile.photoUrl,
                    contentDescription = userProfile.displayName,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = userProfile?.displayName?.ifBlank { "ClikDealz Shopper" } ?: "ClikDealz Shopper",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = userProfile?.email.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (adminRole != AdminRole.CUSTOMER) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldMetallic.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = if (isArabic) adminRole.titleAr else adminRole.titleEn,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("edit_profile_button")
            ) {
                Icon(Icons.Default.Edit, contentDescription = editDescription)
            }
        }
    }
}

@Composable
private fun AccountAdminConsoleCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("open_admin_console_card"),
        colors = CardDefaults.cardColors(containerColor = NavyPrimary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = GoldMetallic,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NavyPrimary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color.White
            )
        }
    }
}

@Composable
private fun AccountShortcutsCard(
    isArabic: Boolean,
    shoppingListCount: Int,
    unreadNotifications: Int,
    onOpenShoppingLists: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProposal: () -> Unit,
    onOpenFaq: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onOpenShoppingLists)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("account_shopping_lists_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ListAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(strings.shoppingLists, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text("$shoppingListCount")
                }
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onOpenNotifications)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("account_notifications_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(12.dp))
                Text(strings.notificationsTitle, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                if (unreadNotifications > 0) {
                    Badge(containerColor = OrangeAccent, contentColor = Color.White) {
                        Text("$unreadNotifications")
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onOpenProposal)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Storefront, contentDescription = null, tint = OrangeAccent)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (isArabic) "تقديم عرض أو متجر للمراجعة" else "Submit Store or Offer Proposal",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onOpenFaq)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (isArabic) "الأسئلة الشائعة والمساعدة" else "FAQ & Help",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clickable(onClick = onOpenPrivacy)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("account_privacy_disclosures_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = NavyPrimary)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (isArabic) "الخصوصية وإفصاحات البيانات" else "Privacy & Data Safety Disclosures",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall
                )
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
    }
}

@Composable
private fun AccountSettingsCard(
    language: AppLanguage,
    darkMode: Boolean,
    countryLabel: String,
    regionLabel: String,
    onOpenLocationPicker: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenLocationPicker)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("${strings.countryLabel} & ${strings.regionLabel}", style = MaterialTheme.typography.titleSmall)
                    Text("$countryLabel • $regionLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(12.dp))
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = language == AppLanguage.EN,
                        onClick = { onToggleLanguage(AppLanguage.EN) },
                        label = { Text("English") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lang_en_chip")
                    )
                    FilterChip(
                        selected = language == AppLanguage.AR,
                        onClick = { onToggleLanguage(AppLanguage.AR) },
                        label = { Text("العربية") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lang_ar_chip")
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(strings.darkModeLabel, style = MaterialTheme.typography.titleSmall)
                }
                Switch(
                    checked = darkMode,
                    onCheckedChange = onToggleDarkMode,
                    modifier = Modifier.testTag("dark_mode_switch")
                )
            }
        }
    }
}

@Composable
private fun AccountFavouritesTabsCard(
    selectedFavTab: Int,
    onSelectTab: (Int) -> Unit,
    favOffersCount: Int,
    favProductsCount: Int,
    favStoresCount: Int,
    isCurrentEmpty: Boolean
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TabRow(selectedTabIndex = selectedFavTab) {
                Tab(
                    selected = selectedFavTab == 0,
                    onClick = { onSelectTab(0) },
                    text = { Text("${strings.savedOffers} ($favOffersCount)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = selectedFavTab == 1,
                    onClick = { onSelectTab(1) },
                    text = { Text("${strings.favouriteProducts} ($favProductsCount)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = selectedFavTab == 2,
                    onClick = { onSelectTab(2) },
                    text = { Text("${strings.favouriteStores} ($favStoresCount)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
            if (isCurrentEmpty) {
                Text(
                    text = strings.emptyTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun AccountFavouriteRowCard(
    fav: Favourite,
    onOpen: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (fav.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = fav.imageUrl,
                    contentDescription = fav.title,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(fav.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (fav.subtitle.isNotBlank()) {
                    Text(fav.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Favorite, contentDescription = "Remove favourite", tint = OrangeAccent)
            }
        }
    }
}
