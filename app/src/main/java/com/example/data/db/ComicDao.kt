package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ComicDao {
    @Query("SELECT * FROM downloaded_chapters ORDER BY updatedAt DESC")
    fun observeAllDownloads(): Flow<List<DownloadedChapterEntity>>

    @Query("SELECT * FROM downloaded_chapters WHERE chapterId = :chapterId LIMIT 1")
    suspend fun getDownloadByChapterId(chapterId: String): DownloadedChapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(entity: DownloadedChapterEntity)

    @Query("DELETE FROM downloaded_chapters WHERE chapterId = :chapterId")
    suspend fun deleteDownload(chapterId: String)

    @Query("SELECT * FROM reading_progress ORDER BY updatedAt DESC")
    fun observeAllProgress(): Flow<List<ReadingProgressEntity>>

    @Query("SELECT * FROM reading_progress WHERE chapterId = :chapterId LIMIT 1")
    suspend fun getProgress(chapterId: String): ReadingProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entity: ReadingProgressEntity)

    @Query("SELECT * FROM imported_comics ORDER BY importedAt DESC")
    fun observeImportedComics(): Flow<List<ImportedComicEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImportedComic(entity: ImportedComicEntity)

    @Query("DELETE FROM imported_comics WHERE id = :id")
    suspend fun deleteImportedComic(id: String)

    @Query("SELECT comicId FROM bookmarks")
    fun observeBookmarkIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE comicId = :comicId")
    suspend fun removeBookmark(comicId: String)
}
