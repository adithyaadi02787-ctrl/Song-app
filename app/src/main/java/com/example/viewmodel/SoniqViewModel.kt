package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlayerManager
import com.example.audio.DemoAudioGenerator
import com.example.audio.PlayerState
import com.example.data.AccentPreset
import com.example.data.AppSettings
import com.example.data.PlaylistModel
import com.example.data.SettingsStore
import com.example.data.SoniqDatabase
import com.example.data.SoniqRepository
import com.example.dsa.BstNodeSnapshot
import com.example.dsa.BstSearchResult
import com.example.dsa.BstTraversalType
import com.example.dsa.CReferenceSnippets
import com.example.dsa.DllNodeSnapshot
import com.example.dsa.DoublyLinkedListPlaylist
import com.example.dsa.DsaType
import com.example.dsa.LibraryArrayEngine
import com.example.dsa.LinkedFifoQueue
import com.example.dsa.LinkedLifoStack
import com.example.dsa.OperationTrace
import com.example.dsa.QueueNodeSnapshot
import com.example.dsa.RepeatMode
import com.example.dsa.SongBinarySearchTree
import com.example.dsa.SongRecord
import com.example.dsa.SortAlgorithm
import com.example.dsa.SortField
import com.example.dsa.SortFrame
import com.example.dsa.StackNodeSnapshot
import com.example.dsa.UndoAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    PLAYLISTS("Playlists"),
    DSA_LAB("DSA Lab"),
    STUDIO("More")
}

data class PresentationStepInfo(
    val stepNumber: Int,
    val title: String,
    val subtitle: String,
    val explanation: String,
    val dsaType: DsaType,
    val actionButtonLabel: String
)

data class SoniqUiState(
    val isLoading: Boolean = true,
    val songs: List<SongRecord> = emptyList(),
    val playlists: List<PlaylistModel> = emptyList(),
    val activePlaylistId: Long? = null,
    val selectedPlaylistDetailId: Long? = null,
    val currentSongId: Int? = null,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    // Snapshots straight from genuine node/pointer DSA structures
    val dllNodes: List<DllNodeSnapshot> = emptyList(),
    val queueNodes: List<QueueNodeSnapshot> = emptyList(),
    val historyStackNodes: List<StackNodeSnapshot<Int>> = emptyList(),
    val undoStackNodes: List<StackNodeSnapshot<UndoAction>> = emptyList(),
    val bstNodes: List<BstNodeSnapshot> = emptyList(),
    val lastBstSearch: BstSearchResult? = null,
    val lastBstTraversalOrder: List<Int> = emptyList(),
    val lastBstTraversalType: BstTraversalType = BstTraversalType.INORDER,
    // Library filtering & sorting
    val libraryQuery: String = "",
    val libraryGenreFilter: String = "All",
    val libraryArtistFilter: String = "All",
    val libraryAlbumFilter: String = "All",
    val sortField: SortField = SortField.TITLE,
    val sortAlgorithm: SortAlgorithm = SortAlgorithm.MERGE_SORT,
    val sortAscending: Boolean = true,
    val sortFrames: List<SortFrame> = emptyList(),
    val lastSortComparisons: Int = 0,
    val lastSortMoves: Int = 0,
    // Live algorithm inspector
    val latestTrace: OperationTrace? = null,
    val traceLog: List<OperationTrace> = emptyList(),
    val selectedDsaTab: DsaType = DsaType.DOUBLY_LINKED_LIST,
    val snackMessage: String? = null,
    // Presentation mode
    val presentationStepIndex: Int = 0,
    val presentationCompletedSteps: Set<Int> = emptySet(),
    val presentationActive: Boolean = false,
    val exportedJsonPreview: String? = null
)

class SoniqViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SoniqDatabase.getInstance(application)
    private val repository = SoniqRepository(application, database.soniqDao())
    private val settingsStore = SettingsStore(application)

    // Genuine DSA engines mirroring C11 architecture
    val playlistDll = DoublyLinkedListPlaylist()
    val upcomingQueue = LinkedFifoQueue(maxCapacity = 40)
    val historyStack = LinkedLifoStack<Int>("History Stack", baseAddress = 0x3000, maxCapacity = 60)
    val undoStack = LinkedLifoStack<UndoAction>("Undo Stack", baseAddress = 0x3800, maxCapacity = 30)
    val libraryArray = LibraryArrayEngine()
    val songBst = SongBinarySearchTree()

    private val playerManager = AudioPlayerManager(
        context = application,
        scope = viewModelScope,
        onTrackCompleted = { handleTrackCompleted() }
    )

    val playerState: StateFlow<PlayerState> = playerManager.state
    val settings: StateFlow<AppSettings> = settingsStore.settings

    private val _uiState = MutableStateFlow(SoniqUiState())
    val uiState: StateFlow<SoniqUiState> = _uiState.asStateFlow()

    val presentationSteps: List<PresentationStepInfo> = listOf(
        PresentationStepInfo(
            1, "Inspect Library Array", "Array-backed catalog",
            "SONIQ stores every song once inside a contiguous array keyed by unique ID. All playlists, queues, and history stacks reference those IDs so edits stay synchronized.",
            DsaType.ARRAY_SORT, "Load & Index Array"
        ),
        PresentationStepInfo(
            2, "Create a Playlist", "Empty Doubly Linked List",
            "When a new playlist is created, C allocates a Playlist struct with HEAD = NULL, TAIL = NULL, and size = 0.",
            DsaType.DOUBLY_LINKED_LIST, "Create Demo Playlist"
        ),
        PresentationStepInfo(
            3, "Insert Songs into DLL", "O(1) tail insertion",
            "Adding tracks calls insertAtEnd(). Each node links its prev pointer to the previous tail and next pointer to NULL.",
            DsaType.DOUBLY_LINKED_LIST, "Append 3 Tracks"
        ),
        PresentationStepInfo(
            4, "Navigate Next & Previous", "Bidirectional pointers",
            "Because every node keeps both next and prev pointers, skipping forward or backward takes O(1) constant time.",
            DsaType.DOUBLY_LINKED_LIST, "Step curr->next"
        ),
        PresentationStepInfo(
            5, "Enqueue Upcoming Song", "FIFO Linked Queue",
            "When a listener clicks 'Play Next' / 'Add to Queue', enqueue() appends a node at REAR while FRONT keeps the earliest queued track.",
            DsaType.QUEUE, "Enqueue Track"
        ),
        PresentationStepInfo(
            6, "Dequeue & Auto-Play", "First-In, First-Out",
            "When the current song finishes, dequeue() removes FRONT in O(1) and plays that song before resuming the playlist DLL.",
            DsaType.QUEUE, "Dequeue & Play"
        ),
        PresentationStepInfo(
            7, "Playback History Stack", "LIFO Linked Stack",
            "Every time a song starts playing, push() places it on TOP of the history stack so the most recently played song is always first.",
            DsaType.STACK, "Inspect History TOP"
        ),
        PresentationStepInfo(
            8, "Exact Title BST Search", "Handles duplicate titles",
            "Searching 'Aurora' walks the Binary Search Tree using (lowercase title, ID) ordering, finding BOTH 'Aurora' tracks and logging the exact comparison path.",
            DsaType.BST, "Search 'Aurora'"
        ),
        PresentationStepInfo(
            9, "Manual C Merge Sort", "O(n log n) divide & conquer",
            "SONIQ sorts songs by duration using a hand-written Merge Sort — never built-in shortcuts — recording every comparison and move.",
            DsaType.ARRAY_SORT, "Run Merge Sort"
        ),
        PresentationStepInfo(
            10, "Delete & Rewire Pointers", "Memory-safe unlink",
            "Deleting a node bridges neighbor->prev and neighbor->next around the removed node, updates HEAD/TAIL if needed, and pushes an undo snapshot onto the Undo Stack.",
            DsaType.DOUBLY_LINKED_LIST, "Delete Last Node"
        )
    )

    init {
        viewModelScope.launch {
            repository.seedDemoDataIfNeeded(forceReset = false)
            hydrateFromDatabase()
        }
    }

    private suspend fun hydrateFromDatabase() {
        val songs = repository.getAllSongs()
        val playlists = repository.getAllPlaylists()
        val queueIds = repository.getQueueIds()
        val historyIds = repository.getHistoryIdsTopFirst()

        libraryArray.load(songs)
        songBst.rebuild(songs)
        upcomingQueue.resetFromIds(queueIds.filter { id -> songs.any { it.id == id } })
        historyStack.resetFromTopFirstList(historyIds.filter { id -> songs.any { it.id == id } })

        val activePl = playlists.firstOrNull()
        if (activePl != null) {
            playlistDll.resetFromIds(activePl.songIds.filter { id -> songs.any { it.id == id } })
        } else {
            playlistDll.resetFromIds(emptyList())
        }

        val initialSort = libraryArray.sort(songs, SortField.TITLE, SortAlgorithm.MERGE_SORT, true)
        val firstSongId = playlistDll.currentSongId ?: songs.firstOrNull()?.id
        val firstSong = songs.firstOrNull { it.id == firstSongId }
        if (firstSong != null) {
            playerManager.loadAndPlay(
                audioUri = firstSong.audioUri,
                autoStart = false,
                fallbackDurationMs = firstSong.durationMs
            )
        }

        _uiState.update {
            it.copy(
                isLoading = false,
                songs = songs,
                playlists = playlists,
                activePlaylistId = activePl?.id,
                currentSongId = firstSongId,
                dllNodes = playlistDll.toNodeSnapshots(),
                queueNodes = upcomingQueue.toSnapshots(),
                historyStackNodes = historyStack.toSnapshots(),
                undoStackNodes = undoStack.toSnapshots(),
                bstNodes = songBst.toLayoutSnapshots(),
                sortFrames = initialSort.frames,
                lastSortComparisons = initialSort.comparisons,
                lastSortMoves = initialSort.moves,
                latestTrace = initialSort.trace,
                traceLog = listOf(initialSort.trace)
            )
        }
    }

    private fun recordTrace(trace: OperationTrace) {
        _uiState.update { state ->
            state.copy(
                latestTrace = trace,
                traceLog = (listOf(trace) + state.traceLog).take(30)
            )
        }
    }

    private fun songById(id: Int?): SongRecord? =
        if (id == null) null else _uiState.value.songs.firstOrNull { it.id == id }

    fun clearSnackMessage() {
        _uiState.update { it.copy(snackMessage = null) }
    }

    fun selectDsaTab(tab: DsaType) {
        _uiState.update { it.copy(selectedDsaTab = tab) }
    }

    fun selectPlaylistDetail(playlistId: Long?) {
        if (playlistId != null) {
            activatePlaylist(playlistId, autoPlayFirst = false)
        }
        _uiState.update { it.copy(selectedPlaylistDetailId = playlistId) }
    }

    // ---- Audio Playback Controls ----

    fun playSong(songId: Int, playlistId: Long? = null, pushToHistory: Boolean = true) {
        val song = songById(songId) ?: return
        if (playlistId != null && playlistId != _uiState.value.activePlaylistId) {
            val pl = _uiState.value.playlists.firstOrNull { it.id == playlistId }
            if (pl != null) {
                playlistDll.resetFromIds(pl.songIds, activeSongId = songId)
                _uiState.update {
                    it.copy(
                        activePlaylistId = pl.id,
                        dllNodes = playlistDll.toNodeSnapshots()
                    )
                }
            }
        } else {
            playlistDll.selectSong(songId)
        }

        playerManager.loadAndPlay(
            audioUri = song.audioUri,
            autoStart = true,
            fallbackDurationMs = song.durationMs
        )

        if (pushToHistory) {
            val trace = historyStack.push(songId, song.title)
            recordTrace(trace)
            viewModelScope.launch { repository.pushHistoryRecord(songId) }
        }

        _uiState.update {
            it.copy(
                currentSongId = songId,
                dllNodes = playlistDll.toNodeSnapshots(),
                historyStackNodes = historyStack.toSnapshots()
            )
        }
    }

    fun togglePlayPause() {
        val current = songById(_uiState.value.currentSongId)
        if (current == null && _uiState.value.songs.isNotEmpty()) {
            playSong(_uiState.value.songs.first().id)
        } else {
            playerManager.togglePlayPause()
        }
    }

    fun seekTo(positionMs: Long) = playerManager.seekTo(positionMs)
    fun setVolume(volume: Float) = playerManager.setVolume(volume)
    fun toggleMute() = playerManager.toggleMute()
    fun setSpeed(speed: Float) = playerManager.setSpeed(speed)
    fun toggleShuffle() = _uiState.update { it.copy(isShuffle = !it.isShuffle) }

    fun cycleRepeatMode() {
        _uiState.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun skipNext() {
        // Priority 1: FIFO Upcoming Queue
        if (!upcomingQueue.isEmpty) {
            val (nextQueuedId, qTrace) = upcomingQueue.dequeue()
            recordTrace(qTrace)
            persistQueue()
            if (nextQueuedId != null) {
                playSong(nextQueuedId)
                _uiState.update { it.copy(queueNodes = upcomingQueue.toSnapshots(), snackMessage = "Dequeued next track (FIFO)") }
                return
            }
        }
        // Priority 2: Shuffle from active playlist or library
        val state = _uiState.value
        if (state.isShuffle && state.songs.size > 1) {
            val candidates = playlistDll.traverseForward().ifEmpty { state.songs.map { it.id } }
                .filter { it != state.currentSongId }
            val pick = candidates.randomOrNull()
            if (pick != null) {
                playSong(pick)
                return
            }
        }
        // Priority 3: Doubly Linked List curr->next
        val (nextId, trace) = playlistDll.moveToNext(wrapAround = state.repeatMode == RepeatMode.ALL)
        recordTrace(trace)
        _uiState.update { it.copy(dllNodes = playlistDll.toNodeSnapshots()) }
        if (nextId != null) {
            playSong(nextId)
        } else {
            _uiState.update { it.copy(snackMessage = "Reached end of playlist (TAIL)") }
        }
    }

    fun skipPrevious() {
        val state = _uiState.value
        val (prevId, trace) = playlistDll.moveToPrevious(wrapAround = state.repeatMode == RepeatMode.ALL)
        recordTrace(trace)
        _uiState.update { it.copy(dllNodes = playlistDll.toNodeSnapshots()) }
        if (prevId != null) {
            playSong(prevId)
        } else {
            _uiState.update { it.copy(snackMessage = "At start of playlist (HEAD)") }
        }
    }

    private fun handleTrackCompleted() {
        if (!settings.value.autoPlayNext) return
        when (_uiState.value.repeatMode) {
            RepeatMode.ONE -> {
                _uiState.value.currentSongId?.let { id ->
                    playSong(id, pushToHistory = false)
                }
            }
            RepeatMode.ALL, RepeatMode.OFF -> skipNext()
        }
    }

    // ---- Favorites ----

    fun toggleFavorite(songId: Int) {
        val target = songById(songId) ?: return
        val updated = target.copy(isFavorite = !target.isFavorite)
        viewModelScope.launch { repository.updateSong(updated) }
        _uiState.update { state ->
            state.copy(
                songs = state.songs.map { if (it.id == songId) updated else it },
                snackMessage = if (updated.isFavorite) "Added '${updated.title}' to Favorites" else "Removed from Favorites"
            )
        }
    }

    // ---- Queue (FIFO) Operations ----

    fun enqueueSong(songId: Int) {
        val song = songById(songId) ?: return
        val trace = upcomingQueue.enqueue(songId, song.title)
        recordTrace(trace)
        persistQueue()
        _uiState.update {
            it.copy(
                queueNodes = upcomingQueue.toSnapshots(),
                snackMessage = if (trace.isSuccess) "Enqueued '${song.title}' at REAR" else trace.resultSummary
            )
        }
    }

    fun dequeueAndPlay() {
        val (songId, trace) = upcomingQueue.dequeue()
        recordTrace(trace)
        persistQueue()
        _uiState.update { it.copy(queueNodes = upcomingQueue.toSnapshots()) }
        if (songId != null) {
            playSong(songId)
        } else {
            _uiState.update { it.copy(snackMessage = "Queue underflow: no songs queued") }
        }
    }

    fun peekQueue() {
        val (_, trace) = upcomingQueue.peek()
        recordTrace(trace)
        _uiState.update { it.copy(snackMessage = trace.resultSummary) }
    }

    fun removeQueueItem(position: Int) {
        val trace = upcomingQueue.removeAt(position)
        recordTrace(trace)
        persistQueue()
        _uiState.update { it.copy(queueNodes = upcomingQueue.toSnapshots()) }
    }

    fun moveQueueItem(from: Int, to: Int) {
        val trace = upcomingQueue.moveItem(from, to)
        recordTrace(trace)
        persistQueue()
        _uiState.update { it.copy(queueNodes = upcomingQueue.toSnapshots()) }
    }

    fun clearQueue() {
        val trace = upcomingQueue.clear()
        recordTrace(trace)
        persistQueue()
        _uiState.update { it.copy(queueNodes = upcomingQueue.toSnapshots(), snackMessage = "Cleared upcoming queue") }
    }

    private fun persistQueue() {
        val ids = upcomingQueue.toList()
        viewModelScope.launch { repository.saveQueueIds(ids) }
    }

    // ---- Stack (History & Undo) Operations ----

    fun popHistory() {
        val (songId, trace) = historyStack.pop()
        recordTrace(trace)
        _uiState.update { it.copy(historyStackNodes = historyStack.toSnapshots()) }
        if (songId != null) {
            playSong(songId, pushToHistory = false)
            _uiState.update { it.copy(snackMessage = "Popped & replayed '${songById(songId)?.title ?: "#$songId"}'") }
        } else {
            _uiState.update { it.copy(snackMessage = "Stack underflow: history empty") }
        }
    }

    fun peekHistory() {
        val (_, trace) = historyStack.peek()
        recordTrace(trace)
        _uiState.update { it.copy(snackMessage = trace.resultSummary) }
    }

    fun clearHistory() {
        val trace = historyStack.clear()
        recordTrace(trace)
        viewModelScope.launch { repository.clearHistoryRecords() }
        _uiState.update { it.copy(historyStackNodes = historyStack.toSnapshots(), snackMessage = "Cleared history stack") }
    }

    fun undoLastPlaylistEdit() {
        val (action, popTrace) = undoStack.pop()
        if (action == null) {
            recordTrace(popTrace)
            _uiState.update { it.copy(snackMessage = "Nothing to undo (Undo Stack empty)") }
            return
        }
        if (action is UndoAction.RestorePlaylist) {
            activatePlaylist(action.playlistId, autoPlayFirst = false)
            playlistDll.resetFromIds(action.previousSongIds, activeSongId = action.previousCurrentSongId)
            syncActivePlaylistToStateAndDb(action.playlistId)
            recordTrace(popTrace.copy(operationName = "Undo: ${action.label}", resultSummary = "Restored ${action.previousSongIds.size} node(s)"))
            _uiState.update {
                it.copy(
                    undoStackNodes = undoStack.toSnapshots(),
                    snackMessage = "Undid: ${action.label}"
                )
            }
        }
    }

    // ---- Playlist (Doubly Linked List) Operations ----

    fun createPlaylist(name: String, description: String, artworkKey: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val created = repository.createPlaylist(clean, description.trim(), artworkKey)
            val playlists = _uiState.value.playlists + created
            playlistDll.resetFromIds(emptyList())
            _uiState.update {
                it.copy(
                    playlists = playlists,
                    activePlaylistId = created.id,
                    dllNodes = playlistDll.toNodeSnapshots(),
                    snackMessage = "Created playlist '$clean'"
                )
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String, newDesc: String, artworkKey: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updatePlaylistMeta(playlistId, clean, newDesc.trim(), artworkKey)
            _uiState.update { state ->
                state.copy(
                    playlists = state.playlists.map {
                        if (it.id == playlistId) it.copy(name = clean, description = newDesc.trim(), artworkKey = artworkKey) else it
                    },
                    snackMessage = "Updated playlist '$clean'"
                )
            }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            val remaining = _uiState.value.playlists.filterNot { it.id == playlistId }
            val nextActive = remaining.firstOrNull()
            if (nextActive != null) {
                playlistDll.resetFromIds(nextActive.songIds)
            } else {
                playlistDll.resetFromIds(emptyList())
            }
            _uiState.update {
                it.copy(
                    playlists = remaining,
                    activePlaylistId = nextActive?.id,
                    selectedPlaylistDetailId = if (it.selectedPlaylistDetailId == playlistId) null else it.selectedPlaylistDetailId,
                    dllNodes = playlistDll.toNodeSnapshots(),
                    snackMessage = "Deleted playlist"
                )
            }
        }
    }

    fun activatePlaylist(playlistId: Long, autoPlayFirst: Boolean = false) {
        val pl = _uiState.value.playlists.firstOrNull { it.id == playlistId } ?: return
        playlistDll.resetFromIds(pl.songIds, activeSongId = _uiState.value.currentSongId)
        _uiState.update {
            it.copy(
                activePlaylistId = pl.id,
                dllNodes = playlistDll.toNodeSnapshots()
            )
        }
        if (autoPlayFirst && pl.songIds.isNotEmpty()) {
            playSong(pl.songIds.first(), playlistId = pl.id)
        }
    }

    private fun pushUndoSnapshot(playlistId: Long, label: String) {
        val snapshot = playlistDll.traverseForward()
        val action = UndoAction.RestorePlaylist(playlistId, snapshot, playlistDll.currentSongId, label)
        undoStack.push(action, label)
    }

    private fun syncActivePlaylistToStateAndDb(playlistId: Long) {
        val ids = playlistDll.traverseForward()
        viewModelScope.launch { repository.savePlaylistSongIds(playlistId, ids) }
        _uiState.update { state ->
            state.copy(
                playlists = state.playlists.map { if (it.id == playlistId) it.copy(songIds = ids) else it },
                dllNodes = playlistDll.toNodeSnapshots(),
                undoStackNodes = undoStack.toSnapshots()
            )
        }
    }

    fun addSongToPlaylist(
        playlistId: Long,
        songId: Int,
        atBeginning: Boolean = false,
        position: Int? = null
    ) {
        val song = songById(songId) ?: return
        if (_uiState.value.activePlaylistId != playlistId) {
            activatePlaylist(playlistId, autoPlayFirst = false)
        }
        pushUndoSnapshot(playlistId, "Insert '${song.title}'")
        val trace = when {
            position != null -> playlistDll.insertAtPosition(songId, position, song.title)
            atBeginning -> playlistDll.insertAtBeginning(songId, song.title)
            else -> playlistDll.insertAtEnd(songId, song.title)
        }
        recordTrace(trace)
        syncActivePlaylistToStateAndDb(playlistId)
        _uiState.update { it.copy(snackMessage = trace.resultSummary) }
    }

    fun removeSongFromActivePlaylist(songId: Int) {
        val plId = _uiState.value.activePlaylistId ?: return
        val song = songById(songId)
        pushUndoSnapshot(plId, "Delete '${song?.title ?: "#$songId"}'")
        val trace = playlistDll.deleteById(songId, song?.title ?: "#$songId")
        recordTrace(trace)
        syncActivePlaylistToStateAndDb(plId)
        _uiState.update { it.copy(snackMessage = trace.resultSummary) }
    }

    fun reverseActivePlaylist() {
        val plId = _uiState.value.activePlaylistId ?: return
        pushUndoSnapshot(plId, "Reverse Playlist")
        val trace = playlistDll.reverse()
        recordTrace(trace)
        syncActivePlaylistToStateAndDb(plId)
        _uiState.update { it.copy(snackMessage = "Playlist links reversed in O(n)") }
    }

    fun moveSongInActivePlaylist(fromIndex: Int, toIndex: Int) {
        val plId = _uiState.value.activePlaylistId ?: return
        pushUndoSnapshot(plId, "Move Node $fromIndex→$toIndex")
        val trace = playlistDll.movePosition(fromIndex, toIndex)
        recordTrace(trace)
        syncActivePlaylistToStateAndDb(plId)
    }

    fun logDllTraversal(forward: Boolean) {
        val ids = if (forward) playlistDll.traverseForward() else playlistDll.traverseBackward()
        val trace = OperationTrace(
            operationName = if (forward) "Forward Traversal (HEAD→TAIL)" else "Backward Traversal (TAIL→HEAD)",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = if (forward) "traverseForward(playlist)" else "traverseBackward(playlist)",
            inputSummary = "${ids.size} node(s)",
            resultSummary = ids.joinToString(if (forward) " → " else " ← ") { "#$it" }.ifBlank { "Empty list" },
            steps = listOf(
                if (forward) "Started at HEAD and followed next pointers" else "Started at TAIL and followed prev pointers",
                "Visited ${ids.size} node(s)"
            ),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = 420L,
            beforeSnapshot = playlistDll.snapshotString(),
            afterSnapshot = playlistDll.snapshotString(),
            comparisons = ids.size,
            cCodeSnippet = if (forward) CReferenceSnippets.DLL_NEXT else CReferenceSnippets.DLL_PREV
        )
        recordTrace(trace)
    }

    // ---- Library Array, Filtering, Manual Sorting & Import ----

    fun updateLibraryQuery(query: String) = _uiState.update { it.copy(libraryQuery = query) }
    fun updateGenreFilter(genre: String) = _uiState.update { it.copy(libraryGenreFilter = genre) }
    fun updateArtistFilter(artist: String) = _uiState.update { it.copy(libraryArtistFilter = artist) }
    fun updateAlbumFilter(album: String) = _uiState.update { it.copy(libraryAlbumFilter = album) }

    fun runLibrarySort(field: SortField, algorithm: SortAlgorithm, ascending: Boolean) {
        val currentSongs = _uiState.value.songs
        val result = libraryArray.sort(currentSongs, field, algorithm, ascending)
        recordTrace(result.trace)
        _uiState.update {
            it.copy(
                sortField = field,
                sortAlgorithm = algorithm,
                sortAscending = ascending,
                sortFrames = result.frames,
                lastSortComparisons = result.comparisons,
                lastSortMoves = result.moves,
                snackMessage = "${algorithm.label} sorted by ${field.label} (${result.comparisons} comps)"
            )
        }
    }

    fun deleteSongFromLibrary(songId: Int) {
        val song = songById(songId) ?: return
        val bstTrace = songBst.deleteBySong(song.title, songId)
        recordTrace(bstTrace)
        playlistDll.deleteById(songId, song.title)

        // Remove from queue
        val newQueueIds = upcomingQueue.toList().filterNot { it == songId }
        upcomingQueue.resetFromIds(newQueueIds)

        viewModelScope.launch {
            repository.deleteSong(songId)
            repository.saveQueueIds(newQueueIds)
            val remainingSongs = _uiState.value.songs.filterNot { it.id == songId }
            libraryArray.load(remainingSongs)
            val updatedPlaylists = _uiState.value.playlists.map { pl ->
                pl.copy(songIds = pl.songIds.filterNot { it == songId })
            }
            _uiState.update {
                it.copy(
                    songs = remainingSongs,
                    playlists = updatedPlaylists,
                    dllNodes = playlistDll.toNodeSnapshots(),
                    queueNodes = upcomingQueue.toSnapshots(),
                    bstNodes = songBst.toLayoutSnapshots(),
                    snackMessage = "Deleted '${song.title}' from library, BST & playlists"
                )
            }
        }
    }

    fun addManualDemoSong(title: String, artist: String, album: String, genre: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val baseSpec = DemoAudioGenerator.defaultSpecs.random()
            val generated = DemoAudioGenerator.ensureDemoAudioGenerated(getApplication())
            val (path, wave) = generated[baseSpec.id] ?: ("" to DemoAudioGenerator.syntheticWaveform(cleanTitle.hashCode()))
            val saved = repository.addSong(
                SongRecord(
                    id = 0,
                    title = cleanTitle,
                    artist = artist.trim().ifEmpty { "Unknown Artist" },
                    album = album.trim().ifEmpty { "Single" },
                    genre = genre.trim().ifEmpty { "Electronic" },
                    durationMs = baseSpec.durationSec * 1000L,
                    artworkKey = baseSpec.artworkKey,
                    audioUri = path,
                    isDemo = true,
                    waveform = wave
                )
            )
            val allSongs = _uiState.value.songs + saved
            libraryArray.load(allSongs)
            val trace = songBst.insert(saved)
            recordTrace(trace)
            _uiState.update {
                it.copy(
                    songs = allSongs,
                    bstNodes = songBst.toLayoutSnapshots(),
                    snackMessage = "Added '${saved.title}' to Library & BST"
                )
            }
        }
    }

    fun importLocalAudioUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch {
            var importedCount = 0
            val addedSongs = mutableListOf<SongRecord>()
            val artworkChoices = listOf("midnight_nodes", "amber_pulse", "emerald_echo", "crimson_drift")
            withContext(Dispatchers.IO) {
                uris.forEachIndexed { idx, uri ->
                    runCatching {
                        app.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val meta = extractAudioMetadata(app, uri)
                    val record = repository.addSong(
                        SongRecord(
                            id = 0,
                            title = meta.title,
                            artist = meta.artist,
                            album = meta.album,
                            genre = meta.genre,
                            durationMs = meta.durationMs,
                            artworkKey = artworkChoices[idx % artworkChoices.size],
                            audioUri = uri.toString(),
                            isDemo = false,
                            waveform = DemoAudioGenerator.syntheticWaveform(meta.title.hashCode())
                        )
                    )
                    addedSongs.add(record)
                    importedCount++
                }
            }
            if (addedSongs.isNotEmpty()) {
                val allSongs = _uiState.value.songs + addedSongs
                libraryArray.load(allSongs)
                var lastTrace: OperationTrace? = null
                addedSongs.forEach { lastTrace = songBst.insert(it) }
                lastTrace?.let { recordTrace(it) }
                _uiState.update {
                    it.copy(
                        songs = allSongs,
                        bstNodes = songBst.toLayoutSnapshots(),
                        snackMessage = "Imported $importedCount audio file(s) offline"
                    )
                }
            }
        }
    }

    private data class AudioMeta(
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val durationMs: Long
    )

    private fun extractAudioMetadata(app: Application, uri: Uri): AudioMeta {
        var displayName = "Imported Track"
        runCatching {
            app.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameCol >= 0) {
                    displayName = cursor.getString(nameCol)
                        .substringBeforeLast('.')
                        .replace('_', ' ')
                        .ifBlank { displayName }
                }
            }
        }
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(app, uri)
            val title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() } ?: displayName
            val artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() } ?: "Local Artist"
            val album = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() } ?: "Imported"
            val genre = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() } ?: "Local"
            val dur = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 30_000L
            AudioMeta(title, artist, album, genre, dur.coerceAtLeast(1000L))
        } catch (_: Exception) {
            AudioMeta(displayName, "Local Artist", "Imported", "Local", 30_000L)
        } finally {
            runCatching { mmr.release() }
        }
    }

    // ---- Binary Search Tree Operations ----

    fun searchBstByExactTitle(query: String): BstSearchResult {
        val result = songBst.searchByExactTitle(query)
        recordTrace(result.trace)
        _uiState.update {
            it.copy(
                lastBstSearch = result,
                snackMessage = result.trace.resultSummary
            )
        }
        return result
    }

    fun runBstTraversal(type: BstTraversalType) {
        val (order, trace) = songBst.traverse(type)
        recordTrace(trace)
        _uiState.update {
            it.copy(
                lastBstTraversalOrder = order,
                lastBstTraversalType = type
            )
        }
    }

    fun deleteSongFromBstOnlyDemo(songId: Int) {
        val song = songById(songId) ?: return
        val trace = songBst.deleteBySong(song.title, songId)
        recordTrace(trace)
        _uiState.update {
            it.copy(
                bstNodes = songBst.toLayoutSnapshots(),
                snackMessage = "Removed '${song.title}' (#$songId) from BST visualizer"
            )
        }
    }

    fun rebuildBstFromLibrary() {
        songBst.rebuild(_uiState.value.songs)
        _uiState.update {
            it.copy(
                bstNodes = songBst.toLayoutSnapshots(),
                lastBstSearch = null,
                snackMessage = "Rebuilt BST from all ${_uiState.value.songs.size} songs"
            )
        }
    }

    // ---- Settings & Export/Import/Reset ----

    fun toggleDarkTheme() = settingsStore.update { it.copy(darkTheme = !it.darkTheme) }
    fun setAccentPreset(preset: AccentPreset) = settingsStore.update { it.copy(accentPreset = preset) }
    fun setAnimationSpeed(speed: Float) = settingsStore.update { it.copy(animationSpeed = speed) }
    fun toggleReduceMotion() = settingsStore.update { it.copy(reduceMotion = !it.reduceMotion) }
    fun toggleAutoPlayNext() = settingsStore.update { it.copy(autoPlayNext = !it.autoPlayNext) }

    fun exportPlaylistsJson() {
        viewModelScope.launch {
            val json = repository.exportPlaylistsJson()
            _uiState.update { it.copy(exportedJsonPreview = json, snackMessage = "Generated playlist backup JSON") }
        }
    }

    fun dismissExportPreview() = _uiState.update { it.copy(exportedJsonPreview = null) }

    fun importPlaylistsJson(raw: String) {
        viewModelScope.launch {
            val count = runCatching { repository.importPlaylistsJson(raw) }.getOrDefault(-1)
            if (count > 0) {
                val playlists = repository.getAllPlaylists()
                _uiState.update {
                    it.copy(playlists = playlists, snackMessage = "Imported $count playlist(s)")
                }
            } else {
                _uiState.update { it.copy(snackMessage = "Invalid JSON backup format") }
            }
        }
    }

    fun resetDemoData() {
        playerManager.pause()
        viewModelScope.launch {
            repository.seedDemoDataIfNeeded(forceReset = true)
            undoStack.clear()
            hydrateFromDatabase()
            _uiState.update { it.copy(snackMessage = "Demo library, playlists, queue & history reset") }
        }
    }

    // ---- Presentation Mode ----

    fun startPresentationMode() {
        _uiState.update { it.copy(presentationActive = true, presentationStepIndex = 0) }
    }

    fun exitPresentationMode() {
        _uiState.update { it.copy(presentationActive = false) }
    }

    fun goToPresentationStep(index: Int) {
        val clamped = index.coerceIn(0, presentationSteps.lastIndex)
        _uiState.update { it.copy(presentationStepIndex = clamped) }
    }

    fun executeCurrentPresentationStep() {
        val idx = _uiState.value.presentationStepIndex
        val songs = _uiState.value.songs
        when (idx) {
            0 -> {
                selectDsaTab(DsaType.ARRAY_SORT)
                runLibrarySort(SortField.TITLE, SortAlgorithm.INSERTION_SORT, true)
            }
            1 -> {
                selectDsaTab(DsaType.DOUBLY_LINKED_LIST)
                createPlaylist("Faculty Demo Set", "Live DLL walkthrough", "crimson_drift")
            }
            2 -> {
                selectDsaTab(DsaType.DOUBLY_LINKED_LIST)
                val plId = _uiState.value.activePlaylistId ?: return
                songs.take(3).forEach { addSongToPlaylist(plId, it.id) }
            }
            3 -> {
                selectDsaTab(DsaType.DOUBLY_LINKED_LIST)
                skipNext()
            }
            4 -> {
                selectDsaTab(DsaType.QUEUE)
                songs.getOrNull(3)?.let { enqueueSong(it.id) }
            }
            5 -> {
                selectDsaTab(DsaType.QUEUE)
                dequeueAndPlay()
            }
            6 -> {
                selectDsaTab(DsaType.STACK)
                peekHistory()
            }
            7 -> {
                selectDsaTab(DsaType.BST)
                searchBstByExactTitle("Aurora")
            }
            8 -> {
                selectDsaTab(DsaType.ARRAY_SORT)
                runLibrarySort(SortField.DURATION, SortAlgorithm.MERGE_SORT, true)
            }
            9 -> {
                selectDsaTab(DsaType.DOUBLY_LINKED_LIST)
                val lastId = playlistDll.tailSongId
                if (lastId != null) removeSongFromActivePlaylist(lastId)
            }
        }
        _uiState.update {
            it.copy(presentationCompletedSteps = it.presentationCompletedSteps + idx)
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerManager.release()
    }
}
