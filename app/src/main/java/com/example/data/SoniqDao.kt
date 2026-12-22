package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SoniqDao {
    @Query("SELECT * FROM songs ORDER BY id ASC")
    fun observeSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs ORDER BY id ASC")
    suspend fun getAllSongs(): List<SongEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<SongEntity>)

    @Update
    suspend fun updateSong(song: SongEntity)

    @Query("DELETE FROM songs WHERE id = :songId")
    suspend fun deleteSongById(songId: Int)

    @Query("DELETE FROM songs")
    suspend fun deleteAllSongs()

    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    suspend fun getAllPlaylists(): List<PlaylistEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylistById(playlistId: Long)

    @Query("DELETE FROM playlists")
    suspend fun deleteAllPlaylists()

    @Query("SELECT * FROM playlist_entries ORDER BY playlistId ASC, position ASC")
    fun observeAllPlaylistEntries(): Flow<List<PlaylistEntryEntity>>

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY position ASC")
    suspend fun getPlaylistEntries(playlistId: Long): List<PlaylistEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistEntries(entries: List<PlaylistEntryEntity>)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun clearPlaylistEntries(playlistId: Long)

    @Query("DELETE FROM playlist_entries WHERE songId = :songId")
    suspend fun removeSongFromAllPlaylists(songId: Int)

    @Query("DELETE FROM playlist_entries")
    suspend fun deleteAllPlaylistEntries()

    @Query("SELECT * FROM queue_entries ORDER BY position ASC")
    suspend fun getQueueEntries(): List<QueueEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQueueEntries(entries: List<QueueEntryEntity>)

    @Query("DELETE FROM queue_entries")
    suspend fun clearQueueEntries()

    @Query("SELECT * FROM history_entries ORDER BY id DESC LIMIT 60")
    suspend fun getHistoryEntries(): List<HistoryEntryEntity>

    @Insert
    suspend fun insertHistoryEntry(entry: HistoryEntryEntity)

    @Query("DELETE FROM history_entries")
    suspend fun clearHistoryEntries()
}
