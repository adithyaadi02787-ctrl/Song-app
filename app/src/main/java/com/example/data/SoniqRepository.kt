package com.example.data

import android.content.Context
import com.example.audio.DemoAudioGenerator
import com.example.dsa.SongRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class PlaylistModel(
    val id: Long,
    val name: String,
    val description: String,
    val artworkKey: String,
    val songIds: List<Int>,
    val createdAt: Long
)

class SoniqRepository(
    private val context: Context,
    private val dao: SoniqDao
) {
    val songsFlow: Flow<List<SongRecord>> = dao.observeSongs().map { list -> list.map { it.toModel() } }

    suspend fun seedDemoDataIfNeeded(forceReset: Boolean = false) {
        if (!forceReset && dao.getAllSongs().isNotEmpty()) {
            // Ensure generated wav files still exist on disk
            val generated = DemoAudioGenerator.ensureDemoAudioGenerated(context)
            val existing = dao.getAllSongs()
            existing.forEach { song ->
                if (song.isDemo) {
                    generated[song.id]?.let { (path, wave) ->
                        if (song.audioUri != path || song.waveformCsv.isBlank()) {
                            dao.updateSong(song.copy(audioUri = path, waveformCsv = wave.toCsv()))
                        }
                    }
                }
            }
            return
        }

        if (forceReset) {
            dao.clearQueueEntries()
            dao.clearHistoryEntries()
            dao.deleteAllPlaylistEntries()
            dao.deleteAllPlaylists()
            dao.deleteAllSongs()
        }

        val generated = DemoAudioGenerator.ensureDemoAudioGenerated(context)
        val now = System.currentTimeMillis()
        val demoEntities = DemoAudioGenerator.defaultSpecs.mapIndexed { idx, spec ->
            val (path, wave) = generated[spec.id] ?: ("" to DemoAudioGenerator.syntheticWaveform(spec.id))
            SongEntity(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                genre = spec.genre,
                durationMs = spec.durationSec * 1000L,
                artworkKey = spec.artworkKey,
                audioUri = path,
                isFavorite = spec.isFavorite,
                isDemo = true,
                addedAt = now - ((8 - idx) * 60_000L),
                waveformCsv = wave.toCsv()
            )
        }
        dao.insertSongs(demoEntities)

        val focusId = dao.insertPlaylist(
            PlaylistEntity(
                name = "Late Night Coding",
                description = "Doubly linked focus flow with smooth synth & ambient textures.",
                artworkKey = "midnight_nodes",
                createdAt = now - 120_000L
            )
        )
        val labDemoId = dao.insertPlaylist(
            PlaylistEntity(
                name = "DSA Showcase",
                description = "Curated set including duplicate 'Aurora' titles for BST demos.",
                artworkKey = "emerald_echo",
                createdAt = now - 60_000L
            )
        )
        val warmId = dao.insertPlaylist(
            PlaylistEntity(
                name = "Warm Analog",
                description = "Golden ambient & lo-fi selections.",
                artworkKey = "amber_pulse",
                createdAt = now - 30_000L
            )
        )

        dao.insertPlaylistEntries(
            listOf(1, 2, 4, 5, 7).mapIndexed { i, songId -> PlaylistEntryEntity(focusId, i, songId) }
        )
        dao.insertPlaylistEntries(
            listOf(3, 1, 7, 8, 6, 4).mapIndexed { i, songId -> PlaylistEntryEntity(labDemoId, i, songId) }
        )
        dao.insertPlaylistEntries(
            listOf(2, 6, 4).mapIndexed { i, songId -> PlaylistEntryEntity(warmId, i, songId) }
        )
        dao.insertQueueEntries(listOf(QueueEntryEntity(0, 2), QueueEntryEntity(1, 4), QueueEntryEntity(2, 3)))
        dao.insertHistoryEntry(HistoryEntryEntity(songId = 7, playedAt = now - 90_000L))
        dao.insertHistoryEntry(HistoryEntryEntity(songId = 4, playedAt = now - 45_000L))
    }

    suspend fun getAllSongs(): List<SongRecord> = dao.getAllSongs().map { it.toModel() }

    suspend fun getAllPlaylists(): List<PlaylistModel> {
        val playlists = dao.getAllPlaylists()
        return playlists.map { pl ->
            val entries = dao.getPlaylistEntries(pl.id)
            PlaylistModel(
                id = pl.id,
                name = pl.name,
                description = pl.description,
                artworkKey = pl.artworkKey,
                songIds = entries.map { it.songId },
                createdAt = pl.createdAt
            )
        }
    }

    suspend fun getQueueIds(): List<Int> = dao.getQueueEntries().map { it.songId }

    suspend fun saveQueueIds(ids: List<Int>) {
        dao.clearQueueEntries()
        if (ids.isNotEmpty()) {
            dao.insertQueueEntries(ids.mapIndexed { idx, songId -> QueueEntryEntity(idx, songId) })
        }
    }

    suspend fun getHistoryIdsTopFirst(): List<Int> = dao.getHistoryEntries().map { it.songId }

    suspend fun pushHistoryRecord(songId: Int) {
        dao.insertHistoryEntry(HistoryEntryEntity(songId = songId))
    }

    suspend fun clearHistoryRecords() {
        dao.clearHistoryEntries()
    }

    suspend fun addSong(song: SongRecord): SongRecord {
        val insertedId = dao.insertSong(
            SongEntity(
                title = song.title,
                artist = song.artist,
                album = song.album,
                genre = song.genre,
                durationMs = song.durationMs,
                artworkKey = song.artworkKey,
                audioUri = song.audioUri,
                isFavorite = song.isFavorite,
                isDemo = song.isDemo,
                addedAt = song.addedAt,
                waveformCsv = song.waveform.toCsv()
            )
        ).toInt()
        return song.copy(id = insertedId)
    }

    suspend fun updateSong(song: SongRecord) {
        dao.updateSong(
            SongEntity(
                id = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                genre = song.genre,
                durationMs = song.durationMs,
                artworkKey = song.artworkKey,
                audioUri = song.audioUri,
                isFavorite = song.isFavorite,
                isDemo = song.isDemo,
                addedAt = song.addedAt,
                waveformCsv = song.waveform.toCsv()
            )
        )
    }

    suspend fun deleteSong(songId: Int) {
        dao.removeSongFromAllPlaylists(songId)
        dao.deleteSongById(songId)
    }

    suspend fun createPlaylist(name: String, description: String, artworkKey: String): PlaylistModel {
        val now = System.currentTimeMillis()
        val id = dao.insertPlaylist(
            PlaylistEntity(name = name, description = description, artworkKey = artworkKey, createdAt = now)
        )
        return PlaylistModel(id, name, description, artworkKey, emptyList(), now)
    }

    suspend fun updatePlaylistMeta(id: Long, name: String, description: String, artworkKey: String) {
        val existing = dao.getAllPlaylists().firstOrNull { it.id == id } ?: return
        dao.updatePlaylist(existing.copy(name = name, description = description, artworkKey = artworkKey))
    }

    suspend fun deletePlaylist(id: Long) {
        dao.clearPlaylistEntries(id)
        dao.deletePlaylistById(id)
    }

    suspend fun savePlaylistSongIds(playlistId: Long, songIds: List<Int>) {
        dao.clearPlaylistEntries(playlistId)
        if (songIds.isNotEmpty()) {
            dao.insertPlaylistEntries(
                songIds.mapIndexed { idx, songId -> PlaylistEntryEntity(playlistId, idx, songId) }
            )
        }
    }

    suspend fun exportPlaylistsJson(): String {
        val songs = getAllSongs()
        val playlists = getAllPlaylists()
        val root = JSONObject()
        root.put("app", "SONIQ")
        root.put("version", 1)
        val songArr = JSONArray()
        songs.forEach { s ->
            songArr.put(JSONObject().apply {
                put("id", s.id)
                put("title", s.title)
                put("artist", s.artist)
                put("album", s.album)
                put("genre", s.genre)
                put("durationMs", s.durationMs)
                put("isFavorite", s.isFavorite)
                put("artworkKey", s.artworkKey)
            })
        }
        root.put("songs", songArr)
        val plArr = JSONArray()
        playlists.forEach { pl ->
            plArr.put(JSONObject().apply {
                put("name", pl.name)
                put("description", pl.description)
                put("artworkKey", pl.artworkKey)
                put("songIds", JSONArray(pl.songIds))
            })
        }
        root.put("playlists", plArr)
        return root.toString(2)
    }

    suspend fun importPlaylistsJson(rawJson: String): Int {
        val root = JSONObject(rawJson)
        val plArr = root.optJSONArray("playlists") ?: return 0
        val validSongIds = dao.getAllSongs().map { it.id }.toSet()
        var imported = 0
        for (i in 0 until plArr.length()) {
            val obj = plArr.optJSONObject(i) ?: continue
            val name = obj.optString("name").trim()
            if (name.isEmpty()) continue
            val desc = obj.optString("description", "Imported playlist")
            val art = obj.optString("artworkKey", "midnight_nodes")
            val pl = createPlaylist(name, desc, art)
            val idArr = obj.optJSONArray("songIds")
            val ids = mutableListOf<Int>()
            if (idArr != null) {
                for (j in 0 until idArr.length()) {
                    val sid = idArr.optInt(j, -1)
                    if (sid in validSongIds) ids.add(sid)
                }
            }
            savePlaylistSongIds(pl.id, ids)
            imported++
        }
        return imported
    }

    private fun SongEntity.toModel(): SongRecord = SongRecord(
        id = id,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        durationMs = durationMs,
        artworkKey = artworkKey,
        audioUri = audioUri,
        isFavorite = isFavorite,
        isDemo = isDemo,
        addedAt = addedAt,
        waveform = waveformCsv.toFloatList().ifEmpty { DemoAudioGenerator.syntheticWaveform(id) }
    )

    private fun List<Float>.toCsv(): String = joinToString(",") { "%.3f".format(it) }

    private fun String.toFloatList(): List<Float> =
        if (isBlank()) emptyList() else split(",").mapNotNull { it.trim().toFloatOrNull() }
}
