package com.example.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.download.OriginalComicPageRenderer
import com.example.data.model.ActiveReaderRequest
import com.example.data.model.ComicFormat
import com.example.data.model.ReaderScrollMode
import com.example.ui.i18n.UiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Full-featured Comic Reader supporting JPG, PNG, WebP, and PDF (via Android PdfRenderer),
 * vertical smooth scroll AND horizontal paged swipe, next/prev controls, zoom in/out +
 * pinch/double-tap zoom + pan, page scrubber, and immersive full-screen mode.
 */
@Composable
fun ReaderScreen(
    request: ActiveReaderRequest,
    scrollMode: ReaderScrollMode,
    strings: UiStrings,
    onToggleScrollMode: (ReaderScrollMode) -> Unit,
    onPageChanged: (Int, Int) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var showControls by remember { mutableStateOf(true) }
    var isFullScreen by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var currentPage by remember { mutableIntStateOf(request.initialPage) }

    // Manage system bars for immersive full-screen reading
    DisposableEffect(isFullScreen) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (isFullScreen) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Prepare page source (PDF file, image folder/single image, or original rendered chapter)
    val localFile = remember(request.localPath) { request.localPath?.let { File(it) } }
    val isPdf = remember(localFile, request.localFormat) {
        localFile != null && localFile.isFile &&
            (request.localFormat == ComicFormat.PDF || localFile.extension.equals("pdf", ignoreCase = true))
    }

    val pdfMutex = remember { Mutex() }
    val pdfSession = remember(localFile, isPdf) {
        if (isPdf && localFile != null && localFile.exists()) {
            runCatching {
                val pfd = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                pfd to renderer
            }.getOrNull()
        } else null
    }
    DisposableEffect(pdfSession) {
        onDispose {
            runCatching { pdfSession?.second?.close() }
            runCatching { pdfSession?.first?.close() }
        }
    }

    val imageFiles = remember(localFile, isPdf) {
        if (!isPdf && localFile != null && localFile.exists()) {
            if (localFile.isDirectory) {
                localFile.listFiles()
                    ?.filter { it.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp") }
                    ?.sortedBy { it.name }
                    .orEmpty()
            } else if (localFile.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")) {
                listOf(localFile)
            } else emptyList()
        } else emptyList()
    }

    val totalPages = remember(pdfSession, imageFiles, request.chapter.pageCount) {
        when {
            pdfSession != null -> pdfSession.second.pageCount
            imageFiles.isNotEmpty() -> imageFiles.size
            else -> request.chapter.pageCount.coerceAtLeast(1)
        }
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = request.initialPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
    )
    val pagerState = rememberPagerState(
        initialPage = request.initialPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
        pageCount = { totalPages }
    )

    // Sync visible page -> currentPage + progress DB
    val visibleVerticalIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    LaunchedEffect(visibleVerticalIndex, scrollMode) {
        if (scrollMode == ReaderScrollMode.VERTICAL) {
            currentPage = visibleVerticalIndex
            onPageChanged(visibleVerticalIndex, totalPages)
        }
    }
    LaunchedEffect(pagerState.currentPage, scrollMode) {
        if (scrollMode == ReaderScrollMode.HORIZONTAL) {
            currentPage = pagerState.currentPage
            onPageChanged(pagerState.currentPage, totalPages)
        }
    }

    fun jumpToPage(target: Int) {
        val clamped = target.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        currentPage = clamped
        zoomScale = 1f
        panOffset = Offset.Zero
        scope.launch {
            if (scrollMode == ReaderScrollMode.VERTICAL) {
                listState.animateScrollToItem(clamped)
            } else {
                pagerState.animateScrollToPage(clamped)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090D))
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { showControls = !showControls },
                    onDoubleTap = {
                        if (zoomScale > 1.1f) {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        } else {
                            zoomScale = 2.2f
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            val p1 = pressed[0]
                            val p2 = pressed[1]
                            val prevDist = (p1.previousPosition - p2.previousPosition).getDistance()
                            val currDist = (p1.position - p2.position).getDistance()
                            val zoomChange = if (prevDist > 1f) currDist / prevDist else 1f
                            val prevCenter = (p1.previousPosition + p2.previousPosition) / 2f
                            val currCenter = (p1.position + p2.position) / 2f
                            val panChange = currCenter - prevCenter
                            val newScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                            zoomScale = newScale
                            if (newScale > 1.02f) {
                                val maxX = size.width * (newScale - 1f) * 0.5f
                                val maxY = size.height * (newScale - 1f) * 0.5f
                                panOffset = Offset(
                                    x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                            } else {
                                panOffset = Offset.Zero
                            }
                            pressed.forEach { it.consume() }
                        } else if (pressed.size == 1 && zoomScale > 1.02f) {
                            val change = pressed.first()
                            val panChange = change.position - change.previousPosition
                            if (panChange != Offset.Zero) {
                                val maxX = size.width * (zoomScale - 1f) * 0.5f
                                val maxY = size.height * (zoomScale - 1f) * 0.5f
                                panOffset = Offset(
                                    x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                    y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                )
                                change.consume()
                            }
                        }
                    }
                }
            }
    ) {
        // Content viewport with smooth zoom & pan transform
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
        ) {
            if (scrollMode == ReaderScrollMode.VERTICAL) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = zoomScale <= 1.05f,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(
                        top = if (isFullScreen) 8.dp else 72.dp,
                        bottom = if (isFullScreen) 8.dp else 112.dp
                    )
                ) {
                    items(count = totalPages, key = { it }) { pageIdx ->
                        ReaderPageItem(
                            pageIndex = pageIdx,
                            pdfSession = pdfSession?.second,
                            pdfMutex = pdfMutex,
                            imageFiles = imageFiles,
                            request = request,
                            context = context
                        )
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = zoomScale <= 1.05f,
                    beyondViewportPageCount = 1
                ) { pageIdx ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        ReaderPageItem(
                            pageIndex = pageIdx,
                            pdfSession = pdfSession?.second,
                            pdfMutex = pdfMutex,
                            imageFiles = imageFiles,
                            request = request,
                            context = context
                        )
                    }
                }
            }
        }

        // Top overlay bar
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = Color(0xD90B0E14),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("reader_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.close,
                            tint = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = request.comic.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val formatBadge = (request.localFormat ?: request.chapter.format).label
                        Text(
                            text = "CH ${request.chapter.number} · ${request.chapter.title} · $formatBadge",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFB830),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextMode = if (scrollMode == ReaderScrollMode.VERTICAL) {
                                ReaderScrollMode.HORIZONTAL
                            } else ReaderScrollMode.VERTICAL
                            onToggleScrollMode(nextMode)
                        },
                        modifier = Modifier.testTag("reader_scroll_mode_button")
                    ) {
                        Icon(
                            imageVector = if (scrollMode == ReaderScrollMode.VERTICAL) {
                                Icons.Rounded.SwapHoriz
                            } else Icons.Rounded.SwapVert,
                            contentDescription = strings.readerModeLabel,
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = {
                            isFullScreen = !isFullScreen
                            if (isFullScreen) showControls = false
                        },
                        modifier = Modifier.testTag("reader_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            contentDescription = if (isFullScreen) strings.exitFullScreen else strings.fullScreen,
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Bottom reader controls bar (Prev, Next, Zoom Out, Zoom In, Slider)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = Color(0xE00B0E14),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.pageLabel} ${currentPage + 1} / $totalPages",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(end = 10.dp)
                        )
                        Slider(
                            value = currentPage.toFloat(),
                            onValueChange = { jumpToPage(it.roundToInt()) },
                            valueRange = 0f..(totalPages - 1).coerceAtLeast(1).toFloat(),
                            steps = (totalPages - 2).coerceAtLeast(0),
                            enabled = totalPages > 1,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("reader_page_slider")
                        )
                        Text(
                            text = "${(zoomScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFB830),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { jumpToPage(currentPage - 1) },
                                enabled = currentPage > 0,
                                modifier = Modifier.testTag("reader_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = strings.previous,
                                    tint = if (currentPage > 0) Color.White else Color.Gray
                                )
                            }
                            Text(
                                text = strings.previous,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (currentPage > 0) Color.White else Color.Gray
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                                    if (zoomScale <= 1.02f) panOffset = Offset.Zero
                                },
                                enabled = zoomScale > 1.02f,
                                modifier = Modifier.testTag("reader_zoom_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomOut,
                                    contentDescription = strings.zoomOut,
                                    tint = if (zoomScale > 1.02f) Color.White else Color.Gray
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(4f) },
                                enabled = zoomScale < 3.95f,
                                modifier = Modifier.testTag("reader_zoom_in_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ZoomIn,
                                    contentDescription = strings.zoomIn,
                                    tint = if (zoomScale < 3.95f) Color(0xFFFFB830) else Color.Gray
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = strings.next,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (currentPage < totalPages - 1) Color.White else Color.Gray
                            )
                            IconButton(
                                onClick = { jumpToPage(currentPage + 1) },
                                enabled = currentPage < totalPages - 1,
                                modifier = Modifier.testTag("reader_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = strings.next,
                                    tint = if (currentPage < totalPages - 1) Color.White else Color.Gray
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
private fun ReaderPageItem(
    pageIndex: Int,
    pdfSession: PdfRenderer?,
    pdfMutex: Mutex,
    imageFiles: List<File>,
    request: ActiveReaderRequest,
    context: android.content.Context
) {
    var bitmap by remember(pageIndex, pdfSession, imageFiles, request.chapter.id) {
        mutableStateOf<Bitmap?>(null)
    }

    LaunchedEffect(pageIndex, pdfSession, imageFiles, request.chapter.id) {
        val loaded = withContext(Dispatchers.IO) {
            when {
                pdfSession != null -> {
                    pdfMutex.withLock {
                        runCatching {
                            pdfSession.openPage(pageIndex).use { page ->
                                val scale = 1240f / page.width.coerceAtLeast(1)
                                val w = (page.width * scale).roundToInt().coerceAtLeast(400)
                                val h = (page.height * scale).roundToInt().coerceAtLeast(520)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bmp
                            }
                        }.getOrNull()
                    }
                }
                imageFiles.isNotEmpty() -> {
                    val file = imageFiles.getOrNull(pageIndex)
                    file?.let {
                        runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull()
                    }
                }
                else -> {
                    runCatching {
                        OriginalComicPageRenderer.renderPageBitmap(
                            context = context,
                            comic = request.comic,
                            chapter = request.chapter,
                            pageIndex = pageIndex,
                            width = 960,
                            height = 1350
                        )
                    }.getOrNull()
                }
            }
        }
        bitmap = loaded
    }

    val currentBmp = bitmap
    if (currentBmp != null) {
        val aspect = currentBmp.width.toFloat() / currentBmp.height.coerceAtLeast(1).toFloat()
        Image(
            bitmap = currentBmp.asImageBitmap(),
            contentDescription = "Page ${pageIndex + 1}",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect.coerceIn(0.45f, 2.0f))
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(Color(0xFF141820)),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = Color(0xFFFFB830),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
