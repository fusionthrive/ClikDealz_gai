package com.dealhub.shopping.ui.screens.account

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dealhub.shopping.data.models.NotificationItem
import com.dealhub.shopping.data.models.NotificationType
import com.dealhub.shopping.data.models.ShoppingList
import com.dealhub.shopping.data.models.ShoppingListItem
import com.dealhub.shopping.data.models.UserProfile
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.viewmodels.UiState
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShoppingListsScreen(
    isArabic: Boolean,
    shoppingLists: List<ShoppingList>,
    observeItems: (String) -> Flow<List<ShoppingListItem>>,
    smartSuggestions: UiState<List<String>>?,
    onCreateList: (String) -> Unit,
    onDeleteList: (String) -> Unit,
    onAddItem: (String, String, String, String) -> Unit,
    onToggleItem: (String, ShoppingListItem) -> Unit,
    onDeleteItem: (String, ShoppingListItem) -> Unit,
    onSuggestSmartItems: (String, List<String>) -> Unit,
    onClearSuggestions: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var selectedListId by remember { mutableStateOf("") }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var showAddItemDialog by remember { mutableStateOf(false) }

    LaunchedEffect(shoppingLists) {
        if (shoppingLists.isNotEmpty() && shoppingLists.none { it.id == selectedListId }) {
            selectedListId = shoppingLists.first().id
        } else if (shoppingLists.isEmpty()) {
            selectedListId = ""
        }
    }

    val activeList = shoppingLists.firstOrNull { it.id == selectedListId }
    val itemsFlow = remember(selectedListId) { observeItems(selectedListId) }
    val items by itemsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.shoppingLists) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showCreateListDialog = true },
                        modifier = Modifier.testTag("create_shopping_list_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = strings.createList)
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeList != null) {
                FloatingActionButton(
                    onClick = { showAddItemDialog = true },
                    modifier = Modifier.testTag("add_list_item_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.addItem)
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .testTag("shopping_lists_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            if (shoppingLists.isEmpty()) {
                EmptyStateView(
                    title = strings.emptyTitle,
                    subtitle = if (isArabic) "أنشئ أول قائمة تسوق لتنظيم مشترياتك وعروضك" else "Create your first shopping list to organize grocery and deal purchases.",
                    actionLabel = strings.createList,
                    onAction = { showCreateListDialog = true }
                )
            } else if (adaptive.isExpanded) {
                Row(
                    modifier = Modifier
                        .widthIn(max = adaptive.maxContentWidth)
                        .fillMaxSize()
                        .padding(adaptive.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight()
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(shoppingLists, key = { it.id }) { list ->
                                val selected = list.id == selectedListId
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            selectedListId = list.id
                                            onClearSuggestions()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(list.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${list.completedCount}/${list.itemCount}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        IconButton(onClick = { onDeleteList(list.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (activeList != null) {
                            ShoppingListActivePane(
                                isArabic = isArabic,
                                activeList = activeList,
                                items = items,
                                smartSuggestions = smartSuggestions,
                                onAddItem = onAddItem,
                                onToggleItem = onToggleItem,
                                onDeleteItem = onDeleteItem,
                                onSuggestSmartItems = onSuggestSmartItems
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(shoppingLists, key = { it.id }) { list ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                FilterChip(
                                    selected = list.id == selectedListId,
                                    onClick = {
                                        selectedListId = list.id
                                        onClearSuggestions()
                                    },
                                    label = { Text("${list.title} (${list.completedCount}/${list.itemCount})") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                IconButton(
                                    onClick = { onDeleteList(list.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    if (activeList != null) {
                        ShoppingListActivePane(
                            isArabic = isArabic,
                            activeList = activeList,
                            items = items,
                            smartSuggestions = smartSuggestions,
                            onAddItem = onAddItem,
                            onToggleItem = onToggleItem,
                            onDeleteItem = onDeleteItem,
                            onSuggestSmartItems = onSuggestSmartItems
                        )
                    }
                }
            }
        }
    }

    if (showCreateListDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateListDialog = false },
            title = { Text(strings.createList) },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isArabic) "اسم القائمة" else "List Name (e.g. Weekly Groceries)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onCreateList(title)
                            showCreateListDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showCreateListDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }

    if (showAddItemDialog && activeList != null) {
        var name by remember { mutableStateOf("") }
        var qty by remember { mutableStateOf("1") }
        var store by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddItemDialog = false },
            title = { Text(strings.addItem) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isArabic) "اسم الصنف" else "Item Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text(if (isArabic) "الكمية" else "Quantity") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = store,
                        onValueChange = { store = it },
                        label = { Text(if (isArabic) "المتجر (اختياري)" else "Store (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAddItem(activeList.id, name, qty, store)
                            showAddItemDialog = false
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.saveLabel) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddItemDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(strings.cancelLabel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShoppingListActivePane(
    isArabic: Boolean,
    activeList: ShoppingList,
    items: List<ShoppingListItem>,
    smartSuggestions: UiState<List<String>>?,
    onAddItem: (String, String, String, String) -> Unit,
    onToggleItem: (String, ShoppingListItem) -> Unit,
    onDeleteItem: (String, ShoppingListItem) -> Unit,
    onSuggestSmartItems: (String, List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedButton(
            onClick = { onSuggestSmartItems(activeList.title, items.map { it.name }) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (adaptive.isExpanded) 0.dp else 16.dp)
                .heightIn(min = 48.dp)
                .testTag("ai_smart_list_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.aiSmartListSuggest)
        }

        when (smartSuggestions) {
            is UiState.Loading -> Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(if (isArabic) "جاري توليد اقتراحات ذكية..." else "Generating AI shopping suggestions...")
            }
            is UiState.Error -> ErrorStateView(smartSuggestions.message)
            is UiState.Success -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (adaptive.isExpanded) 0.dp else 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.aiSmartListSuggest, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            smartSuggestions.data.forEach { suggested ->
                                AssistChip(
                                    onClick = { onAddItem(activeList.id, suggested, "1", "") },
                                    label = { Text("+ $suggested") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }
            }
            null -> Unit
        }

        if (items.isEmpty()) {
            EmptyStateView(
                title = strings.emptyTitle,
                subtitle = if (isArabic) "أضف أصنافاً يدوياً أو استخدم اقتراحات الذكاء الاصطناعي" else "Add items manually or tap AI Smart List Suggestions above."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    horizontal = if (adaptive.isExpanded) 0.dp else 16.dp,
                    vertical = 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleItem(activeList.id, item) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.checked,
                                onCheckedChange = { onToggleItem(activeList.id, item) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = listOfNotNull(
                                        "Qty: ${item.quantity}",
                                        item.storeName.takeIf { it.isNotBlank() }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteItem(activeList.id, item) }) {
                                Icon(Icons.Default.Delete, contentDescription = strings.deleteLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    isArabic: Boolean,
    userProfile: UserProfile?,
    notifications: List<NotificationItem>,
    subscribedTopics: Set<String> = emptySet(),
    followedStoreCount: Int = 0,
    onMarkRead: (String) -> Unit,
    onSavePrefs: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onOpenNotification: (NotificationItem) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    var notifyNewOffers by remember(userProfile) { mutableStateOf(userProfile?.notifyNewOffers ?: true) }
    var notifyPromotions by remember(userProfile) { mutableStateOf(userProfile?.notifyPromotions ?: true) }
    var notifyFlyers by remember(userProfile) { mutableStateOf(userProfile?.notifyFlyers ?: true) }
    var notifyFavStores by remember(userProfile) { mutableStateOf(userProfile?.notifyFavStores ?: true) }
    var notifyExpiring by remember(userProfile) { mutableStateOf(userProfile?.notifyExpiring ?: true) }
    var notifyCoupons by remember(userProfile) { mutableStateOf(userProfile?.notifyCoupons ?: true) }
    var notifyAnnouncements by remember(userProfile) { mutableStateOf(userProfile?.notifyAnnouncements ?: true) }

    var inboxFilter by remember { mutableStateOf("ALL") }

    val filteredNotifications = remember(notifications, inboxFilter) {
        when (inboxFilter) {
            "OFFERS" -> notifications.filter {
                val t = NotificationType.fromRaw(it.type)
                t == NotificationType.NEW_OFFER || t == NotificationType.PROMOTION || t == NotificationType.EXPIRING
            }
            "FLYERS" -> notifications.filter { NotificationType.fromRaw(it.type) == NotificationType.NEW_FLYER }
            "COUPONS" -> notifications.filter { NotificationType.fromRaw(it.type) == NotificationType.COUPON }
            "STORES" -> notifications.filter { NotificationType.fromRaw(it.type) == NotificationType.FAV_STORE }
            else -> notifications
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.notificationsTitle) },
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
                .padding(padding)
                .testTag("notifications_screen"),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 980.dp)
                    .fillMaxSize()
                    .testTag("notifications_list"),
                contentPadding = PaddingValues(adaptive.horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= 33) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isArabic) "تفعيل إشعارات العروض" else "Enable Push Notifications",
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (isArabic) "اسمح بالإشعارات لتنبيهات العروض والكتالوجات والكوبونات والمتاجر المفضلة"
                                        else "Allow notifications for new offers, digital flyers, coupon drops, and favourite stores.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (isArabic) "سماح" else "Allow")
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    strings.notificationPrefs,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("fcm_topics_badge")
                                ) {
                                    Text(
                                        text = if (isArabic) "${subscribedTopics.size} قنوات FCM" else "${subscribedTopics.size} FCM topics",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            PrefSwitchRow(
                                icon = Icons.Default.LocalOffer,
                                label = if (isArabic) "العروض الجديدة" else "New Offers",
                                subtitle = if (isArabic) "تنبيهات فور نشر عروض وتخفيضات جديدة" else "Real-time alerts when fresh deals publish",
                                checked = notifyNewOffers,
                                testTag = "pref_switch_offers",
                                onCheckedChange = { notifyNewOffers = it }
                            )
                            PrefSwitchRow(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                label = if (isArabic) "الكتالوجات الجديدة" else "New Flyers",
                                subtitle = if (isArabic) "كتالوجات الهايبرماركت الأسبوعية فور صدورها" else "Weekly retail and supermarket digital catalogs",
                                checked = notifyFlyers,
                                testTag = "pref_switch_flyers",
                                onCheckedChange = { notifyFlyers = it }
                            )
                            PrefSwitchRow(
                                icon = Icons.Default.ConfirmationNumber,
                                label = if (isArabic) "الكوبونات وأكواد الخصم" else "Coupons & Promo Codes",
                                subtitle = if (isArabic) "أكواد خصم حصرية وعروض الكوبونات" else "Exclusive voucher codes and coupon drops",
                                checked = notifyCoupons,
                                testTag = "pref_switch_coupons",
                                onCheckedChange = { notifyCoupons = it }
                            )
                            PrefSwitchRow(
                                icon = Icons.Default.Storefront,
                                label = if (isArabic) "المتاجر المفضلة ($followedStoreCount)" else "Favourite Stores ($followedStoreCount followed)",
                                subtitle = if (isArabic) "تحديثات العروض والكتالوجات من المتاجر التي تتابعها" else "Deals and flyers from stores you follow",
                                checked = notifyFavStores,
                                testTag = "pref_switch_fav_stores",
                                onCheckedChange = { notifyFavStores = it }
                            )
                            PrefSwitchRow(
                                icon = Icons.Default.Campaign,
                                label = if (isArabic) "العروض الترويجية" else "Promotions",
                                subtitle = if (isArabic) "عروض نهاية الأسبوع والمواسم الكبرى" else "Seasonal campaigns and featured mega sales",
                                checked = notifyPromotions,
                                testTag = "pref_switch_promotions",
                                onCheckedChange = { notifyPromotions = it }
                            )
                            PrefSwitchRow(
                                icon = Icons.Default.Schedule,
                                label = if (isArabic) "العروض التي تنتهي قريباً" else "Expiring Offers",
                                subtitle = if (isArabic) "تذكير قبل انتهاء صلاحية العروض" else "Last-chance reminders before deals expire",
                                checked = notifyExpiring,
                                testTag = "pref_switch_expiring",
                                onCheckedChange = { notifyExpiring = it }
                            )
                            PrefSwitchRow(
                                icon = Icons.Default.NotificationsActive,
                                label = if (isArabic) "الإعلانات والتحديثات" else "Announcements",
                                subtitle = if (isArabic) "تنبيهات المنصة والأخبار الإقليمية" else "Regional platform updates and important notices",
                                checked = notifyAnnouncements,
                                testTag = "pref_switch_announcements",
                                onCheckedChange = { notifyAnnouncements = it }
                            )

                            if (subscribedTopics.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    subscribedTopics.sorted().take(4).forEach { topic ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = topic,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    if (subscribedTopics.size > 4) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "+${subscribedTopics.size - 4}",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = {
                                    onSavePrefs(
                                        notifyNewOffers,
                                        notifyPromotions,
                                        notifyFlyers,
                                        notifyFavStores,
                                        notifyExpiring,
                                        notifyCoupons,
                                        notifyAnnouncements
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("save_notification_prefs_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(strings.saveLabel)
                            }
                        }
                    }
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val filters = listOf(
                            "ALL" to strings.allLabel,
                            "OFFERS" to strings.navOffers,
                            "FLYERS" to strings.navFlyers,
                            "COUPONS" to strings.couponsTitle,
                            "STORES" to strings.favouriteStores
                        )
                        items(filters, key = { it.first }) { (key, label) ->
                            FilterChip(
                                selected = inboxFilter == key,
                                onClick = { inboxFilter = key },
                                label = { Text(label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                if (filteredNotifications.isEmpty()) {
                    item {
                        EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                    }
                } else {
                    items(filteredNotifications, key = { it.id }) { item ->
                        val type = NotificationType.fromRaw(item.type)
                        val icon = when (type) {
                            NotificationType.NEW_OFFER, NotificationType.EXPIRING -> Icons.Default.LocalOffer
                            NotificationType.NEW_FLYER -> Icons.AutoMirrored.Filled.MenuBook
                            NotificationType.COUPON -> Icons.Default.ConfirmationNumber
                            NotificationType.FAV_STORE -> Icons.Default.Storefront
                            NotificationType.PROMOTION -> Icons.Default.Campaign
                            NotificationType.ANNOUNCEMENT -> Icons.Default.NotificationsActive
                        }
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (!item.read && !item.broadcast) onMarkRead(item.id)
                                    onOpenNotification(item)
                                }
                                .testTag("notification_card_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    Text(item.localizedTitle(isArabic), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(item.localizedBody(isArabic), style = MaterialTheme.typography.bodySmall)
                                }
                                if (!item.read && !item.broadcast) {
                                    IconButton(onClick = { onMarkRead(item.id) }) {
                                        Icon(Icons.Default.MarkEmailRead, contentDescription = "Mark read")
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = strings.viewDetails,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefSwitchRow(
    icon: ImageVector,
    label: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
