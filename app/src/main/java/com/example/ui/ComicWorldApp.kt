package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ComicSourceType
import com.example.data.model.DownloadStatus
import com.example.ui.screens.ComicDetailSheet
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ComicWorldTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.ComicWorldViewModel

@Composable
fun ComicWorldApp(
    viewModel: ComicWorldViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = uiState.strings
    val layoutDirection = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    // Zero-permission SAF document picker for importing PDF, JPG, PNG, WebP comics
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importLocalFiles(uris)
        }
    }

    val launchImport = {
        importLauncher.launch(
            arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp")
        )
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    ComicWorldTheme(themeMode = uiState.preferences.themeMode) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            val activeReader = uiState.activeReader
            if (activeReader != null) {
                ReaderScreen(
                    request = activeReader,
                    scrollMode = uiState.preferences.readerScrollMode,
                    strings = strings,
                    onToggleScrollMode = { viewModel.setReaderScrollMode(it) },
                    onPageChanged = { page, total ->
                        viewModel.saveReadingProgress(
                            activeReader.comic.id,
                            activeReader.chapter.id,
                            page,
                            total
                        )
                    },
                    onClose = { viewModel.closeReader() }
                )
            } else {
                val activeDownloadsCount = uiState.downloads.count {
                    it.status == DownloadStatus.DOWNLOADING.name || it.status == DownloadStatus.PAUSED.name
                }

                val navItems = listOf(
                    Triple(AppTab.LIBRARY, strings.navLibrary, Icons.Rounded.LibraryBooks to Icons.Outlined.LibraryBooks),
                    Triple(AppTab.EXPLORE, strings.navExplore, Icons.Rounded.Public to Icons.Outlined.Public),
                    Triple(AppTab.DOWNLOADS, strings.navDownloads, Icons.Rounded.DownloadForOffline to Icons.Outlined.DownloadForOffline),
                    Triple(AppTab.SETTINGS, strings.navSettings, Icons.Rounded.Settings to Icons.Outlined.Settings)
                )

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 700.dp

                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    navItems.forEach { (tab, label, icons) ->
                                        val selected = uiState.activeTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                val iconVec = if (selected) icons.first else icons.second
                                                if (tab == AppTab.DOWNLOADS && activeDownloadsCount > 0) {
                                                    BadgedBox(badge = { Badge { Text("$activeDownloadsCount") } }) {
                                                        Icon(iconVec, contentDescription = label)
                                                    }
                                                } else {
                                                    Icon(iconVec, contentDescription = label)
                                                }
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    navItems.forEach { (tab, label, icons) ->
                                        val selected = uiState.activeTab == tab
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(tab) },
                                            icon = {
                                                val iconVec = if (selected) icons.first else icons.second
                                                if (tab == AppTab.DOWNLOADS && activeDownloadsCount > 0) {
                                                    BadgedBox(badge = { Badge { Text("$activeDownloadsCount") } }) {
                                                        Icon(iconVec, contentDescription = label)
                                                    }
                                                } else {
                                                    Icon(iconVec, contentDescription = label)
                                                }
                                            },
                                            label = { Text(label, maxLines = 1) },
                                            modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Crossfade(
                                    targetState = uiState.activeTab,
                                    label = "tab_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        AppTab.LIBRARY -> LibraryScreen(
                                            uiState = uiState,
                                            strings = strings,
                                            onSearchChanged = viewModel::updateSearchQuery,
                                            onLanguageFilterSelected = viewModel::selectLanguageFilter,
                                            onCategoryFilterSelected = viewModel::selectCategoryFilter,
                                            onComicClick = viewModel::openComicDetail,
                                            onFeaturedReadClick = { comic ->
                                                comic.chapters.firstOrNull()?.let { ch ->
                                                    viewModel.openReader(comic, ch)
                                                }
                                            },
                                            onImportClick = launchImport
                                        )
                                        AppTab.EXPLORE -> ExploreScreen(
                                            uiState = uiState,
                                            strings = strings,
                                            onQueryChanged = viewModel::updateExploreQuery,
                                            onSearchSubmit = viewModel::searchPublicDomainComics,
                                            onComicClick = viewModel::openComicDetail
                                        )
                                        AppTab.DOWNLOADS -> DownloadsScreen(
                                            uiState = uiState,
                                            strings = strings,
                                            onImportClick = launchImport,
                                            onOpenDownload = viewModel::openDownloadedEntityInReader,
                                            onPauseDownload = viewModel::pauseDownload,
                                            onResumeDownload = viewModel::resumeDownload,
                                            onDeleteDownload = viewModel::deleteDownload,
                                            onOpenImportedComic = { comic ->
                                                comic.chapters.firstOrNull()?.let { ch ->
                                                    viewModel.openReader(comic, ch)
                                                }
                                            },
                                            onDeleteImportedComic = viewModel::deleteImportedComic
                                        )
                                        AppTab.SETTINGS -> SettingsScreen(
                                            uiState = uiState,
                                            strings = strings,
                                            onLanguageSelected = viewModel::setAppLanguage,
                                            onThemeModeSelected = viewModel::setThemeMode,
                                            onScrollModeSelected = viewModel::setReaderScrollMode,
                                            onDownloadFormatSelected = viewModel::setPreferredDownloadFormat,
                                            onClearDownloads = viewModel::clearAllDownloads
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Comic Detail Bottom Sheet
                    uiState.selectedComicForDetail?.let { detailComic ->
                        ComicDetailSheet(
                            comic = detailComic,
                            strings = strings,
                            preferredFormat = uiState.preferences.preferredDownloadFormat,
                            downloadsByChapter = uiState.downloadsByChapter,
                            progressMap = uiState.progressMap,
                            isBookmarked = uiState.bookmarkIds.contains(detailComic.id),
                            onDismiss = viewModel::closeComicDetail,
                            onToggleBookmark = { viewModel.toggleBookmark(detailComic.id) },
                            onReadChapter = { ch -> viewModel.openReader(detailComic, ch) },
                            onDownloadChapter = { ch, fmt -> viewModel.downloadChapter(detailComic, ch, fmt) },
                            onDownloadAll = { fmt -> viewModel.downloadAllChapters(detailComic, fmt) },
                            onPauseDownload = viewModel::pauseDownload,
                            onResumeDownload = viewModel::resumeDownload,
                            onDeleteDownload = viewModel::deleteDownload,
                            onDeleteImported = if (detailComic.sourceType == ComicSourceType.USER_IMPORTED) {
                                { viewModel.deleteImportedComic(detailComic) }
                            } else null
                        )
                    }
                }
            }
        }
    }
}
