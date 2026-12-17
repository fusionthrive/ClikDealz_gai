package com.dealhub.shopping.ui.screens.flyers

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dealhub.shopping.data.models.Flyer
import com.dealhub.shopping.data.models.Store
import com.dealhub.shopping.ui.components.EmptyStateView
import com.dealhub.shopping.ui.components.ErrorStateView
import com.dealhub.shopping.ui.components.LocalAdaptiveLayout
import com.dealhub.shopping.ui.components.SkeletonOffersRow
import com.dealhub.shopping.ui.theme.NavyPrimary
import com.dealhub.shopping.utils.LocalAppStrings
import com.dealhub.shopping.utils.formatExpiryDate
import com.dealhub.shopping.utils.shareText
import com.dealhub.shopping.viewmodels.UiState
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import kotlin.math.roundToInt

@Composable
fun FlyersScreen(
    isArabic: Boolean,
    selectedRegionId: String,
    flyersState: UiState<List<Flyer>>,
    stores: List<Store>,
    onFlyerClick: (Flyer) -> Unit
) {
    val strings = LocalAppStrings.current
    val adaptive = LocalAdaptiveLayout.current
    var search by remember { mutableStateOf("") }
    var selectedStoreId by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("flyers_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = adaptive.maxContentWidth)
                .fillMaxSize()
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = adaptive.horizontalPadding, vertical = 10.dp)
            )

            if (stores.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedStoreId == null,
                            onClick = { selectedStoreId = null },
                            label = { Text(strings.allLabel) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    items(stores, key = { it.id }) { store ->
                        FilterChip(
                            selected = selectedStoreId == store.id,
                            onClick = { selectedStoreId = if (selectedStoreId == store.id) null else store.id },
                            label = { Text(store.localizedName(isArabic)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            when (flyersState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize().padding(top = 16.dp)) { SkeletonOffersRow() }
                is UiState.Error -> ErrorStateView(flyersState.message)
                is UiState.Success -> {
                    val filtered = flyersState.data.filter { flyer ->
                        val matchesRegion = flyer.regionIds.isEmpty() || selectedRegionId.isBlank() || flyer.regionIds.contains(selectedRegionId)
                        val matchesStore = selectedStoreId == null || flyer.storeId == selectedStoreId
                        val matchesQuery = search.isBlank() ||
                            flyer.titleEn.contains(search, ignoreCase = true) ||
                            flyer.titleAr.contains(search, ignoreCase = true) ||
                            flyer.storeNameEn.contains(search, ignoreCase = true)
                        matchesRegion && matchesStore && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateView(strings.emptyTitle, strings.emptySubtitle)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(adaptive.gridMinCardWidth),
                            contentPadding = PaddingValues(
                                horizontal = adaptive.horizontalPadding,
                                vertical = 12.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { flyer ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onFlyerClick(flyer) }
                                        .testTag("flyer_card_${flyer.id}"),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(190.dp)
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                        ) {
                                            if (flyer.coverImageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = flyer.coverImageUrl,
                                                    contentDescription = flyer.localizedTitle(isArabic),
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(8.dp),
                                                color = NavyPrimary.copy(alpha = 0.88f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                    Text("${flyer.pageCount}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                                }
                                            }
                                        }
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                flyer.localizedStoreName(isArabic),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                            Text(
                                                flyer.localizedTitle(isArabic),
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 2,
                                                minLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${strings.validUntilLabel} ${formatExpiryDate(flyer.validUntilMillis, isArabic)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlyerViewerScreen(
    flyer: Flyer,
    allFlyers: List<Flyer>,
    isArabic: Boolean,
    onSelectFlyer: (Flyer) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var currentPage by remember(flyer.id) { mutableIntStateOf(0) }
    var scale by remember(flyer.id) { mutableFloatStateOf(1f) }
    var offset by remember(flyer.id) { mutableStateOf(Offset.Zero) }
    var fullscreen by remember { mutableStateOf(false) }

    var pdfBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfPageCount by remember { mutableIntStateOf(0) }
    var isPdfLoading by remember { mutableStateOf(true) }
    var pdfFile by remember(flyer.id) { mutableStateOf<File?>(null) }

    LaunchedEffect(flyer.id, flyer.pdfUrl) {
        isPdfLoading = true
        pdfFile = withContext(Dispatchers.IO) {
            runCatching {
                val cacheDir = File(context.cacheDir, "flyers").apply { mkdirs() }
                val target = File(cacheDir, "${flyer.id}.pdf")
                if (!target.exists() && flyer.pdfUrl.isNotBlank()) {
                    if (flyer.pdfUrl.startsWith("gs://")) {
                        FirebaseStorage.getInstance().getReferenceFromUrl(flyer.pdfUrl).getFile(target).await()
                    } else if (flyer.pdfUrl.startsWith("http")) {
                        val req = Request.Builder().url(flyer.pdfUrl).build()
                        OkHttpClient().newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                resp.body?.byteStream()?.use { input ->
                                    target.outputStream().use { out -> input.copyTo(out) }
                                }
                            }
                        }
                    }
                }
                target.takeIf { it.exists() && it.length() > 100 }
            }.getOrNull()
        }
        isPdfLoading = false
    }

    LaunchedEffect(pdfFile, currentPage) {
        val file = pdfFile ?: return@LaunchedEffect
        val rendered = withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pdfPageCount = renderer.pageCount
                        val safePage = currentPage.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                        renderer.openPage(safePage).use { page ->
                            val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            }.getOrNull()
        }
        if (rendered != null) pdfBitmap = rendered
    }

    DisposableEffect(Unit) {
        onDispose {
            pdfBitmap?.recycle()
        }
    }

    val totalPages = if (pdfPageCount > 0) pdfPageCount else maxOf(flyer.pageImageUrls.size, flyer.pageCount.toInt(), 1)
    val currentIndex = allFlyers.indexOfFirst { it.id == flyer.id }

    Scaffold(
        topBar = {
            if (!fullscreen) {
                TopAppBar(
                    title = {
                        Column {
                            Text(flyer.localizedTitle(isArabic), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                flyer.localizedStoreName(isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            scope.launch {
                                val msg = if (pdfFile != null) "PDF saved in cache" else "Preview ready"
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.Download, contentDescription = strings.downloadPdf)
                        }
                        IconButton(onClick = {
                            shareText(
                                context,
                                flyer.localizedTitle(isArabic),
                                "${flyer.localizedTitle(isArabic)} — ${flyer.localizedStoreName(isArabic)} (${flyer.pdfUrl})"
                            )
                        }) {
                            Icon(Icons.Default.Share, contentDescription = strings.share)
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .testTag("flyer_viewer_screen")
        ) {
            // Commercial Zoom & Page Controls Bar (all interactive targets >= 48.dp)
            Surface(tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (currentPage > 0) currentPage-- },
                            enabled = currentPage > 0,
                            modifier = Modifier.testTag("flyer_prev_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = "Previous page")
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${strings.pageLabel} ${currentPage + 1} / $totalPages",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { if (currentPage < totalPages - 1) currentPage++ },
                            enabled = currentPage < totalPages - 1,
                            modifier = Modifier.testTag("flyer_next_page")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = "Next page")
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                scale = (scale - 0.5f).coerceAtLeast(1f)
                                if (scale == 1f) offset = Offset.Zero
                            },
                            modifier = Modifier.testTag("flyer_zoom_out")
                        ) {
                            Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
                        }
                        Text(
                            text = "${(scale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .testTag("flyer_zoom_percent")
                        )
                        IconButton(
                            onClick = { scale = (scale + 0.5f).coerceAtMost(3f) },
                            modifier = Modifier.testTag("flyer_zoom_in")
                        ) {
                            Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
                        }
                        if (scale > 1.05f) {
                            TextButton(
                                onClick = {
                                    scale = 1f
                                    offset = Offset.Zero
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("flyer_zoom_reset")
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text(strings.resetZoomLabel)
                            }
                        }
                        IconButton(
                            onClick = { fullscreen = !fullscreen },
                            modifier = Modifier.testTag("flyer_fullscreen_toggle")
                        ) {
                            Icon(
                                if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                contentDescription = strings.fullscreen
                            )
                        }
                    }
                }
            }

            // Document Canvas
            val transformState = rememberTransformableState { zoomChange, panChange, _ ->
                scale = (scale * zoomChange).coerceIn(1f, 3f)
                offset = if (scale > 1f) offset + panChange else Offset.Zero
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF141E30))
                    .transformable(state = transformState),
                contentAlignment = Alignment.Center
            ) {
                val pageImageUrl = flyer.pageImageUrls.getOrNull(currentPage) ?: flyer.coverImageUrl
                when {
                    pdfBitmap != null -> {
                        Image(
                            bitmap = pdfBitmap!!.asImageBitmap(),
                            contentDescription = "${flyer.localizedTitle(isArabic)} page ${currentPage + 1}",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                ),
                            contentScale = ContentScale.Fit
                        )
                    }
                    pageImageUrl.isNotBlank() -> {
                        AsyncImage(
                            model = pageImageUrl,
                            contentDescription = "${flyer.localizedTitle(isArabic)} page ${currentPage + 1}",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                ),
                            contentScale = ContentScale.Fit
                        )
                    }
                    isPdfLoading -> CircularProgressIndicator(color = Color.White)
                }
            }

            // Interactive Page Thumbnail Rail
            if (!fullscreen && totalPages > 1) {
                Surface(tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("flyer_page_thumbnails")
                    ) {
                        items(totalPages) { pageIdx ->
                            val isSelected = currentPage == pageIdx
                            val thumbUrl = flyer.pageImageUrls.getOrNull(pageIdx) ?: flyer.coverImageUrl
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .size(width = 56.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { currentPage = pageIdx }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (thumbUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = thumbUrl,
                                            contentDescription = "${strings.pageLabel} ${pageIdx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Surface(
                                        color = if (isSelected) NavyPrimary else Color.Black.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "${pageIdx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Previous & Next Flyer Bar
            if (!fullscreen && allFlyers.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (currentIndex > 0) onSelectFlyer(allFlyers[currentIndex - 1]) },
                        enabled = currentIndex > 0,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(strings.previousFlyer, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { if (currentIndex in 0 until allFlyers.lastIndex) onSelectFlyer(allFlyers[currentIndex + 1]) },
                        enabled = currentIndex in 0 until allFlyers.lastIndex,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(strings.nextFlyer, maxLines = 1)
                    }
                }
            }
        }
    }
}
