package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DownloadedChapterEntity
import com.example.data.db.ReadingProgressEntity
import com.example.data.model.Comic
import com.example.data.model.ComicChapter
import com.example.data.model.ComicFormat
import com.example.data.model.ComicSourceType
import com.example.data.model.DownloadStatus
import com.example.ui.components.ComicCoverArtwork
import com.example.ui.components.formatBytes
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.UiStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicDetailSheet(
    comic: Comic,
    strings: UiStrings,
    preferredFormat: ComicFormat,
    downloadsByChapter: Map<String, DownloadedChapterEntity>,
    progressMap: Map<String, ReadingProgressEntity>,
    isBookmarked: Boolean,
    onDismiss: () -> Unit,
    onToggleBookmark: () -> Unit,
    onReadChapter: (ComicChapter) -> Unit,
    onDownloadChapter: (ComicChapter, ComicFormat) -> Unit,
    onDownloadAll: (ComicFormat) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (DownloadedChapterEntity) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onDeleteImported: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedFormat by remember(comic.id, preferredFormat) {
        mutableStateOf(
            if (comic.sourceType == ComicSourceType.ARCHIVE_ORG) ComicFormat.PDF else preferredFormat
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ComicCoverArtwork(
                        comic = comic,
                        modifier = Modifier
                            .width(116.dp)
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color(comic.accentColorHex).copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = when (comic.sourceType) {
                                        ComicSourceType.ORIGINAL_LOCAL -> strings.originalBadge
                                        ComicSourceType.ARCHIVE_ORG -> strings.publicDomainBadge
                                        ComicSourceType.USER_IMPORTED -> strings.importedBadge
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = AppLanguage.fromCode(comic.languageCode).nativeName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = comic.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${comic.author} · ${comic.year}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${strings.categoryLabel(comic.category)} · ${comic.licenseLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = onToggleBookmark,
                                modifier = Modifier.testTag("detail_bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isBookmarked) strings.bookmarked else strings.bookmark,
                                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (onDeleteImported != null) {
                                IconButton(
                                    onClick = onDeleteImported,
                                    modifier = Modifier.testTag("detail_delete_imported_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = strings.delete,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = comic.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Format picker for original comics (WebP, PNG, JPG, PDF)
            if (comic.sourceType == ComicSourceType.ORIGINAL_LOCAL) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.formatLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ComicFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = selectedFormat == fmt,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.label) },
                                    modifier = Modifier.testTag("detail_format_${fmt.extension}")
                                )
                            }
                        }
                    }
                }
            }

            // Primary action buttons (Read Ch 1 + Download All)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    comic.chapters.firstOrNull()?.let { firstCh ->
                        val hasProgress = (progressMap[firstCh.id]?.lastPage ?: 0) > 0
                        Button(
                            onClick = { onReadChapter(firstCh) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_read_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (hasProgress) strings.continueReading else strings.readNow)
                        }
                    }
                    if (comic.sourceType != ComicSourceType.USER_IMPORTED) {
                        OutlinedButton(
                            onClick = { onDownloadAll(selectedFormat) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("detail_download_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.downloadAll)
                        }
                    }
                }
            }

            // Chapters list with individual download/pause/resume/delete controls
            item {
                Text(
                    text = strings.chaptersTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items(comic.chapters, key = { it.id }) { chapter ->
                val dl = downloadsByChapter[chapter.id]
                val status = dl?.let {
                    runCatching { DownloadStatus.valueOf(it.status) }.getOrNull()
                } ?: DownloadStatus.NOT_DOWNLOADED
                val progress = progressMap[chapter.id]

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${chapter.number}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chapter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = buildString {
                                    if (chapter.pageCount > 0) append(strings.pagesCount(chapter.pageCount))
                                    if (dl != null) {
                                        if (isNotEmpty()) append(" · ")
                                        append(dl.formatExt.uppercase())
                                        append(" · ")
                                        append(formatBytes(dl.bytesDownloaded))
                                        if (dl.totalBytes > 0L) append(" / ${formatBytes(dl.totalBytes)}")
                                    } else if (chapter.estimatedBytes > 0L) {
                                        if (isNotEmpty()) append(" · ")
                                        append(formatBytes(chapter.estimatedBytes))
                                    }
                                    if (progress != null && progress.totalPages > 0) {
                                        append(" · ${strings.pageLabel} ${progress.lastPage + 1}/${progress.totalPages}")
                                    }
                                }
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Action icons
                            IconButton(
                                onClick = { onReadChapter(chapter) },
                                modifier = Modifier.testTag("chapter_read_${chapter.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MenuBook,
                                    contentDescription = strings.readNow,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (comic.sourceType != ComicSourceType.USER_IMPORTED) {
                                when (status) {
                                    DownloadStatus.DOWNLOADING -> {
                                        IconButton(onClick = { onPauseDownload(chapter.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Pause,
                                                contentDescription = strings.pause,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    DownloadStatus.PAUSED -> {
                                        IconButton(onClick = { if (dl != null) onResumeDownload(dl) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = strings.resume,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    DownloadStatus.FAILED -> {
                                        IconButton(onClick = { onDownloadChapter(chapter, selectedFormat) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = strings.retry,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    DownloadStatus.COMPLETED -> {
                                        IconButton(onClick = { onDeleteDownload(chapter.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = strings.delete,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                    else -> {
                                        IconButton(
                                            onClick = { onDownloadChapter(chapter, selectedFormat) },
                                            modifier = Modifier.testTag("chapter_download_${chapter.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Download,
                                                contentDescription = strings.download,
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (dl != null && (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED)) {
                            val ratio = if (dl.totalBytes > 0L) {
                                (dl.bytesDownloaded.toFloat() / dl.totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Text(
                                text = when (status) {
                                    DownloadStatus.DOWNLOADING -> "${strings.downloading} ${(ratio * 100).toInt()}%"
                                    DownloadStatus.PAUSED -> "${strings.paused} ${(ratio * 100).toInt()}%"
                                    else -> dl.errorMessage ?: strings.failed
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status == DownloadStatus.FAILED) {
                                    MaterialTheme.colorScheme.error
                                } else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
