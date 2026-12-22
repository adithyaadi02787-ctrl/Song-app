package com.example

import com.example.dsa.BstTraversalType
import com.example.dsa.DoublyLinkedListPlaylist
import com.example.dsa.LibraryArrayEngine
import com.example.dsa.LinkedFifoQueue
import com.example.dsa.LinkedLifoStack
import com.example.dsa.SongBinarySearchTree
import com.example.dsa.SongRecord
import com.example.dsa.SortAlgorithm
import com.example.dsa.SortField
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoniqDsaUnitTest {

    private fun song(id: Int, title: String, artist: String = "Artist", durMs: Long = 10_000L) =
        SongRecord(
            id = id,
            title = title,
            artist = artist,
            album = "Album",
            genre = "Electronic",
            durationMs = durMs,
            artworkKey = "midnight_nodes",
            audioUri = ""
        )

    @Test
    fun `doubly linked list handles empty, single, multi, insert, delete, reverse, and move`() {
        val dll = DoublyLinkedListPlaylist()
        // Empty playlist
        assertTrue(dll.isEmpty)
        assertNull(dll.moveToNext().first)
        assertNull(dll.moveToPrevious().first)
        assertFalse(dll.deleteById(99).isSuccess)

        // Single song
        dll.insertAtEnd(1, "One")
        assertEquals(1, dll.size)
        assertEquals(listOf(1), dll.traverseForward())
        assertEquals(listOf(1), dll.traverseBackward())

        // Insert beginning, end, position
        dll.insertAtBeginning(0, "Zero")
        dll.insertAtEnd(3, "Three")
        dll.insertAtPosition(2, 2, "Two")
        assertEquals(listOf(0, 1, 2, 3), dll.traverseForward())
        assertEquals(listOf(3, 2, 1, 0), dll.traverseBackward())

        // Navigate next & previous
        dll.selectSong(1)
        assertEquals(2, dll.moveToNext().first)
        assertEquals(1, dll.moveToPrevious().first)

        // Reverse in place
        dll.reverse()
        assertEquals(listOf(3, 2, 1, 0), dll.traverseForward())
        assertEquals(listOf(0, 1, 2, 3), dll.traverseBackward())

        // Move node
        dll.movePosition(0, 3)
        assertEquals(listOf(2, 1, 0, 3), dll.traverseForward())

        // Delete head and tail
        assertTrue(dll.deleteById(2).isSuccess)
        assertTrue(dll.deleteById(3).isSuccess)
        assertEquals(listOf(1, 0), dll.traverseForward())
    }

    @Test
    fun `fifo queue handles underflow, overflow, enqueue, dequeue, and peek`() {
        val q = LinkedFifoQueue(maxCapacity = 2)
        // Underflow
        val (emptyPop, emptyTrace) = q.dequeue()
        assertNull(emptyPop)
        assertFalse(emptyTrace.isSuccess)
        assertNull(q.peek().first)

        // Fill to capacity
        assertTrue(q.enqueue(10, "A").isSuccess)
        assertTrue(q.enqueue(20, "B").isSuccess)
        assertTrue(q.isFull)

        // Overflow
        assertFalse(q.enqueue(30, "C").isSuccess)

        // FIFO order check
        assertEquals(10, q.peek().first)
        assertEquals(10, q.dequeue().first)
        assertEquals(20, q.dequeue().first)
        assertTrue(q.isEmpty)
    }

    @Test
    fun `lifo stack handles push, pop, peek, and underflow`() {
        val stack = LinkedLifoStack<Int>("Test Stack")
        assertNull(stack.pop().first)
        assertNull(stack.peek().first)

        stack.push(1)
        stack.push(2)
        stack.push(3)
        assertEquals(3, stack.peek().first)
        assertEquals(3, stack.pop().first)
        assertEquals(2, stack.pop().first)
        assertEquals(1, stack.pop().first)
        assertTrue(stack.isEmpty)
    }

    @Test
    fun `manual merge sort and insertion sort produce identical sorted order`() {
        val samples = listOf(
            song(1, "Zebra", "Maya", 24_000L),
            song(2, "Alpha", "Kavi", 15_000L),
            song(3, "Echo", "Diya", 31_000L),
            song(4, "Aurora", "Aarav", 12_000L)
        )
        val engine = LibraryArrayEngine()
        val mergeByTitle = engine.sort(samples, SortField.TITLE, SortAlgorithm.MERGE_SORT, true)
        val insByTitle = engine.sort(samples, SortField.TITLE, SortAlgorithm.INSERTION_SORT, true)
        assertEquals(listOf("Alpha", "Aurora", "Echo", "Zebra"), mergeByTitle.sortedSongs.map { it.title })
        assertEquals(mergeByTitle.sortedSongs.map { it.id }, insByTitle.sortedSongs.map { it.id })

        val mergeByDurDesc = engine.sort(samples, SortField.DURATION, SortAlgorithm.MERGE_SORT, false)
        assertEquals(listOf(31_000L, 24_000L, 15_000L, 12_000L), mergeByDurDesc.sortedSongs.map { it.durationMs })
    }

    @Test
    fun `bst handles duplicate titles, nonexistent search, traversals, and deletion`() {
        val bst = SongBinarySearchTree()
        val items = listOf(
            song(10, "Midnight"),
            song(5, "Aurora"),
            song(20, "Zeta"),
            song(15, "Aurora"),
            song(7, "Crystal")
        )
        items.forEach { bst.insert(it) }
        assertEquals(5, bst.size)

        // Exact title search finds BOTH duplicate Aurora nodes
        val dupSearch = bst.searchByExactTitle("aurora")
        assertEquals(setOf(5, 15), dupSearch.foundSongIds.toSet())
        assertTrue(dupSearch.trace.isSuccess)

        // Nonexistent song returns empty
        val missing = bst.searchByExactTitle("Does Not Exist")
        assertTrue(missing.foundSongIds.isEmpty())
        assertFalse(missing.trace.isSuccess)

        // Inorder traversal yields alphabetical order
        val (inorderIds, _) = bst.traverse(BstTraversalType.INORDER)
        assertEquals(listOf(5, 15, 7, 10, 20), inorderIds)

        // Preorder & postorder contain all nodes
        assertEquals(5, bst.traverse(BstTraversalType.PREORDER).first.size)
        assertEquals(5, bst.traverse(BstTraversalType.POSTORDER).first.size)

        // Delete root with two children
        assertTrue(bst.deleteBySong("Midnight", 10).isSuccess)
        assertEquals(4, bst.size)
        assertEquals(listOf(5, 15, 7, 20), bst.traverse(BstTraversalType.INORDER).first)
    }
}
