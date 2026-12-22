package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val durationMs: Long,
    val artworkKey: String,
    val audioUri: String,
    val isFavorite: Boolean = false,
    val isDemo: Boolean = true,
    val addedAt: Long = System.currentTimeMillis(),
    val waveformCsv: String = ""
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val artworkKey: String = "midnight_nodes",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_entries",
    primaryKeys = ["playlistId", "position"]
)
data class PlaylistEntryEntity(
    val playlistId: Long,
    val position: Int,
    val songId: Int
)

@Entity(tableName = "queue_entries")
data class QueueEntryEntity(
    @PrimaryKey val position: Int,
    val songId: Int
)

@Entity(tableName = "history_entries")
data class HistoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songId: Int,
    val playedAt: Long = System.currentTimeMillis()
)
