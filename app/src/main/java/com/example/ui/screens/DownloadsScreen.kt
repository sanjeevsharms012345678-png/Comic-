package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DownloadedChapterEntity
import com.example.data.model.Comic
import com.example.data.model.DownloadStatus
import com.example.ui.components.formatBytes
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.UiStrings
import com.example.ui.viewmodel.ComicWorldUiState

@Composable
fun DownloadsScreen(
    uiState: ComicWorldUiState,
    strings: UiStrings,
    onImportClick: () -> Unit,
    onOpenDownload: (DownloadedChapterEntity) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (DownloadedChapterEntity) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onOpenImportedComic: (Comic) -> Unit,
    onDeleteImportedComic: (Comic) -> Unit,
    modifier: Modifier = Modifier
) {
    val downloads = uiState.downloads
    val imported = uiState.importedComics

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.myDownloadsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${strings.storageUsedLabel}: ${formatBytes(uiState.storageUsedBytes)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Button(
                    onClick = onImportClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("downloads_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.importComic)
                }
            }
        }

        if (downloads.isEmpty() && imported.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            text = strings.myDownloadsEmpty,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.myDownloadsEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.importHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        if (downloads.isNotEmpty()) {
            items(downloads, key = { it.chapterId }) { item ->
                val status = runCatching { DownloadStatus.valueOf(item.status) }
                    .getOrDefault(DownloadStatus.FAILED)
                val ratio = if (item.totalBytes > 0L) {
                    (item.bytesDownloaded.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("download_item_${item.chapterId}")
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
                                color = if (status == DownloadStatus.COMPLETED) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = item.formatExt.uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (status == DownloadStatus.COMPLETED) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.comicTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "CH ${item.chapterNumber} · ${item.chapterTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusLabel = when (status) {
                                    DownloadStatus.COMPLETED -> "${strings.downloaded} · ${formatBytes(item.bytesDownloaded)} · ${strings.pagesCount(item.pageCount)}"
                                    DownloadStatus.DOWNLOADING -> "${strings.downloading} ${(ratio * 100).toInt()}% · ${formatBytes(item.bytesDownloaded)} / ${formatBytes(item.totalBytes)}"
                                    DownloadStatus.PAUSED -> "${strings.paused} ${(ratio * 100).toInt()}% · ${formatBytes(item.bytesDownloaded)}"
                                    DownloadStatus.FAILED -> item.errorMessage ?: strings.failed
                                    else -> strings.queued
                                }
                                Text(
                                    text = "$statusLabel · ${AppLanguage.fromCode(item.languageCode).nativeName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (status) {
                                        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.secondary
                                        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            when (status) {
                                DownloadStatus.COMPLETED -> {
                                    IconButton(
                                        onClick = { onOpenDownload(item) },
                                        modifier = Modifier.testTag("download_read_${item.chapterId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MenuBook,
                                            contentDescription = strings.readOffline,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                DownloadStatus.DOWNLOADING -> {
                                    IconButton(
                                        onClick = { onPauseDownload(item.chapterId) },
                                        modifier = Modifier.testTag("download_pause_${item.chapterId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Pause,
                                            contentDescription = strings.pause,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                DownloadStatus.PAUSED -> {
                                    IconButton(
                                        onClick = { onResumeDownload(item) },
                                        modifier = Modifier.testTag("download_resume_${item.chapterId}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = strings.resume,
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                else -> {
                                    IconButton(onClick = { onResumeDownload(item) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = strings.retry,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { onDeleteDownload(item.chapterId) },
                                modifier = Modifier.testTag("download_delete_${item.chapterId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = strings.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }

                        if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.PAUSED) {
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        if (imported.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.importedBadge,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(imported, key = { it.id }) { comic ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = comic.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${comic.issueTag} · ${strings.pagesCount(comic.chapters.firstOrNull()?.pageCount ?: 1)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onOpenImportedComic(comic) }) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = strings.readOffline,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteImportedComic(comic) }) {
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

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
