package com.example.dsa

enum class DsaType(val label: String, val shortLabel: String) {
    DOUBLY_LINKED_LIST("Doubly Linked List", "DLL"),
    QUEUE("FIFO Queue", "Queue"),
    STACK("LIFO Stack", "Stack"),
    ARRAY_SORT("Array & Sorting", "Array"),
    BST("Binary Search Tree", "BST")
}

enum class SortField(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    DURATION("Duration")
}

enum class SortAlgorithm(val label: String, val cFunction: String, val timeComplexity: String, val spaceComplexity: String) {
    MERGE_SORT("Merge Sort", "mergeSortSongs()", "O(n log n)", "O(n)"),
    INSERTION_SORT("Insertion Sort", "insertionSortSongs()", "O(n²) worst / O(n) best", "O(1)")
}

enum class BstTraversalType(val label: String, val cFunction: String) {
    INORDER("Inorder", "bstInorder()"),
    PREORDER("Preorder", "bstPreorder()"),
    POSTORDER("Postorder", "bstPostorder()")
}

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

data class SongRecord(
    val id: Int,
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
    val waveform: List<Float> = emptyList()
)

data class OperationTrace(
    val id: Long = System.nanoTime(),
    val timestampMs: Long = System.currentTimeMillis(),
    val operationName: String,
    val dataStructure: DsaType,
    val cFunction: String,
    val inputSummary: String,
    val resultSummary: String,
    val steps: List<String>,
    val timeComplexity: String,
    val spaceComplexity: String,
    val executionNanos: Long,
    val beforeSnapshot: String,
    val afterSnapshot: String,
    val comparisons: Int = 0,
    val pointerUpdates: Int = 0,
    val cCodeSnippet: String = "",
    val isSuccess: Boolean = true
)

data class DllNodeSnapshot(
    val songId: Int,
    val address: String,
    val prevAddress: String,
    val nextAddress: String,
    val index: Int,
    val isHead: Boolean,
    val isTail: Boolean,
    val isCurrent: Boolean
)

data class QueueNodeSnapshot(
    val songId: Int,
    val address: String,
    val nextAddress: String,
    val position: Int,
    val isFront: Boolean,
    val isRear: Boolean
)

data class StackNodeSnapshot<T>(
    val value: T,
    val address: String,
    val nextAddress: String,
    val depthFromTop: Int,
    val isTop: Boolean
)

data class SortFrame(
    val arrayIds: List<Int>,
    val comparingIndices: Pair<Int, Int>? = null,
    val activeIndex: Int? = null,
    val sortedIndices: Set<Int> = emptySet(),
    val description: String,
    val comparisons: Int,
    val moves: Int
)

data class SortResult(
    val sortedSongs: List<SongRecord>,
    val frames: List<SortFrame>,
    val comparisons: Int,
    val moves: Int,
    val trace: OperationTrace
)

data class BstNodeSnapshot(
    val songId: Int,
    val title: String,
    val address: String,
    val parentAddress: String?,
    val leftAddress: String?,
    val rightAddress: String?,
    val xFraction: Float,
    val depth: Int,
    val isDuplicateTitle: Boolean
)

data class BstSearchResult(
    val query: String,
    val foundSongIds: List<Int>,
    val visitedAddresses: List<String>,
    val visitedSongIds: List<Int>,
    val comparisons: Int,
    val trace: OperationTrace
)

sealed class UndoAction(val label: String) {
    data class RestorePlaylist(
        val playlistId: Long,
        val previousSongIds: List<Int>,
        val previousCurrentSongId: Int?,
        val actionDescription: String
    ) : UndoAction(actionDescription)
}

fun formatDurationMs(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

fun formatHexAddress(slot: Int): String = "0x%04X".format(0x1000 + (slot * 0x20))
