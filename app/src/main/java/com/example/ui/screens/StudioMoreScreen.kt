package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.data.AccentPreset
import com.example.data.AppSettings
import com.example.dsa.formatDurationMs
import com.example.ui.components.SongRowItem
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.viewmodel.SoniqUiState

enum class StudioSection(val label: String) {
    QUEUE("Queue"),
    HISTORY("History"),
    FAVORITES("Favorites"),
    SETTINGS("Settings")
}

@Composable
fun StudioMoreScreen(
    uiState: SoniqUiState,
    playerState: PlayerState,
    settings: AppSettings,
    onPlaySong: (Int) -> Unit,
    onDequeueAndPlay: () -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onPopHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onToggleDarkTheme: () -> Unit,
    onSelectAccent: (AccentPreset) -> Unit,
    onAnimSpeedChange: (Float) -> Unit,
    onToggleReduceMotion: () -> Unit,
    onToggleAutoPlayNext: () -> Unit,
    onExportJson: () -> Unit,
    onDismissExport: () -> Unit,
    onImportJson: (String) -> Unit,
    onResetDemo: () -> Unit,
    onStartPresentation: () -> Unit,
    contentPadding: PaddingValues
) {
    var activeSection by remember { mutableStateOf(StudioSection.QUEUE) }
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Studio & Controls",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioSection.entries.forEach { sec ->
                    FilterChip(
                        selected = activeSection == sec,
                        onClick = { activeSection = sec },
                        label = { Text(sec.label) }
                    )
                }
            }
        }

        when (activeSection) {
            StudioSection.QUEUE -> {
                item {
                    val current = uiState.songs.firstOrNull { it.id == uiState.currentSongId }
                    if (current != null) {
                        Text("Currently Playing", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        SongRowItem(
                            song = current,
                            isCurrent = true,
                            isPlaying = playerState.isPlaying,
                            leadingBadge = "NOW",
                            onPlay = { onPlaySong(current.id) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upcoming FIFO Queue (${uiState.queueNodes.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row {
                            OutlinedButton(onClick = onDequeueAndPlay) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Play Next")
                            }
                            IconButton(onClick = onClearQueue) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear queue", tint = CoralRose)
                            }
                        }
                    }
                }
                if (uiState.queueNodes.isEmpty()) {
                    item {
                        Text(
                            "Queue is empty (FRONT = REAR = NULL). Add songs from Library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    itemsIndexed(uiState.queueNodes, key = { idx, q -> "${q.address}_$idx" }) { idx, node ->
                        val song = uiState.songs.firstOrNull { it.id == node.songId } ?: return@itemsIndexed
                        val badge = when {
                            node.isFront && node.isRear -> "F/R"
                            node.isFront -> "FRNT"
                            node.isRear -> "REAR"
                            else -> "#${idx + 1}"
                        }
                        SongRowItem(
                            song = song,
                            isCurrent = false,
                            isPlaying = false,
                            leadingBadge = badge,
                            onPlay = { onPlaySong(song.id) },
                            trailingContent = {
                                Row {
                                    IconButton(
                                        onClick = { if (idx > 0) onMoveQueueItem(idx, idx - 1) },
                                        enabled = idx > 0
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { if (idx < uiState.queueNodes.lastIndex) onMoveQueueItem(idx, idx + 1) },
                                        enabled = idx < uiState.queueNodes.lastIndex
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onRemoveQueueItem(idx) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove from queue", tint = CoralRose, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        )
                    }
                }
            }

            StudioSection.HISTORY -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Playback History (LIFO)", style = MaterialTheme.typography.titleLarge)
                            Text("Most recently played track is always at TOP", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row {
                            OutlinedButton(onClick = onPopHistory) { Text("Pop & Play") }
                            IconButton(onClick = onClearHistory) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear history", tint = CoralRose)
                            }
                        }
                    }
                }
                if (uiState.historyStackNodes.isEmpty()) {
                    item {
                        Text(
                            "History stack is empty (TOP = NULL).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    itemsIndexed(uiState.historyStackNodes, key = { idx, s -> "${s.address}_$idx" }) { _, node ->
                        val song = uiState.songs.firstOrNull { it.id == node.value } ?: return@itemsIndexed
                        SongRowItem(
                            song = song,
                            isCurrent = node.isTop,
                            isPlaying = false,
                            leadingBadge = if (node.isTop) "TOP" else "-${node.depthFromTop}",
                            onPlay = { onPlaySong(song.id) },
                            trailingContent = {
                                Text(
                                    text = formatDurationMs(song.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (node.isTop) AmberGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }
            }

            StudioSection.FAVORITES -> {
                val favs = uiState.songs.filter { it.isFavorite }
                item {
                    Text("Favorite Tracks (${favs.size})", style = MaterialTheme.typography.titleLarge)
                }
                if (favs.isEmpty()) {
                    item {
                        Text(
                            "No favorites marked yet. Tap the heart icon on any track.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                } else {
                    itemsIndexed(favs, key = { _, s -> "fav_${s.id}" }) { _, song ->
                        SongRowItem(
                            song = song,
                            isCurrent = song.id == uiState.currentSongId,
                            isPlaying = playerState.isPlaying,
                            onPlay = { onPlaySong(song.id) },
                            trailingContent = {
                                IconButton(onClick = { onToggleFavorite(song.id) }) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = "Unfavorite", tint = CoralRose)
                                }
                            }
                        )
                    }
                }
            }

            StudioSection.SETTINGS -> {
                item {
                    SettingsCard("Appearance") {
                        SettingSwitchRow("Dark Theme", "Obsidian audiophile dark studio palette", settings.darkTheme, onToggleDarkTheme)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = settings.accentPreset == preset
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectAccent(preset) }
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.hex))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(preset.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                item {
                    SettingsCard("Audio & Visualizer Motion") {
                        SettingSwitchRow("Auto-Play Next Track", "Follow FIFO queue then DLL playlist", settings.autoPlayNext, onToggleAutoPlayNext)
                        SettingSwitchRow("Reduce Motion", "Minimize waveform & node animations", settings.reduceMotion, onToggleReduceMotion)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Animation Speed: ${"%.1f".format(settings.animationSpeed)}x", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = settings.animationSpeed,
                            onValueChange = onAnimSpeedChange,
                            valueRange = 0.4f..2.0f
                        )
                    }
                }
                item {
                    SettingsCard("Presentation & Data") {
                        Button(
                            onClick = onStartPresentation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_presentation_button")
                        ) {
                            Icon(Icons.Rounded.Slideshow, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch 10-Step Presentation Mode")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Export")
                            }
                            OutlinedButton(onClick = { showImportDialog = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Import")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(onClick = onResetDemo, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = CoralRose, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Demo Data", color = CoralRose)
                        }
                    }
                }
            }
        }
    }

    uiState.exportedJsonPreview?.let { json ->
        AlertDialog(
            onDismissRequest = onDismissExport,
            title = { Text("Playlist Backup JSON") },
            text = {
                Box(
                    modifier = Modifier
                        .height(260.dp)
                        .verticalScroll(rememberScrollState())
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = json,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            },
            confirmButton = {
                Button(onClick = onDismissExport) { Text("Done") }
            }
        )
    }

    if (showImportDialog) {
        var rawJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Playlist JSON") },
            text = {
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Paste SONIQ JSON backup") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (rawJson.isNotBlank()) onImportJson(rawJson)
                    showImportDialog = false
                }) { Text("Import") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = { onCheckedChange() })
    }
}
