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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.data.PlaylistModel
import com.example.dsa.SongRecord
import com.example.dsa.formatDurationMs
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SongRowItem
import com.example.ui.components.WaveformVisualizer
import com.example.ui.components.artworkAmbientColor
import com.example.ui.theme.CoralRose
import com.example.viewmodel.SoniqUiState

@Composable
fun HomeScreen(
    uiState: SoniqUiState,
    playerState: PlayerState,
    reduceMotion: Boolean,
    onPlaySong: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onEnqueueSong: (Int) -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToPlaylists: () -> Unit,
    onNavigateToDsaLab: () -> Unit,
    onStartPresentation: () -> Unit,
    contentPadding: PaddingValues
) {
    val currentSong = uiState.songs.firstOrNull { it.id == uiState.currentSongId } ?: uiState.songs.firstOrNull()
    val favorites = uiState.songs.filter { it.isFavorite }
    val recentlyPlayed = uiState.historyStackNodes.mapNotNull { snap ->
        uiState.songs.firstOrNull { it.id == snap.value }
    }.distinctBy { it.id }.take(8)
    val recentlyAdded = uiState.songs.sortedByDescending { it.addedAt }.take(5)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SONIQ",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Offline Player · DSA Engine",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .testTag("home_presentation_button")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onStartPresentation)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Slideshow,
                            contentDescription = "Start presentation mode",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Demo Mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Hero Now Playing Spotlight
        if (currentSong != null) {
            item {
                val ambient = artworkAmbientColor(currentSong.artworkKey)
                val progress = if (playerState.durationMs > 0L) {
                    (playerState.positionMs.toFloat() / playerState.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_hero_card")
                        .border(
                            1.dp,
                            ambient.copy(alpha = 0.35f),
                            RoundedCornerShape(24.dp)
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenNowPlaying)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ambient.copy(alpha = 0.22f),
                                        MaterialTheme.colorScheme.surfaceContainer
                                    )
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AlbumArtImage(
                                artworkKey = currentSong.artworkKey,
                                contentDescription = currentSong.title,
                                modifier = Modifier.size(84.dp),
                                cornerRadius = 16.dp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (playerState.isPlaying) "NOW PLAYING" else "READY TO PLAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ambient
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = currentSong.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${currentSong.artist} · ${currentSong.album}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onTogglePlay,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("home_hero_play_button")
                                    ) {
                                        Icon(
                                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (playerState.isPlaying) "Pause" else "Play",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(onClick = onNavigateToDsaLab)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "Inspect DSA",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        WaveformVisualizer(
                            waveform = currentSong.waveform,
                            progress = progress,
                            isPlaying = playerState.isPlaying,
                            accentColor = ambient,
                            barCount = 40,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                        )
                    }
                }
            }
        }

        // Compact Engine Telemetry Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricTile("Library", "${uiState.songs.size}", "Array", Modifier.weight(1f), onNavigateToLibrary)
                MetricTile("Playlists", "${uiState.playlists.size}", "DLL", Modifier.weight(1f), onNavigateToPlaylists)
                MetricTile("Queue", "${uiState.queueNodes.size}", "FIFO", Modifier.weight(1f), onNavigateToDsaLab)
                MetricTile("History", "${uiState.historyStackNodes.size}", "LIFO", Modifier.weight(1f), onNavigateToDsaLab)
            }
        }

        // Your Playlists Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Playlists",
                    actionLabel = "Manage",
                    onActionClick = onNavigateToPlaylists
                )
                if (uiState.playlists.isEmpty()) {
                    Text(
                        text = "No playlists yet. Create one in Playlists tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(uiState.playlists, key = { it.id }) { pl ->
                            PlaylistPosterCard(
                                playlist = pl,
                                songs = uiState.songs,
                                onClick = { onOpenPlaylist(pl.id) }
                            )
                        }
                    }
                }
            }
        }

        // Recently Played (from History Stack)
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Recently Played", actionLabel = "Stack TOP")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(recentlyPlayed, key = { "recent_${it.id}" }) { song ->
                            QuickTrackCard(
                                song = song,
                                isPlaying = song.id == uiState.currentSongId && playerState.isPlaying,
                                onClick = { onPlaySong(song.id) }
                            )
                        }
                    }
                }
            }
        }

        // Favorites shelf
        if (favorites.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(title = "Favorites")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(favorites, key = { "fav_${it.id}" }) { song ->
                            QuickTrackCard(
                                song = song,
                                isPlaying = song.id == uiState.currentSongId && playerState.isPlaying,
                                onClick = { onPlaySong(song.id) }
                            )
                        }
                    }
                }
            }
        }

        // Recently Added Tracks
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionHeader(
                    title = "Recently Added",
                    actionLabel = "All Songs",
                    onActionClick = onNavigateToLibrary
                )
                Spacer(modifier = Modifier.height(4.dp))
                recentlyAdded.forEach { song ->
                    SongRowItem(
                        song = song,
                        isCurrent = song.id == uiState.currentSongId,
                        isPlaying = playerState.isPlaying,
                        onPlay = { onPlaySong(song.id) },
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
                                        contentDescription = "Favorite ${song.title}",
                                        tint = if (song.isFavorite) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { onEnqueueSong(song.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddToQueue,
                                        contentDescription = "Enqueue ${song.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    dsaTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = dsaTag,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PlaylistPosterCard(
    playlist: PlaylistModel,
    songs: List<SongRecord>,
    onClick: () -> Unit
) {
    val totalMs = playlist.songIds.sumOf { id -> songs.firstOrNull { it.id == id }?.durationMs ?: 0L }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(158.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            AlbumArtImage(
                artworkKey = playlist.artworkKey,
                contentDescription = playlist.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp),
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${playlist.songIds.size} tracks · ${formatDurationMs(totalMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickTrackCard(
    song: SongRecord,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(118.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(modifier = Modifier.size(114.dp)) {
            AlbumArtImage(
                artworkKey = song.artworkKey,
                contentDescription = song.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 14.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play ${song.title}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
