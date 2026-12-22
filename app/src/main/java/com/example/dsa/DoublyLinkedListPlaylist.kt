package com.example.dsa

/**
 * Genuine pointer/node-based Doubly Linked List mirroring C11 playlist.c.
 * Maintains head, tail, and current playing pointers for O(1) ends & step navigation.
 */
class DoublyLinkedListPlaylist {

    class Node(
        val songId: Int,
        val address: String,
        var prev: Node? = null,
        var next: Node? = null
    )

    private var head: Node? = null
    private var tail: Node? = null
    private var current: Node? = null
    private var count: Int = 0
    private var nextAddressSlot: Int = 1

    val size: Int get() = count
    val isEmpty: Boolean get() = count == 0
    val currentSongId: Int? get() = current?.songId
    val headSongId: Int? get() = head?.songId
    val tailSongId: Int? get() = tail?.songId

    private fun allocateNode(songId: Int): Node {
        val addr = formatHexAddress(nextAddressSlot++)
        return Node(songId = songId, address = addr)
    }

    fun snapshotString(): String {
        if (head == null) return "HEAD → NULL (empty)"
        val parts = mutableListOf<String>()
        var node = head
        var idx = 0
        while (node != null && idx < 10) {
            val tag = if (node === current) "*" else ""
            parts.add("[$tag#${node.songId}]")
            node = node.next
            idx++
        }
        val suffix = if (node != null) " ⇄ …" else ""
        return "HEAD ⇄ ${parts.joinToString(" ⇄ ")}$suffix ⇄ NULL"
    }

    fun resetFromIds(songIds: List<Int>, activeSongId: Int? = null) {
        head = null
        tail = null
        current = null
        count = 0
        nextAddressSlot = 1
        songIds.forEach { id ->
            val node = allocateNode(id)
            if (tail == null) {
                head = node
                tail = node
            } else {
                node.prev = tail
                tail?.next = node
                tail = node
            }
            if (activeSongId != null && id == activeSongId && current == null) {
                current = node
            }
            count++
        }
        if (current == null) current = head
    }

    fun insertAtBeginning(songId: Int, songTitle: String = "#$songId"): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val newNode = allocateNode(songId)
        val steps = mutableListOf("Allocate node ${newNode.address} for '$songTitle' (#$songId)")
        var pointerUpdates = 0

