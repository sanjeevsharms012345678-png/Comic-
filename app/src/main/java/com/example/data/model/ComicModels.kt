package com.example.data.model

import androidx.annotation.DrawableRes

enum class ComicCategory(val key: String) {
    ADVENTURE("adventure"),
    FANTASY("fantasy"),
    COMEDY("comedy"),
    MYSTERY("mystery"),
    SUPERHERO("superhero")
}

enum class ComicFormat(val extension: String, val label: String, val mimeType: String) {
    PDF("pdf", "PDF", "application/pdf"),
    WEBP("webp", "WebP", "image/webp"),
    PNG("png", "PNG", "image/png"),
    JPG("jpg", "JPG", "image/jpeg");

    companion object {
        fun fromExtension(ext: String): ComicFormat {
            return when (ext.lowercase()) {
                "pdf" -> PDF
                "webp" -> WEBP
                "png" -> PNG
                "jpg", "jpeg" -> JPG
                else -> PNG
            }
        }
    }
}

enum class ComicSourceType {
    ORIGINAL_LOCAL,
    ARCHIVE_ORG,
    USER_IMPORTED
}

enum class DownloadStatus {
    NOT_DOWNLOADED,
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ReaderScrollMode {
    VERTICAL,
    HORIZONTAL
}

data class ComicPanelSpec(
    val caption: String,
    val dialogue: String,
    val speaker: String,
    val accentColorHex: Long,
    val moodTag: String
)

data class ComicChapter(
    val id: String,
    val comicId: String,
    val number: Int,
    val title: String,
    val pageCount: Int,
    val estimatedBytes: Long,
    val format: ComicFormat = ComicFormat.WEBP,
    val remoteUrl: String? = null,
    val panelsByPage: List<List<ComicPanelSpec>> = emptyList()
)

data class Comic(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val category: ComicCategory,
    val languageCode: String,
    val licenseLabel: String,
    val sourceType: ComicSourceType,
    @DrawableRes val coverResId: Int? = null,
    val coverUrl: String? = null,
    val coverFilePath: String? = null,
    val accentColorHex: Long = 0xFFFFB830L,
    val secondaryColorHex: Long = 0xFF1F6FEB,
    val issueTag: String = "#01",
    val chapters: List<ComicChapter> = emptyList(),
    val year: String = "2026"
)

data class ReaderPageSource(
    val pageIndex: Int,
    val filePath: String? = null,
    val isPdfPage: Boolean = false,
    val pdfPageIndex: Int = 0,
    val comicId: String? = null,
    val chapterId: String? = null
)

data class ActiveReaderRequest(
    val comic: Comic,
    val chapter: ComicChapter,
    val initialPage: Int = 0,
    val localPath: String? = null,
    val localFormat: ComicFormat? = null
)
