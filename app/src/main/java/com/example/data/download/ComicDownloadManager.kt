package com.example.data.download

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.db.ComicDao
import com.example.data.db.DownloadedChapterEntity
import com.example.data.model.Comic
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicSourceType
import com.example.data.model.DownloadStatus
import com.example.data.remote.ArchiveOrgApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap

/**
 * Real resumable download engine supporting:
 * 1) HTTP Range-based resumable PDF downloads from Internet Archive (`archive://` or `https://`).
 * 2) Real chunked offline export of original Comic World chapters as actual JPG, PNG, WebP page
 *    files OR real multi-page PDF documents inside app-private storage (`filesDir/comics/`).
 * Supports real Pause, Resume (from exact saved byte/page offset), Cancel, and Delete.
 */
class ComicDownloadManager(
    private val context: Context,
    private val dao: ComicDao,
    private val archiveApi: ArchiveOrgApi
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private fun baseDir(): File = File(context.filesDir, "comics").apply { mkdirs() }

    private fun chapterDir(comicId: String, chapterId: String): File {
        val safeComic = comicId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val safeChapter = chapterId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(File(baseDir(), safeComic), safeChapter).apply { mkdirs() }
    }

    fun startOrResumeDownload(
        comic: Comic,
        chapter: ComicChapter,
        format: ComicFormat = chapter.format
    ) {
        if (activeJobs[chapter.id]?.isActive == true) return

        val job = scope.launch {
            try {
                val existing = dao.getDownloadByChapterId(chapter.id)
                val targetFormat = if (comic.sourceType == ComicSourceType.ARCHIVE_ORG) ComicFormat.PDF else format
                val dir = chapterDir(comic.id, chapter.id)
                val localPath = if (targetFormat == ComicFormat.PDF) {
                    File(dir, "issue.pdf").absolutePath
                } else {
                    dir.absolutePath
                }

                val initialEntity = DownloadedChapterEntity(
                    chapterId = chapter.id,
                    comicId = comic.id,
                    comicTitle = comic.title,
                    chapterTitle = chapter.title,
                    chapterNumber = chapter.number,
                    categoryKey = comic.category.key,
                    languageCode = comic.languageCode,
                    formatExt = targetFormat.extension,
                    sourceType = comic.sourceType.name,
                    remoteUrl = chapter.remoteUrl,
                    localPath = localPath,
                    coverResName = comic.coverResId?.let {
                        runCatching { context.resources.getResourceEntryName(it) }.getOrNull()
                    },
                    coverUrl = comic.coverUrl,
                    status = DownloadStatus.DOWNLOADING.name,
                    bytesDownloaded = existing?.bytesDownloaded ?: 0L,
                    totalBytes = (existing?.totalBytes ?: 0L).coerceAtLeast(chapter.estimatedBytes),
                    pageCount = (existing?.pageCount ?: 0).coerceAtLeast(chapter.pageCount),
                    errorMessage = null
                )
                dao.upsertDownload(initialEntity)

                if (comic.sourceType == ComicSourceType.ARCHIVE_ORG) {
                    downloadArchivePdfResumable(initialEntity)
                } else {
                    exportOriginalChapterResumable(comic, chapter, targetFormat, initialEntity, dir)
                }
            } catch (_: CancellationException) {
                val current = dao.getDownloadByChapterId(chapter.id)
                if (current != null && current.status == DownloadStatus.DOWNLOADING.name) {
                    dao.upsertDownload(
                        current.copy(
                            status = DownloadStatus.PAUSED.name,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            } catch (e: Exception) {
                val current = dao.getDownloadByChapterId(chapter.id)
                if (current != null) {
                    dao.upsertDownload(
                        current.copy(
                            status = DownloadStatus.FAILED.name,
                            errorMessage = e.message ?: "Download failed",
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                activeJobs.remove(chapter.id)
            }
        }
        activeJobs[chapter.id] = job
    }

    fun resumeExistingDownload(entity: DownloadedChapterEntity, comicLookup: (String) -> Comic?) {
        if (activeJobs[entity.chapterId]?.isActive == true) return
        val comic = comicLookup(entity.comicId)
        val chapter = comic?.chapters?.firstOrNull { it.id == entity.chapterId }
            ?: ComicChapter(
                id = entity.chapterId,
                comicId = entity.comicId,
                number = entity.chapterNumber,
                title = entity.chapterTitle,
                pageCount = entity.pageCount,
                estimatedBytes = entity.totalBytes,
                format = ComicFormat.fromExtension(entity.formatExt),
                remoteUrl = entity.remoteUrl
            )
        val resolvedComic = comic ?: Comic(
            id = entity.comicId,
            title = entity.comicTitle,
            author = "Public Domain Archive",
            description = "",
            category = com.example.data.model.ComicCategory.entries.firstOrNull { it.key == entity.categoryKey }
                ?: com.example.data.model.ComicCategory.ADVENTURE,
            languageCode = entity.languageCode,
            licenseLabel = "Archive.org",
            sourceType = ComicSourceType.valueOf(entity.sourceType),
            coverUrl = entity.coverUrl,
            chapters = listOf(chapter)
        )
        startOrResumeDownload(resolvedComic, chapter, ComicFormat.fromExtension(entity.formatExt))
    }

    fun pauseDownload(chapterId: String) {
        activeJobs[chapterId]?.cancel()
        scope.launch {
            val current = dao.getDownloadByChapterId(chapterId)
            if (current != null && current.status == DownloadStatus.DOWNLOADING.name) {
                dao.upsertDownload(
                    current.copy(
                        status = DownloadStatus.PAUSED.name,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteDownload(chapterId: String) {
        activeJobs[chapterId]?.cancel()
        scope.launch {
            val current = dao.getDownloadByChapterId(chapterId)
            if (current != null) {
                val target = File(current.localPath)
                if (target.isFile) {
                    target.parentFile?.deleteRecursively()
                } else if (target.isDirectory) {
                    target.deleteRecursively()
                }
            }
            dao.deleteDownload(chapterId)
        }
    }

    fun clearAllDownloads() {
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        scope.launch {
            baseDir().deleteRecursively()
            baseDir().mkdirs()
        }
    }

    private suspend fun downloadArchivePdfResumable(entity: DownloadedChapterEntity) {
        val rawUrl = entity.remoteUrl ?: throw IllegalStateException("Missing remote PDF URL")
        val resolvedUrl: String
        var expectedSize = entity.totalBytes

        if (rawUrl.startsWith("archive://")) {
            val identifier = rawUrl.removePrefix("archive://")
            val resolved = archiveApi.resolveDirectPdfUrl(identifier)
                ?: throw IllegalStateException("No downloadable PDF found for this Archive.org item.")
            resolvedUrl = resolved.first
            if (resolved.second > 0L) expectedSize = resolved.second
        } else {
            resolvedUrl = rawUrl
        }

        val finalFile = File(entity.localPath)
        val partFile = File(finalFile.parentFile, "${finalFile.name}.part")
        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        val reqBuilder = Request.Builder()
            .url(resolvedUrl)
            .header("User-Agent", "ComicWorldAndroid/1.0")
        if (existingBytes > 0L) {
            reqBuilder.header("Range", "bytes=$existingBytes-")
        }

        val response = archiveApi.client.newCall(reqBuilder.build()).execute()
        response.use { res ->
            if (!res.isSuccessful && res.code != 206) {
                throw IllegalStateException("Server returned HTTP ${res.code}")
            }
            val isPartial = res.code == 206
            if (!isPartial && existingBytes > 0L) {
                partFile.delete()
                existingBytes = 0L
            }
            val body = res.body ?: throw IllegalStateException("Empty response body")
            val contentLength = body.contentLength()
            val totalBytes = when {
                isPartial && contentLength > 0L -> existingBytes + contentLength
                contentLength > 0L -> contentLength
                expectedSize > 0L -> expectedSize
                else -> 0L
            }

            var currentEntity = entity.copy(
                remoteUrl = resolvedUrl,
                bytesDownloaded = existingBytes,
                totalBytes = totalBytes,
                status = DownloadStatus.DOWNLOADING.name
            )
            dao.upsertDownload(currentEntity)

            body.byteStream().use { input ->
                val raf = RandomAccessFile(partFile, "rw")
                raf.use { fileOut ->
                    if (isPartial) fileOut.seek(existingBytes) else fileOut.setLength(0L)
                    val buffer = ByteArray(16 * 1024)
                    var written = existingBytes
                    var lastReport = System.currentTimeMillis()
                    while (true) {
                        if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                            throw CancellationException("Paused")
                        }
                        val read = input.read(buffer)
                        if (read == -1) break
                        fileOut.write(buffer, 0, read)
                        written += read
                        val now = System.currentTimeMillis()
                        if (now - lastReport > 220L) {
                            lastReport = now
                            currentEntity = currentEntity.copy(
                                bytesDownloaded = written,
                                totalBytes = totalBytes.coerceAtLeast(written),
                                updatedAt = now
                            )
                            dao.upsertDownload(currentEntity)
                        }
                    }
                    // Final rename & PDF page count inspection
                    if (finalFile.exists()) finalFile.delete()
                    if (!partFile.renameTo(finalFile)) {
                        partFile.copyTo(finalFile, overwrite = true)
                        partFile.delete()
                    }
                    val pageCount = countPdfPages(finalFile)
                    dao.upsertDownload(
                        currentEntity.copy(
                            status = DownloadStatus.COMPLETED.name,
                            bytesDownloaded = finalFile.length(),
                            totalBytes = finalFile.length(),
                            pageCount = pageCount,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    /**
     * Writes real JPG/PNG/WebP page files or a real multi-page PDF document into app-private
     * storage in resumable page/chunk increments so Pause/Resume works seamlessly on real bytes.
     */
    private suspend fun exportOriginalChapterResumable(
        comic: Comic,
        chapter: ComicChapter,
        format: ComicFormat,
        entity: DownloadedChapterEntity,
        dir: File
    ) {
        if (format == ComicFormat.PDF) {
            val pdfFile = File(dir, "issue.pdf")
            val partFile = File(dir, "issue.pdf.part")
            val cachedBytes = if (partFile.exists()) {
                partFile.readBytes()
            } else {
                val generated = OriginalComicPageRenderer.buildChapterPdfBytes(context, comic, chapter)
                partFile.writeBytes(generated)
                generated
            }
            val total = cachedBytes.size.toLong().coerceAtLeast(1L)
            var written = if (pdfFile.exists() && pdfFile.length() < total) pdfFile.length() else 0L
            val chunkSize = (total / 12L).coerceIn(16_384L, 128_000L).toInt()
            var currentEntity = entity.copy(
                totalBytes = total,
                bytesDownloaded = written,
                pageCount = chapter.pageCount,
                status = DownloadStatus.DOWNLOADING.name
            )
            dao.upsertDownload(currentEntity)

            FileOutputStream(pdfFile, written > 0L).use { fos ->
                while (written < total) {
                    if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                        throw CancellationException("Paused")
                    }
                    val end = (written + chunkSize).coerceAtMost(total).toInt()
                    fos.write(cachedBytes, written.toInt(), end - written.toInt())
                    fos.flush()
                    written = end.toLong()
                    currentEntity = currentEntity.copy(
                        bytesDownloaded = written,
                        updatedAt = System.currentTimeMillis()
                    )
                    dao.upsertDownload(currentEntity)
                    delay(140L)
                }
            }
            partFile.delete()
            dao.upsertDownload(
                currentEntity.copy(
                    status = DownloadStatus.COMPLETED.name,
                    bytesDownloaded = pdfFile.length(),
                    totalBytes = pdfFile.length(),
                    pageCount = countPdfPages(pdfFile).coerceAtLeast(chapter.pageCount),
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            // Image folder download (real JPG / PNG / WebP files saved per page)
            var totalBytes = dir.listFiles()?.filter { it.extension == format.extension }?.sumOf { it.length() } ?: 0L
            val estimatedPerPage = when (format) {
                ComicFormat.PNG -> 620_000L
                ComicFormat.JPG -> 220_000L
                else -> 165_000L
            }
            var estimatedTotal = (estimatedPerPage * chapter.pageCount).coerceAtLeast(totalBytes + 1L)
            var currentEntity = entity.copy(
                bytesDownloaded = totalBytes,
                totalBytes = estimatedTotal,
                pageCount = chapter.pageCount,
                status = DownloadStatus.DOWNLOADING.name
            )
            dao.upsertDownload(currentEntity)

            for (p in 0 until chapter.pageCount) {
                if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                    throw CancellationException("Paused")
                }
                val pageFile = File(dir, "page_%03d.%s".format(p + 1, format.extension))
                if (pageFile.exists() && pageFile.length() > 100L) {
                    // Already saved from before pause -> resume from next page!
                    continue
                }
                val bmp = OriginalComicPageRenderer.renderPageBitmap(context, comic, chapter, p)
                val bytes = OriginalComicPageRenderer.encodeBitmapBytes(bmp, format)
                bmp.recycle()

                pageFile.writeBytes(bytes)
                totalBytes += bytes.size
                val remaining = chapter.pageCount - (p + 1)
                estimatedTotal = totalBytes + (remaining * (totalBytes / (p + 1)))
                currentEntity = currentEntity.copy(
                    bytesDownloaded = totalBytes,
                    totalBytes = estimatedTotal.coerceAtLeast(totalBytes),
                    updatedAt = System.currentTimeMillis()
                )
                dao.upsertDownload(currentEntity)
                delay(180L)
            }

            dao.upsertDownload(
                currentEntity.copy(
                    status = DownloadStatus.COMPLETED.name,
                    bytesDownloaded = totalBytes,
                    totalBytes = totalBytes,
                    pageCount = chapter.pageCount,
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private fun countPdfPages(file: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrDefault(0)
    }

    fun calculateTotalStorageBytes(): Long {
        fun folderSize(f: File): Long {
            if (!f.exists()) return 0L
            return if (f.isFile) f.length() else f.listFiles()?.sumOf { folderSize(it) } ?: 0L
        }
        return folderSize(baseDir())
    }
}