        if (head == null) {
            head = newNode
            tail = newNode
            current = newNode
            pointerUpdates += 3
            steps.add("List was empty: set HEAD = TAIL = CURR = ${newNode.address}")
        } else {
            newNode.next = head
            head?.prev = newNode
            head = newNode
            pointerUpdates += 3
            steps.add("Set newNode.next = old HEAD (${newNode.next?.address})")
            steps.add("Set oldHead.prev = ${newNode.address}")
            steps.add("Update HEAD = ${newNode.address}")
        }
        count++
        val elapsed = System.nanoTime() - startNs
        return OperationTrace(
            operationName = "Insert at Beginning",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "insertAtBeginning(playlist, $songId)",
            inputSummary = "$songTitle (ID #$songId) at index 0",
            resultSummary = "Inserted at HEAD (${newNode.address}). Size = $count",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = elapsed,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = pointerUpdates,
            cCodeSnippet = CReferenceSnippets.DLL_INSERT_BEGIN
        )
    }

    fun insertAtEnd(songId: Int, songTitle: String = "#$songId"): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val newNode = allocateNode(songId)
        val steps = mutableListOf("Allocate node ${newNode.address} for '$songTitle' (#$songId)")
        var pointerUpdates = 0

        if (tail == null) {
            head = newNode
            tail = newNode
            current = newNode
            pointerUpdates += 3
            steps.add("List was empty: set HEAD = TAIL = CURR = ${newNode.address}")
        } else {
            newNode.prev = tail
            tail?.next = newNode
            tail = newNode
            pointerUpdates += 3
            steps.add("Set newNode.prev = old TAIL (${newNode.prev?.address})")
            steps.add("Set oldTail.next = ${newNode.address}")
            steps.add("Update TAIL = ${newNode.address}")
        }
        count++
        val elapsed = System.nanoTime() - startNs
        return OperationTrace(
            operationName = "Insert at End",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "insertAtEnd(playlist, $songId)",
            inputSummary = "$songTitle (ID #$songId) at TAIL",
            resultSummary = "Appended at TAIL (${newNode.address}). Size = $count",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = elapsed,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = pointerUpdates,
            cCodeSnippet = CReferenceSnippets.DLL_INSERT_END
        )
    }

    fun insertAtPosition(songId: Int, position: Int, songTitle: String = "#$songId"): OperationTrace {
        val clamped = position.coerceIn(0, count)
        if (clamped == 0) return insertAtBeginning(songId, songTitle)
        if (clamped == count) return insertAtEnd(songId, songTitle)

        val startNs = System.nanoTime()
        val before = snapshotString()
        val newNode = allocateNode(songId)
        var walker = head
        var steps = mutableListOf("Allocate node ${newNode.address} for '$songTitle' (#$songId)")
        var index = 0
        var comparisons = 0
        while (walker != null && index < clamped) {
            walker = walker.next
            index++
            comparisons++
        }
        val target = walker!!
        val predecessor = target.prev!!
        newNode.prev = predecessor
        newNode.next = target
        predecessor.next = newNode
        target.prev = newNode
        count++
        steps.add("Traversed $clamped node(s) to reach ${target.address}")
        steps.add("Rewired ${predecessor.address}.next ↔ ${newNode.address} ↔ ${target.address}.prev")

        return OperationTrace(
            operationName = "Insert at Position",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "insertAtPosition(playlist, $songId, $clamped)",
            inputSummary = "$songTitle (#$songId) at index $clamped",
            resultSummary = "Inserted at index $clamped (${newNode.address}). Size = $count",
            steps = steps,
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            comparisons = comparisons,
            pointerUpdates = 4,
            cCodeSnippet = CReferenceSnippets.DLL_INSERT_POS
        )
    }

    fun deleteById(songId: Int, songTitle: String = "#$songId"): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        var walker = head
        var comparisons = 0
        val steps = mutableListOf<String>()

        while (walker != null && walker.songId != songId) {
            walker = walker.next
            comparisons++
        }
        if (walker == null) {
            return OperationTrace(
                operationName = "Delete Song",
                dataStructure = DsaType.DOUBLY_LINKED_LIST,
                cFunction = "deleteSongById(playlist, $songId)",
                inputSummary = "$songTitle (ID #$songId)",
                resultSummary = "Song ID #$songId not found in playlist",
                steps = listOf("Traversed $comparisons node(s); reached NULL"),
                timeComplexity = "O(n)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                comparisons = comparisons,
                isSuccess = false,
                cCodeSnippet = CReferenceSnippets.DLL_DELETE
            )
        }
        comparisons++
        val prevNode = walker.prev
        val nextNode = walker.next
        var pointerUpdates = 0

        if (prevNode != null) {
            prevNode.next = nextNode
            pointerUpdates++
            steps.add("Set ${prevNode.address}.next = ${nextNode?.address ?: "NULL"}")
        } else {
            head = nextNode
            pointerUpdates++
            steps.add("Deleted HEAD: updated HEAD = ${nextNode?.address ?: "NULL"}")
        }

        if (nextNode != null) {
            nextNode.prev = prevNode
            pointerUpdates++
            steps.add("Set ${nextNode.address}.prev = ${prevNode?.address ?: "NULL"}")
        } else {
            tail = prevNode
            pointerUpdates++
            steps.add("Deleted TAIL: updated TAIL = ${prevNode?.address ?: "NULL"}")
        }

        if (current === walker) {
            current = nextNode ?: prevNode
            pointerUpdates++
            steps.add("Moved CURR pointer to ${current?.address ?: "NULL"}")
        }
        steps.add("Freed node memory at ${walker.address}")
        walker.prev = null
        walker.next = null
        count--

        return OperationTrace(
            operationName = "Delete Song",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "deleteSongById(playlist, $songId)",
            inputSummary = "$songTitle (ID #$songId)",
            resultSummary = "Deleted node ${walker.address}. Size = $count",
            steps = steps,
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            comparisons = comparisons,
            pointerUpdates = pointerUpdates,
            cCodeSnippet = CReferenceSnippets.DLL_DELETE
        )
    }

    fun selectSong(songId: Int): Boolean {
        var walker = head
        while (walker != null) {
            if (walker.songId == songId) {
                current = walker
                return true
            }
            walker = walker.next
        }
        return false
    }

    fun moveToNext(wrapAround: Boolean = false): Pair<Int?, OperationTrace> {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val prevAddr = current?.address ?: "NULL"
        val steps = mutableListOf<String>()
        var success = true

        if (current == null) {
            steps.add("Playlist is empty; CURR is NULL")
            success = false
        } else if (current?.next != null) {
            current = current?.next
            steps.add("Followed next pointer: $prevAddr → ${current?.address}")
        } else if (wrapAround && head != null) {
            current = head
            steps.add("Reached TAIL ($prevAddr); Repeat All wrapped CURR → HEAD (${current?.address})")
        } else {
            steps.add("Already at TAIL ($prevAddr); next pointer is NULL")
            success = false
        }

        val trace = OperationTrace(
            operationName = "Next Track (curr->next)",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "navigateNext(playlist)",
            inputSummary = "From $prevAddr",
            resultSummary = if (success) "CURR moved to #${current?.songId} (${current?.address})" else "No next node available",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = if (success) 1 else 0,
            isSuccess = success,
            cCodeSnippet = CReferenceSnippets.DLL_NEXT
        )
        return (if (success) current?.songId else null) to trace
    }

    fun moveToPrevious(wrapAround: Boolean = false): Pair<Int?, OperationTrace> {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val prevAddr = current?.address ?: "NULL"
        val steps = mutableListOf<String>()
        var success = true

        if (current == null) {
            steps.add("Playlist is empty; CURR is NULL")
            success = false
        } else if (current?.prev != null) {
            current = current?.prev
            steps.add("Followed prev pointer: $prevAddr → ${current?.address}")
        } else if (wrapAround && tail != null) {
            current = tail
            steps.add("Reached HEAD ($prevAddr); wrapped CURR → TAIL (${current?.address})")
        } else {
            steps.add("Already at HEAD ($prevAddr); prev pointer is NULL")
            success = false
        }

        val trace = OperationTrace(
            operationName = "Previous Track (curr->prev)",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "navigatePrev(playlist)",
            inputSummary = "From $prevAddr",
            resultSummary = if (success) "CURR moved to #${current?.songId} (${current?.address})" else "No previous node available",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = if (success) 1 else 0,
            isSuccess = success,
            cCodeSnippet = CReferenceSnippets.DLL_PREV
        )
        return (if (success) current?.songId else null) to trace
    }

    fun reverse(): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val steps = mutableListOf<String>()
        var pointerUpdates = 0

        if (count <= 1) {
            steps.add("0 or 1 nodes in list; no swaps needed")
        } else {
            var walker = head
            var temp: Node? = null
            while (walker != null) {
                temp = walker.prev
                walker.prev = walker.next
                walker.next = temp
                pointerUpdates += 2
                walker = walker.prev
            }
            val oldHead = head
            head = tail
            tail = oldHead
            pointerUpdates += 2
            steps.add("Swapped prev and next pointers in every node ($count nodes)")
            steps.add("Swapped HEAD (${head?.address}) and TAIL (${tail?.address})")
        }

        return OperationTrace(
            operationName = "Reverse Playlist",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "reversePlaylist(playlist)",
            inputSummary = "$count nodes",
            resultSummary = "Reversed all prev/next links in-place",
            steps = steps,
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = pointerUpdates,
            cCodeSnippet = CReferenceSnippets.DLL_REVERSE
        )
    }

    fun movePosition(fromIndex: Int, toIndex: Int): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        if (fromIndex == toIndex || fromIndex !in 0 until count || toIndex !in 0 until count) {
            return OperationTrace(
                operationName = "Reorder Song",
                dataStructure = DsaType.DOUBLY_LINKED_LIST,
                cFunction = "moveSong(playlist, $fromIndex, $toIndex)",
                inputSummary = "Move index $fromIndex → $toIndex",
                resultSummary = "No movement required",
                steps = listOf("Validated bounds: from=$fromIndex, to=$toIndex, size=$count"),
                timeComplexity = "O(n)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                cCodeSnippet = CReferenceSnippets.DLL_MOVE
            )
        }

        var moving = head
        repeat(fromIndex) { moving = moving?.next }
        val node = moving!!
        val wasCurrent = current === node

        // Detach node
        val p = node.prev
        val n = node.next
        if (p != null) p.next = n else head = n
        if (n != null) n.prev = p else tail = p
        node.prev = null
        node.next = null
        count--

        // Reinsert at toIndex
        if (toIndex == 0) {
            node.next = head
            head?.prev = node
            head = node
            if (tail == null) tail = node
        } else if (toIndex >= count) {
            node.prev = tail
            tail?.next = node
            tail = node
            if (head == null) head = node
        } else {
            var target = head
            repeat(toIndex) { target = target?.next }
            val pred = target?.prev
            node.prev = pred
            node.next = target
            pred?.next = node
            target?.prev = node
        }
        count++
        if (wasCurrent) current = node

        return OperationTrace(
            operationName = "Reorder Song",
            dataStructure = DsaType.DOUBLY_LINKED_LIST,
            cFunction = "moveSong(playlist, $fromIndex, $toIndex)",
            inputSummary = "Move song #${node.songId} ($fromIndex → $toIndex)",
            resultSummary = "Relinked ${node.address} to position $toIndex",
            steps = listOf(
                "Detached ${node.address} from index $fromIndex",
                "Traversed to target index $toIndex",
                "Rewired neighbor prev/next pointers"
            ),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = 6,
            cCodeSnippet = CReferenceSnippets.DLL_MOVE
        )
    }

    fun traverseForward(): List<Int> {
        val result = mutableListOf<Int>()
        var node = head
        while (node != null) {
            result.add(node.songId)
            node = node.next
        }
        return result
    }

    fun traverseBackward(): List<Int> {
        val result = mutableListOf<Int>()
        var node = tail
        while (node != null) {
            result.add(node.songId)
            node = node.prev
        }
        return result
    }

    fun toNodeSnapshots(): List<DllNodeSnapshot> {
        val list = mutableListOf<DllNodeSnapshot>()
        var node = head
        var idx = 0
        while (node != null) {
            list.add(
                DllNodeSnapshot(
                    songId = node.songId,
                    address = node.address,
                    prevAddress = node.prev?.address ?: "NULL",
                    nextAddress = node.next?.address ?: "NULL",
                    index = idx,
                    isHead = node === head,
                    isTail = node === tail,
                    isCurrent = node === current
                )
            )
            node = node.next
            idx++
        }
        return list
    }
}
