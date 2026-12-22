package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.dsa.DsaType
import com.example.dsa.SongRecord
import com.example.dsa.SortAlgorithm
import com.example.dsa.SortField
import com.example.dsa.formatDurationMs
import com.example.ui.components.SongRowItem
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.viewmodel.SoniqUiState

@Composable
fun LibraryScreen(
    uiState: SoniqUiState,
    playerState: PlayerState,
    onPlaySong: (Int) -> Unit,
    onEnqueueSong: (Int) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onAddSongToPlaylist: (Long, Int) -> Unit,
    onDeleteSong: (Int) -> Unit,
    onQueryChange: (String) -> Unit,
    onGenreChange: (String) -> Unit,
    onArtistChange: (String) -> Unit,
    onAlbumChange: (String) -> Unit,
    onRunSort: (SortField, SortAlgorithm, Boolean) -> Unit,
    onBstSearch: (String) -> Unit,
    onAddManualSong: (String, String, String, String) -> Unit,
    onImportAudioUris: (List<Uri>) -> Unit,
    onOpenDsaTab: (DsaType) -> Unit,
    contentPadding: PaddingValues
) {
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportAudioUris(uris)
    }

    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Int>()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var playlistPickerTargetSongIds by remember { mutableStateOf<List<Int>?>(null) }
    var filterMode by remember { mutableStateOf("Genre") }

    val genres = remember(uiState.songs) { listOf("All") + uiState.songs.map { it.genre }.distinct().sorted() }
    val artists = remember(uiState.songs) { listOf("All") + uiState.songs.map { it.artist }.distinct().sorted() }
    val albums = remember(uiState.songs) { listOf("All") + uiState.songs.map { it.album }.distinct().sorted() }

    val displayedSongs = remember(
        uiState.songs,
        uiState.sortFrames,
        uiState.libraryQuery,
        uiState.libraryGenreFilter,
        uiState.libraryArtistFilter,
        uiState.libraryAlbumFilter
    ) {
        val sortedIds = uiState.sortFrames.lastOrNull()?.arrayIds
        val ordered = if (sortedIds != null) {
            val map = uiState.songs.associateBy { it.id }
            val fromSort = sortedIds.mapNotNull { map[it] }
            val missing = uiState.songs.filter { it.id !in sortedIds }
            fromSort + missing
        } else {
            uiState.songs
        }
        ordered.filter { song ->
            val q = uiState.libraryQuery.trim()
            val matchesQ = q.isEmpty() ||
                song.title.contains(q, ignoreCase = true) ||
                song.artist.contains(q, ignoreCase = true) ||
                song.album.contains(q, ignoreCase = true) ||
                song.genre.contains(q, ignoreCase = true)
            val matchesG = uiState.libraryGenreFilter == "All" || song.genre == uiState.libraryGenreFilter
            val matchesA = uiState.libraryArtistFilter == "All" || song.artist == uiState.libraryArtistFilter
            val matchesAl = uiState.libraryAlbumFilter == "All" || song.album == uiState.libraryAlbumFilter
            matchesQ && matchesG && matchesA && matchesAl
        }
    }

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
        // Header + Import/Add Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Music Library",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.songs.size} tracks · Array + Manual Sort + BST",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = { importLauncher.launch(arrayOf("audio/*")) },
                        modifier = Modifier.testTag("import_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Import local audio files",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("add_demo_song_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add song record",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            multiSelectMode = !multiSelectMode
                            if (!multiSelectMode) selectedIds = emptySet()
                        },
                        modifier = Modifier.testTag("toggle_multiselect_button")
                    ) {
                        Icon(
                            imageVector = if (multiSelectMode) Icons.Rounded.Close else Icons.Rounded.CheckBox,
                            contentDescription = "Toggle multi-selection",
                            tint = if (multiSelectMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Multi-select batch action bar
        if (multiSelectMode && selectedIds.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row {
                            IconButton(onClick = {
                                selectedIds.forEach { onEnqueueSong(it) }
                                selectedIds = emptySet()
                                multiSelectMode = false
                            }) {
                                Icon(Icons.Rounded.AddToQueue, contentDescription = "Enqueue selected", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                playlistPickerTargetSongIds = selectedIds.toList()
                            }) {
                                Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Add selected to playlist", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = {
                                selectedIds.forEach { onDeleteSong(it) }
                                selectedIds = emptySet()
                                multiSelectMode = false
                            }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete selected", tint = CoralRose)
                            }
                        }
                    }
                }
            }
        }

        // Search Bar with live BST Exact Search trigger
        item {
            OutlinedTextField(
                value = uiState.libraryQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Search title, artist, album or run BST...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.libraryQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    onBstSearch(uiState.libraryQuery)
                                    onOpenDsaTab(DsaType.BST)
                                },
                                modifier = Modifier.testTag("library_bst_search_button")
                            ) {
                                Icon(
                                    Icons.Rounded.AccountTree,
                                    contentDescription = "Run exact BST search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }

        // Filter Dimension Selector + Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Genre", "Artist", "Album").forEach { dim ->
                        FilterChip(
                            selected = filterMode == dim,
                            onClick = { filterMode = dim },
                            label = { Text(dim) }
                        )
                    }
                }
                val (options, active, onSelect) = when (filterMode) {
                    "Artist" -> Triple(artists, uiState.libraryArtistFilter, onArtistChange)
                    "Album" -> Triple(albums, uiState.libraryAlbumFilter, onAlbumChange)
                    else -> Triple(genres, uiState.libraryGenreFilter, onGenreChange)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { opt ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active == opt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(opt) }
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active == opt) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Manual C-Algorithm Sorting Panel
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sort Engine (manual algorithm)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${uiState.lastSortComparisons} comps · ${uiState.lastSortMoves} moves",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SortField.entries.forEach { field ->
                            FilterChip(
                                selected = uiState.sortField == field,
                                onClick = { onRunSort(field, uiState.sortAlgorithm, uiState.sortAscending) },
                                label = { Text(field.label) }
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { onRunSort(uiState.sortField, uiState.sortAlgorithm, !uiState.sortAscending) }
                        ) {
                            Icon(
                                imageVector = if (uiState.sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                contentDescription = "Toggle sort direction",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SortAlgorithm.entries.forEach { algo ->
                            val isSelected = uiState.sortAlgorithm == algo
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onRunSort(uiState.sortField, algo, uiState.sortAscending) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                    Text(
                                        text = algo.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = algo.timeComplexity,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Empty State or Song Rows
        if (displayedSongs.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "No matching tracks found",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Clear filters or import local audio files offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(displayedSongs, key = { it.id }) { song ->
                val isSelected = song.id in selectedIds
                var menuOpen by remember { mutableStateOf(false) }
                SongRowItem(
                    song = song,
                    isCurrent = song.id == uiState.currentSongId,
                    isPlaying = playerState.isPlaying,
                    selected = isSelected,
                    leadingBadge = "#${song.id}",
                    onPlay = {
                        if (multiSelectMode) {
                            selectedIds = if (isSelected) selectedIds - song.id else selectedIds + song.id
                        } else {
                            onPlaySong(song.id)
                        }
                    },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatDurationMs(song.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { onToggleFavorite(song.id) }) {
                                Icon(
                                    imageVector = if (song.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Toggle favorite",
                                    tint = if (song.isFavorite) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box {
                                IconButton(onClick = { menuOpen = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "More actions for ${song.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuOpen,
                                    onDismissRequest = { menuOpen = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Add to Queue (FIFO)") },
                                        leadingIcon = { Icon(Icons.Rounded.AddToQueue, null) },
                                        onClick = {
                                            menuOpen = false
                                            onEnqueueSong(song.id)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Add to Playlist (DLL)") },
                                        leadingIcon = { Icon(Icons.Rounded.PlaylistAdd, null) },
                                        onClick = {
                                            menuOpen = false
                                            playlistPickerTargetSongIds = listOf(song.id)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Search in BST") },
                                        leadingIcon = { Icon(Icons.Rounded.AccountTree, null) },
                                        onClick = {
                                            menuOpen = false
                                            onBstSearch(song.title)
                                            onOpenDsaTab(DsaType.BST)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete Song") },
                                        leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = CoralRose) },
                                        onClick = {
                                            menuOpen = false
                                            onDeleteSong(song.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    // Add Demo Song Dialog (great for testing duplicate BST titles!)
    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var artist by remember { mutableStateOf("") }
        var album by remember { mutableStateOf("") }
        var genre by remember { mutableStateOf("Electronic") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Track Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Tip: Try adding a duplicate title like 'Aurora' to test BST duplicate handling.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true)
                    OutlinedTextField(value = album, onValueChange = { album = it }, label = { Text("Album") }, singleLine = true)
                    OutlinedTextField(value = genre, onValueChange = { genre = it }, label = { Text("Genre") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddManualSong(title, artist, album, genre)
                            showAddDialog = false
                        }
                    }
                ) { Text("Insert") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Playlist Picker Dialog
    playlistPickerTargetSongIds?.let { targetIds ->
        AlertDialog(
            onDismissRequest = { playlistPickerTargetSongIds = null },
            title = { Text("Add ${targetIds.size} song(s) to Playlist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (uiState.playlists.isEmpty()) {
                        Text("Create a playlist first in the Playlists tab.")
                    } else {
                        uiState.playlists.forEach { pl ->
                            OutlinedButton(
                                onClick = {
                                    targetIds.forEach { sid -> onAddSongToPlaylist(pl.id, sid) }
                                    playlistPickerTargetSongIds = null
                                    selectedIds = emptySet()
                                    multiSelectMode = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${pl.name} (${pl.songIds.size})")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { playlistPickerTargetSongIds = null }) { Text("Close") }
            }
        )
    }
}
