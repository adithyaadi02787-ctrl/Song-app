package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.data.PlaylistModel
import com.example.dsa.formatDurationMs
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.SongRowItem
import com.example.ui.theme.CoralRose
import com.example.viewmodel.SoniqUiState

private val artworkOptions = listOf(
    "midnight_nodes" to "Cyan Wave",
    "amber_pulse" to "Amber Gold",
    "emerald_echo" to "Emerald Lake",
    "crimson_drift" to "Prism Rose"
)

@Composable
fun PlaylistsScreen(
    uiState: SoniqUiState,
    playerState: PlayerState,
    onSelectPlaylistDetail: (Long?) -> Unit,
    onCreatePlaylist: (String, String, String) -> Unit,
    onRenamePlaylist: (Long, String, String, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onPlaySongInPlaylist: (Int, Long) -> Unit,
    onPlayAll: (Long) -> Unit,
    onAddSongToPlaylist: (Long, Int, Boolean, Int?) -> Unit,
    onRemoveSongFromActive: (Int) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onReverseActive: () -> Unit,
    onUndo: () -> Unit,
    contentPadding: PaddingValues
) {
    val detailPlaylist = uiState.playlists.firstOrNull { it.id == uiState.selectedPlaylistDetailId }

    if (detailPlaylist != null) {
        BackHandler { onSelectPlaylistDetail(null) }
        PlaylistDetailView(
            playlist = detailPlaylist,
            uiState = uiState,
            playerState = playerState,
            onBack = { onSelectPlaylistDetail(null) },
            onRename = onRenamePlaylist,
            onDeletePlaylist = {
                onDeletePlaylist(detailPlaylist.id)
                onSelectPlaylistDetail(null)
            },
            onPlayAll = { onPlayAll(detailPlaylist.id) },
            onPlaySong = { sid -> onPlaySongInPlaylist(sid, detailPlaylist.id) },
            onAddSong = { sid, atBegin, pos -> onAddSongToPlaylist(detailPlaylist.id, sid, atBegin, pos) },
            onRemoveSong = onRemoveSongFromActive,
            onMoveSong = onMoveSong,
            onReverse = onReverseActive,
            onUndo = onUndo,
            contentPadding = contentPadding
        )
        return
    }

    var showCreateDialog by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Playlists",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Powered by Doubly Linked List (HEAD ⇄ TAIL)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New")
                }
            }
        }

        if (uiState.playlists.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("No playlists created", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap New to allocate an empty Doubly Linked List playlist.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(uiState.playlists, key = { _, p -> p.id }) { _, pl ->
                val totalDuration = pl.songIds.sumOf { id ->
                    uiState.songs.firstOrNull { it.id == id }?.durationMs ?: 0L
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (pl.id == uiState.activePlaylistId) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                            RoundedCornerShape(18.dp)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectPlaylistDetail(pl.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArtImage(
                            artworkKey = pl.artworkKey,
                            contentDescription = pl.name,
                            modifier = Modifier.size(64.dp),
                            cornerRadius = 12.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pl.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = pl.description.ifBlank { "Doubly linked playlist" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${pl.songIds.size} nodes · ${formatDurationMs(totalDuration)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onPlayAll(pl.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play ${pl.name}",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "Create Playlist",
            initialName = "",
            initialDescription = "",
            initialArtwork = "midnight_nodes",
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc, art ->
                onCreatePlaylist(name, desc, art)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistModel,
    uiState: SoniqUiState,
    playerState: PlayerState,
    onBack: () -> Unit,
    onRename: (Long, String, String, String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onPlayAll: () -> Unit,
    onPlaySong: (Int) -> Unit,
    onAddSong: (Int, Boolean, Int?) -> Unit,
    onRemoveSong: (Int) -> Unit,
    onMoveSong: (Int, Int) -> Unit,
    onReverse: () -> Unit,
    onUndo: () -> Unit,
    contentPadding: PaddingValues
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddSongDialog by remember { mutableStateOf(false) }
    val songMap = remember(uiState.songs) { uiState.songs.associateBy { it.id } }
    val totalMs = playlist.songIds.sumOf { songMap[it]?.durationMs ?: 0L }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("playlist_detail_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to playlists")
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onUndo, modifier = Modifier.testTag("playlist_undo_button")) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo last playlist edit",
                        tint = if (uiState.undoStackNodes.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit playlist")
                }
                IconButton(onClick = onDeletePlaylist) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = CoralRose)
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AlbumArtImage(
                    artworkKey = playlist.artworkKey,
                    contentDescription = playlist.name,
                    modifier = Modifier.size(92.dp),
                    cornerRadius = 18.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = playlist.description.ifBlank { "Doubly Linked List playlist" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${playlist.songIds.size} nodes · ${formatDurationMs(totalMs)} · Undo: ${uiState.undoStackNodes.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPlayAll,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_play_all")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Play All")
                }
                OutlinedButton(
                    onClick = onReverse,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("playlist_reverse_button")
                ) {
                    Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reverse")
                }
                OutlinedButton(
                    onClick = { showAddSongDialog = true },
                    modifier = Modifier.testTag("playlist_add_song_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Insert song", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (playlist.songIds.isEmpty()) {
            item {
                Text(
                    text = "HEAD → NULL. Tap + to insert songs at HEAD, TAIL, or any position.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            itemsIndexed(playlist.songIds, key = { idx, sid -> "${sid}_$idx" }) { idx, songId ->
                val song = songMap[songId] ?: return@itemsIndexed
                val isHead = idx == 0
                val isTail = idx == playlist.songIds.lastIndex
                val ptrLabel = when {
                    isHead && isTail -> "H/T"
                    isHead -> "HEAD"
                    isTail -> "TAIL"
                    else -> "$idx"
                }
                SongRowItem(
                    song = song,
                    isCurrent = song.id == uiState.currentSongId,
                    isPlaying = playerState.isPlaying,
                    leadingBadge = ptrLabel,
                    onPlay = { onPlaySong(song.id) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (idx > 0) onMoveSong(idx, idx - 1) },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { if (idx < playlist.songIds.lastIndex) onMoveSong(idx, idx + 1) },
                                enabled = idx < playlist.songIds.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onRemoveSong(song.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove from playlist", tint = CoralRose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                )
            }
        }
    }

    if (showEditDialog) {
        PlaylistEditorDialog(
            title = "Edit Playlist",
            initialName = playlist.name,
            initialDescription = playlist.description,
            initialArtwork = playlist.artworkKey,
            onDismiss = { showEditDialog = false },
            onSave = { name, desc, art ->
                onRename(playlist.id, name, desc, art)
                showEditDialog = false
            }
        )
    }

    if (showAddSongDialog) {
        var insertAtBegin by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showAddSongDialog = false },
            title = { Text("Insert Node into DLL") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (!insertAtBegin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { insertAtBegin = false }
                        ) {
                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "At TAIL",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (!insertAtBegin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (insertAtBegin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { insertAtBegin = true }
                        ) {
                            Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    "At HEAD",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (insertAtBegin) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    uiState.songs.forEach { song ->
                        OutlinedButton(
                            onClick = {
                                onAddSong(song.id, insertAtBegin, null)
                                showAddSongDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${song.title} · ${song.artist}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddSongDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PlaylistEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialArtwork: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var artwork by remember { mutableStateOf(initialArtwork) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true
                )
                Text("Cover Artwork", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    artworkOptions.forEach { (key, _) ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (artwork == key) 2.5.dp else 1.dp,
                                    color = if (artwork == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { artwork = key }
                        ) {
                            AlbumArtImage(
                                artworkKey = key,
                                contentDescription = key,
                                modifier = Modifier.fillMaxSize(),
                                cornerRadius = 10.dp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, description, artwork) },
                modifier = Modifier.testTag("playlist_save_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
