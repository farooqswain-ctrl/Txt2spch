package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.Mp3Encoder
import com.example.data.PlaybackSnapshot
import com.example.data.local.AudioClipEntity
import com.example.export.AudioExportManager
import com.example.ui.components.MiniWaveformIndicator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    clips: List<AudioClipEntity>,
    playback: PlaybackSnapshot,
    searchQuery: String,
    languageFilter: String?,
    onSearchQueryChange: (String) -> Unit,
    onLanguageFilterChange: (String?) -> Unit,
    onTogglePlay: (AudioClipEntity) -> Unit,
    onDownload: (AudioClipEntity) -> Unit,
    onShare: (AudioClipEntity) -> Unit,
    onOpenInStudio: (AudioClipEntity) -> Unit,
    onDelete: (AudioClipEntity) -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var clipPendingDelete by remember { mutableStateOf<AudioClipEntity?>(null) }

    val availableLanguages = remember(clips) {
        clips.map { it.targetLanguage }.distinct().sorted()
    }

    val filteredClips = remember(clips, searchQuery, languageFilter) {
        val q = searchQuery.trim()
        clips.filter { clip ->
            val matchesLang = languageFilter == null || clip.targetLanguage == languageFilter
            val matchesQuery = q.isEmpty() ||
                clip.title.contains(q, ignoreCase = true) ||
                clip.spokenText.contains(q, ignoreCase = true) ||
                clip.sourceText.contains(q, ignoreCase = true) ||
                clip.targetLanguage.contains(q, ignoreCase = true)
            matchesLang && matchesQuery
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Audio Library",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${clips.size} saved MP3 ${if (clips.size == 1) "clip" else "clips"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (clips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search scripts, titles, or languages…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input"),
                )

                if (availableLanguages.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = languageFilter == null,
                            onClick = { onLanguageFilterChange(null) },
                            label = { Text("All") },
                        )
                        availableLanguages.forEach { lang ->
                            FilterChip(
                                selected = languageFilter == lang,
                                onClick = {
                                    onLanguageFilterChange(if (languageFilter == lang) null else lang)
                                },
                                label = { Text(lang) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filteredClips.isEmpty()) {
                EmptyLibraryState(
                    isSearchEmpty = clips.isNotEmpty(),
                    onGoToStudio = onGoToStudio,
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filteredClips, key = { it.id }) { clip ->
                        val isThisActive = playback.activeClipId == clip.id
                        val progress = if (isThisActive && playback.durationMs > 0) {
                            playback.positionMs.toFloat() / playback.durationMs.toFloat()
                        } else {
                            0f
                        }
                        LibraryClipCard(
                            clip = clip,
                            isPlaying = isThisActive && playback.isPlaying,
                            isActive = isThisActive,
                            progress = progress,
                            onTogglePlay = { onTogglePlay(clip) },
                            onDownload = { onDownload(clip) },
                            onShare = { onShare(clip) },
                            onOpenInStudio = { onOpenInStudio(clip) },
                            onDeleteClick = { clipPendingDelete = clip },
                        )
                    }
                }
            }
        }
    }

    clipPendingDelete?.let { pending ->
        AlertDialog(
            onDismissRequest = { clipPendingDelete = null },
            title = { Text("Delete MP3 clip?") },
            text = {
                Text("This removes \"${pending.title}\" and its local app MP3 copy. Copies already downloaded to Music or Downloads stay untouched.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(pending)
                        clipPendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { clipPendingDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun LibraryClipCard(
    clip: AudioClipEntity,
    isPlaying: Boolean,
    isActive: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenInStudio: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    val waveform = remember(clip.fileName) {
        Mp3Encoder.fallbackWaveformForSeed(clip.fileName, barCount = 24)
    }
    val dateLabel = remember(clip.createdAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(clip.createdAt))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_clip_${clip.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onTogglePlay,
                    shape = CircleShape,
                    color = if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("library_play_${clip.id}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause ${clip.title}" else "Play ${clip.title}",
                            tint = if (isActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = clip.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${clip.targetLanguage} • ${clip.voiceName} • $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (clip.savedToDevicePath != null) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Saved to device",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = clip.spokenText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiniWaveformIndicator(
                    amplitudes = waveform,
                    progress = progress,
                    isActive = isActive,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${AudioExportManager.formatDuration(clip.durationMs)} • ${AudioExportManager.formatFileSize(clip.fileSizeBytes)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("library_download_${clip.id}"),
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Download MP3",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("library_share_${clip.id}"),
                    ) {
                        Icon(
                            Icons.Rounded.Share,
                            contentDescription = "Share MP3",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onOpenInStudio,
                        modifier = Modifier.testTag("library_edit_${clip.id}"),
                    ) {
                        Icon(
                            Icons.Rounded.EditNote,
                            contentDescription = "Open in Studio",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("library_delete_${clip.id}"),
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete clip",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    isSearchEmpty: Boolean,
    onGoToStudio: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(72.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (isSearchEmpty) "No matching clips" else "No MP3 clips yet",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isSearchEmpty) {
                "Try a different search term or clear the language filter."
            } else {
                "Generate your first voice clip in Studio to play back, download to Music or Downloads, or share straight to WhatsApp, Telegram, and more."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!isSearchEmpty) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onGoToStudio,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_library_go_studio"),
            ) {
                Text("Open Studio")
            }
        }
    }
}
