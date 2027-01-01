package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ComicRepository
import com.example.data.db.DownloadedChapterEntity
import com.example.data.db.ReadingProgressEntity
import com.example.data.model.ActiveReaderRequest
import com.example.data.model.Comic
import com.example.data.model.ComicCategory
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicSourceType
import com.example.data.model.DownloadStatus
import com.example.data.model.ReaderScrollMode
import com.example.data.model.ThemeMode
import com.example.data.prefs.UserPreferences
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.UiStrings
import com.example.ui.i18n.UiStringsProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class AppTab {
    LIBRARY,
    EXPLORE,
    DOWNLOADS,
    SETTINGS
}

data class ExploreState(
    val query: String = "",
    val isLoading: Boolean = false,
    val comics: List<Comic> = emptyList(),
    val error: String? = null,
    val hasLoaded: Boolean = false
)

data class ComicWorldUiState(
    val activeTab: AppTab = AppTab.LIBRARY,
    val preferences: UserPreferences = UserPreferences(),
    val searchQuery: String = "",
    val selectedLanguageFilter: String? = null, // null = All
    val selectedCategoryFilter: ComicCategory? = null, // null = All
    val originalComics: List<Comic> = emptyList(),
    val importedComics: List<Comic> = emptyList(),
    val downloads: List<DownloadedChapterEntity> = emptyList(),
    val progressMap: Map<String, ReadingProgressEntity> = emptyMap(),
    val bookmarkIds: Set<String> = emptySet(),
    val explore: ExploreState = ExploreState(),
    val selectedComicForDetail: Comic? = null,
    val activeReader: ActiveReaderRequest? = null,
    val storageUsedBytes: Long = 0L,
    val snackbarMessage: String? = null
) {
    val language: AppLanguage get() = AppLanguage.fromCode(preferences.languageCode)
    val strings: UiStrings get() = UiStringsProvider.forCode(preferences.languageCode)
    val downloadsByChapter: Map<String, DownloadedChapterEntity> get() = downloads.associateBy { it.chapterId }

    val filteredLibraryComics: List<Comic>
        get() {
            val all = importedComics + originalComics
            return all.filter { comic ->
                val matchesLang = selectedLanguageFilter == null ||
                    comic.languageCode.equals(selectedLanguageFilter, ignoreCase = true)
                val matchesCat = selectedCategoryFilter == null || comic.category == selectedCategoryFilter
                val q = searchQuery.trim()
                val matchesQuery = q.isEmpty() ||
                    comic.title.contains(q, ignoreCase = true) ||
                    comic.description.contains(q, ignoreCase = true) ||
                    comic.author.contains(q, ignoreCase = true)
                matchesLang && matchesCat && matchesQuery
            }
        }
}

class ComicWorldViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ComicRepository(application)

    private val activeTab = MutableStateFlow(AppTab.LIBRARY)
    private val searchQuery = MutableStateFlow("")
    private val selectedLanguageFilter = MutableStateFlow<String?>(null)
    private val selectedCategoryFilter = MutableStateFlow<ComicCategory?>(null)
    private val exploreState = MutableStateFlow(ExploreState())
    private val selectedComicForDetail = MutableStateFlow<Comic?>(null)
    private val activeReader = MutableStateFlow<ActiveReaderRequest?>(null)
    private val storageUsedBytes = MutableStateFlow(repository.getTotalStorageBytes())
    private val snackbarMessage = MutableStateFlow<String?>(null)

    private val filtersFlow = combine(
        activeTab,
        searchQuery,
        selectedLanguageFilter,
        selectedCategoryFilter
    ) { tab, query, lang, cat ->
        FilterBundle(tab, query, lang, cat)
    }

    private val overlaysFlow = combine(
        exploreState,
        selectedComicForDetail,
        activeReader,
        storageUsedBytes,
        snackbarMessage
    ) { explore, detail, reader, storage, snack ->
        OverlayBundle(explore, detail, reader, storage, snack)
    }

    val uiState: StateFlow<ComicWorldUiState> = combine(
        repository.preferencesFlow,
        repository.importedComicsFlow,
        repository.downloadsFlow,
        repository.progressFlow,
        repository.bookmarkIdsFlow,
        filtersFlow,
        overlaysFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val prefs = args[0] as UserPreferences
        @Suppress("UNCHECKED_CAST")
        val imported = args[1] as List<Comic>
        @Suppress("UNCHECKED_CAST")
        val downloads = args[2] as List<DownloadedChapterEntity>
        @Suppress("UNCHECKED_CAST")
        val progressList = args[3] as List<ReadingProgressEntity>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = args[4] as Set<String>
        val filters = args[5] as FilterBundle
        val overlays = args[6] as OverlayBundle

        ComicWorldUiState(
            activeTab = filters.tab,
            preferences = prefs,
            searchQuery = filters.query,
            selectedLanguageFilter = filters.languageFilter,
            selectedCategoryFilter = filters.categoryFilter,
            originalComics = repository.getOriginalComics(),
            importedComics = imported,
            downloads = downloads,
            progressMap = progressList.associateBy { it.chapterId },
            bookmarkIds = bookmarks,
            explore = overlays.explore,
            selectedComicForDetail = overlays.detail,
            activeReader = overlays.reader,
            storageUsedBytes = overlays.storage,
            snackbarMessage = overlays.snack
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ComicWorldUiState(
            originalComics = repository.getOriginalComics()
        )
    )

    init {
        viewModelScope.launch {
            repository.downloadsFlow.collect {
                storageUsedBytes.value = repository.getTotalStorageBytes()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        activeTab.value = tab
        if (tab == AppTab.EXPLORE && !exploreState.value.hasLoaded) {
            searchPublicDomainComics(exploreState.value.query)
        }
    }

    fun updateSearchQuery(q: String) {
        searchQuery.value = q
    }

    fun selectLanguageFilter(code: String?) {
        selectedLanguageFilter.value = code
    }

    fun selectCategoryFilter(category: ComicCategory?) {
        selectedCategoryFilter.value = category
    }

    fun openComicDetail(comic: Comic) {
        selectedComicForDetail.value = comic
    }

    fun closeComicDetail() {
        selectedComicForDetail.value = null
    }

    fun setAppLanguage(code: String) {
        viewModelScope.launch {
            repository.setLanguage(code)
            snackbarMessage.value = "Language: ${AppLanguage.fromCode(code).nativeName}"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setReaderScrollMode(mode: ReaderScrollMode) {
        viewModelScope.launch { repository.setReaderScrollMode(mode) }
    }

    fun setPreferredDownloadFormat(format: ComicFormat) {
        viewModelScope.launch { repository.setPreferredDownloadFormat(format) }
    }

    fun toggleBookmark(comicId: String) {
        val current = uiState.value.bookmarkIds.contains(comicId)
        viewModelScope.launch { repository.toggleBookmark(comicId, current) }
    }

    fun downloadChapter(comic: Comic, chapter: ComicChapter, format: ComicFormat) {
        repository.startOrResumeDownload(comic, chapter, format)
        snackbarMessage.value = "Downloading ${chapter.title} (${format.label})"
    }

    fun downloadAllChapters(comic: Comic, format: ComicFormat) {
        comic.chapters.forEach { chapter ->
            val existing = uiState.value.downloadsByChapter[chapter.id]
            if (existing?.status != DownloadStatus.COMPLETED.name) {
                repository.startOrResumeDownload(comic, chapter, format)
            }
        }
        snackbarMessage.value = "Queued ${comic.chapters.size} chapter(s)"
    }

    fun pauseDownload(chapterId: String) {
        repository.pauseDownload(chapterId)
    }

    fun resumeDownload(entity: DownloadedChapterEntity) {
        repository.resumeDownload(entity, uiState.value.explore.comics + uiState.value.importedComics)
    }

    fun deleteDownload(chapterId: String) {
        repository.deleteDownload(chapterId)
        storageUsedBytes.value = repository.getTotalStorageBytes()
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            repository.clearAllDownloads()
            storageUsedBytes.value = 0L
            snackbarMessage.value = "Offline storage cleared"
        }
    }

    fun openReader(comic: Comic, chapter: ComicChapter) {
        val state = uiState.value
        val progress = state.progressMap[chapter.id]?.lastPage ?: 0
        val dl = state.downloadsByChapter[chapter.id]
        val localReady = dl?.takeIf {
            it.status == DownloadStatus.COMPLETED.name && File(it.localPath).exists()
        }
        val importedPath = if (comic.sourceType == ComicSourceType.USER_IMPORTED) {
            chapter.remoteUrl?.takeIf { File(it).exists() }
        } else null

        if (comic.sourceType == ComicSourceType.ARCHIVE_ORG && localReady == null) {
            // Start real download first so Archive.org PDFs can be viewed cleanly via PdfRenderer
            downloadChapter(comic, chapter, ComicFormat.PDF)
            snackbarMessage.value = "Downloading PDF for offline reading..."
            return
        }

        selectedComicForDetail.value = null
        activeReader.value = ActiveReaderRequest(
            comic = comic,
            chapter = chapter,
            initialPage = progress.coerceIn(0, (localReady?.pageCount ?: chapter.pageCount).coerceAtLeast(1) - 1),
            localPath = localReady?.localPath ?: importedPath,
            localFormat = localReady?.let { ComicFormat.fromExtension(it.formatExt) }
                ?: if (importedPath != null) chapter.format else null
        )
    }

    fun openDownloadedEntityInReader(entity: DownloadedChapterEntity) {
        val file = File(entity.localPath)
        if (!file.exists()) {
            snackbarMessage.value = "File missing — please re-download"
            return
        }
        val comic = repository.findOriginalComic(entity.comicId)
            ?: uiState.value.explore.comics.firstOrNull { it.id == entity.comicId }
            ?: Comic(
                id = entity.comicId,
                title = entity.comicTitle,
                author = "Offline Library",
                description = entity.chapterTitle,
                category = ComicCategory.entries.firstOrNull { it.key == entity.categoryKey } ?: ComicCategory.ADVENTURE,
                languageCode = entity.languageCode,
                licenseLabel = "Offline Copy",
                sourceType = runCatching { ComicSourceType.valueOf(entity.sourceType) }.getOrDefault(ComicSourceType.ORIGINAL_LOCAL),
                coverUrl = entity.coverUrl,
                chapters = listOf(
                    ComicChapter(
                        id = entity.chapterId,
                        comicId = entity.comicId,
                        number = entity.chapterNumber,
                        title = entity.chapterTitle,
                        pageCount = entity.pageCount.coerceAtLeast(1),
                        estimatedBytes = entity.totalBytes,
                        format = ComicFormat.fromExtension(entity.formatExt),
                        remoteUrl = entity.remoteUrl
                    )
                )
            )
        val chapter = comic.chapters.firstOrNull { it.id == entity.chapterId } ?: comic.chapters.first()
        val lastPage = uiState.value.progressMap[entity.chapterId]?.lastPage ?: 0
        activeReader.value = ActiveReaderRequest(
            comic = comic,
            chapter = chapter,
            initialPage = lastPage.coerceAtLeast(0),
            localPath = entity.localPath,
            localFormat = ComicFormat.fromExtension(entity.formatExt)
        )
    }

    fun closeReader() {
        activeReader.value = null
    }

    fun saveReadingProgress(comicId: String, chapterId: String, page: Int, totalPages: Int) {
        viewModelScope.launch {
            repository.saveProgress(comicId, chapterId, page, totalPages)
        }
    }

    fun updateExploreQuery(q: String) {
        exploreState.value = exploreState.value.copy(query = q)
    }

    fun searchPublicDomainComics(query: String) {
        viewModelScope.launch {
            exploreState.value = exploreState.value.copy(
                query = query,
                isLoading = true,
                error = null,
                hasLoaded = true
            )
            runCatching {
                repository.searchArchiveComics(query)
            }.onSuccess { results ->
                exploreState.value = exploreState.value.copy(
                    isLoading = false,
                    comics = results,
                    error = null
                )
            }.onFailure { err ->
                exploreState.value = exploreState.value.copy(
                    isLoading = false,
                    error = err.message ?: "Unable to connect to Internet Archive"
                )
            }
        }
    }

    fun importLocalFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val comic = repository.importLocalComicUris(uris, uiState.value.preferences.languageCode)
            if (comic != null) {
                snackbarMessage.value = "Imported: ${comic.title}"
                storageUsedBytes.value = repository.getTotalStorageBytes()
            } else {
                snackbarMessage.value = "Could not import selected file(s)"
            }
        }
    }

    fun deleteImportedComic(comic: Comic) {
        viewModelScope.launch {
            repository.deleteImportedComic(comic)
            if (selectedComicForDetail.value?.id == comic.id) selectedComicForDetail.value = null
            snackbarMessage.value = "Removed ${comic.title}"
        }
    }

    fun consumeSnackbar() {
        snackbarMessage.value = null
    }

    private data class FilterBundle(
        val tab: AppTab,
        val query: String,
        val languageFilter: String?,
        val categoryFilter: ComicCategory?
    )

    private data class OverlayBundle(
        val explore: ExploreState,
        val detail: Comic?,
        val reader: ActiveReaderRequest?,
        val storage: Long,
        val snack: String?
    )
}
