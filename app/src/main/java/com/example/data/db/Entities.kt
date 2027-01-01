package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloaded_chapters")
data class DownloadedChapterEntity(
    @PrimaryKey val chapterId: String,
    val comicId: String,
    val comicTitle: String,
    val chapterTitle: String,
    val chapterNumber: Int,
    val categoryKey: String,
    val languageCode: String,
    val formatExt: String,
    val sourceType: String,
    val remoteUrl: String? = null,
    val localPath: String,
    val coverResName: String? = null,
    val coverUrl: String? = null,
    val status: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val pageCount: Int,
    val errorMessage: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val chapterId: String,
    val comicId: String,
    val lastPage: Int,
    val totalPages: Int,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "imported_comics")
data class ImportedComicEntity(
    @PrimaryKey val id: String,
    val title: String,
    val filePath: String,
    val formatExt: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val languageCode: String,
    val categoryKey: String,
    val importedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val comicId: String,
    val createdAt: Long = System.currentTimeMillis()
)
