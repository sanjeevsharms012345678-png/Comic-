package com.example.data

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.data.catalog.OriginalComicsCatalog
import com.example.data.db.BookmarkEntity
import com.example.data.db.ComicDatabase
import com.example.data.db.DownloadedChapterEntity
import com.example.data.db.ImportedComicEntity
import com.example.data.db.ReadingProgressEntity
import com.example.data.download.ComicDownloadManager
import com.example.data.model.Comic
import com.example.data.model.ComicCategory
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicSourceType
import com.example.data.model.ReaderScrollMode
import com.example.data.model.ThemeMode
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.UserPreferences
import com.example.data.remote.ArchiveOrgApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ComicRepository(private val context: Context) {
    private val db = ComicDatabase.getInstance(context)
    private val dao = db.comicDao()
    private val prefs = AppPreferences(context)
    val archiveApi = ArchiveOrgApi()
    val downloadManager = ComicDownloadManager(context, dao, archiveApi)

    val preferencesFlow: Flow<UserPreferences> = prefs.preferencesFlow
    val downloadsFlow: Flow<List<DownloadedChapterEntity>> = dao.observeAllDownloads()
    val progressFlow: Flow<List<ReadingProgressEntity>> = dao.observeAllProgress()
    val bookmarkIdsFlow: Flow<Set<String>> = dao.observeBookmarkIds().map { it.toSet() }

    val importedComicsFlow: Flow<List<Comic>> = dao.observeImportedComics().map { entities ->
        entities.map { entity -> entity.toComic() }
    }

    fun getOriginalComics(): List<Comic> = OriginalComicsCatalog.comics

    fun findOriginalComic(id: String): Comic? = OriginalComicsCatalog.findById(id)

    suspend fun searchArchiveComics(query: String): List<Comic> = archiveApi.searchPublicDomainComics(query)

    suspend fun setLanguage(code: String) = prefs.setLanguage(code)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setReaderScrollMode(mode: ReaderScrollMode) = prefs.setReaderScrollMode(mode)
    suspend fun setPreferredDownloadFormat(format: ComicFormat) = prefs.setPreferredDownloadFormat(format)

    suspend fun toggleBookmark(comicId: String, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) dao.removeBookmark(comicId)
        else dao.addBookmark(BookmarkEntity(comicId))
    }

    suspend fun saveProgress(comicId: String, chapterId: String, lastPage: Int, totalPages: Int) {
        dao.upsertProgress(
            ReadingProgressEntity(
                chapterId = chapterId,
                comicId = comicId,
                lastPage = lastPage,
                totalPages = totalPages,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    fun startOrResumeDownload(comic: Comic, chapter: ComicChapter, format: ComicFormat) {
        downloadManager.startOrResumeDownload(comic, chapter, format)
    }

    fun resumeDownload(entity: DownloadedChapterEntity, extraComics: List<Comic>) {
        downloadManager.resumeExistingDownload(entity) { id ->
            OriginalComicsCatalog.findById(id) ?: extraComics.firstOrNull { it.id == id }
        }
    }

    fun pauseDownload(chapterId: String) = downloadManager.pauseDownload(chapterId)

    fun deleteDownload(chapterId: String) = downloadManager.deleteDownload(chapterId)

    suspend fun clearAllDownloads() {
        downloadManager.clearAllDownloads()
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    fun getTotalStorageBytes(): Long = downloadManager.calculateTotalStorageBytes()

    /**
     * Imports user-selected local PDF, JPG, PNG, or WebP files via Android's zero-permission
     * Storage Access Framework (`OpenMultipleDocuments`) into app-private storage.
     */
    suspend fun importLocalComicUris(
        uris: List<Uri>,
        defaultLanguageCode: String
    ): Comic? = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext null
        val importRoot = File(context.filesDir, "imported").apply { mkdirs() }
        val comicId = "imp_${UUID.randomUUID().toString().take(8)}"

        if (uris.size == 1) {
            val uri = uris.first()
            val displayName = queryDisplayName(uri) ?: "Imported Comic"
            val ext = displayName.substringAfterLast('.', "").lowercase()
                .ifBlank {
                    when (context.contentResolver.getType(uri)) {
                        "application/pdf" -> "pdf"
                        "image/webp" -> "webp"
                        "image/jpeg" -> "jpg"
                        else -> "png"
                    }
                }
            val safeExt = if (ext in listOf("pdf", "jpg", "jpeg", "png", "webp")) {
                if (ext == "jpeg") "jpg" else ext
            } else "pdf"
            val destFile = File(File(importRoot, comicId).apply { mkdirs() }, "comic.$safeExt")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return@withContext null

            val pages = if (safeExt == "pdf") countPdfPages(destFile).coerceAtLeast(1) else 1
            val entity = ImportedComicEntity(
                id = comicId,
                title = displayName.substringBeforeLast('.').ifBlank { "Imported Comic" },
                filePath = destFile.absolutePath,
                formatExt = safeExt,
                pageCount = pages,
                sizeBytes = destFile.length(),
                languageCode = defaultLanguageCode,
                categoryKey = ComicCategory.ADVENTURE.key
            )
            dao.upsertImportedComic(entity)
            return@withContext entity.toComic()
        } else {
            // Multiple image pages -> bundle into a single readable comic folder
            val folder = File(importRoot, comicId).apply { mkdirs() }
            var totalBytes = 0L
            var savedCount = 0
            val firstName = queryDisplayName(uris.first()) ?: "Imported Images"
            uris.forEachIndexed { idx, uri ->
                val mime = context.contentResolver.getType(uri).orEmpty()
                val ext = when {
                    mime.contains("webp") -> "webp"
                    mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
                    else -> "png"
                }
                val dest = File(folder, "page_%03d.%s".format(idx + 1, ext))
                val copied = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    dest.length()
                }.getOrDefault(0L)
                if (copied > 0L) {
                    totalBytes += copied
                    savedCount++
                }
            }
            if (savedCount == 0) return@withContext null
            val entity = ImportedComicEntity(
                id = comicId,
                title = firstName.substringBeforeLast('.').ifBlank { "Imported Comic" },
                filePath = folder.absolutePath,
                formatExt = "png",
                pageCount = savedCount,
                sizeBytes = totalBytes,
                languageCode = defaultLanguageCode,
                categoryKey = ComicCategory.ADVENTURE.key
            )
            dao.upsertImportedComic(entity)
            return@withContext entity.toComic()
        }
    }

    suspend fun deleteImportedComic(comic: Comic) = withContext(Dispatchers.IO) {
        val f = comic.coverFilePath?.let { File(it) }
            ?: comic.chapters.firstOrNull()?.remoteUrl?.let { File(it) }
        if (f != null) {
            if (f.isFile) f.parentFile?.deleteRecursively() else f.deleteRecursively()
        }
        dao.deleteImportedComic(comic.id)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }

    private fun countPdfPages(file: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            }
        }.getOrDefault(1)
    }

    private fun ImportedComicEntity.toComic(): Comic {
        val format = ComicFormat.fromExtension(formatExt)
        val firstImage = if (File(filePath).isDirectory) {
            File(filePath).listFiles()?.sortedBy { it.name }?.firstOrNull()?.absolutePath
        } else null
        return Comic(
            id = id,
            title = title,
            author = "Local Import",
            description = "Imported ${format.label} comic stored offline on this device.",
            category = ComicCategory.entries.firstOrNull { it.key == categoryKey } ?: ComicCategory.ADVENTURE,
            languageCode = languageCode,
            licenseLabel = "Personal File",
            sourceType = ComicSourceType.USER_IMPORTED,
            coverFilePath = firstImage,
            accentColorHex = 0xFF818CF8L,
            secondaryColorHex = 0xFF1E293BL,
            issueTag = format.label,
            year = "Local",
            chapters = listOf(
                ComicChapter(
                    id = "${id}_local",
                    comicId = id,
                    number = 1,
                    title = title,
                    pageCount = pageCount,
                    estimatedBytes = sizeBytes,
                    format = format,
                    remoteUrl = filePath
                )
            )
        )
    }
}
