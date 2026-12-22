package com.example.dsa

/**
 * Genuine FIFO Linked Queue mirroring C11 queue.c.
 * Tracks front and rear node pointers explicitly with bounded overflow protection.
 */
class LinkedFifoQueue(val maxCapacity: Int = 40) {

    class Node(
        val songId: Int,
        val address: String,
        var next: Node? = null
    )

    private var front: Node? = null
    private var rear: Node? = null
    private var count: Int = 0
    private var slotCounter: Int = 1

    val size: Int get() = count
    val isEmpty: Boolean get() = count == 0
    val isFull: Boolean get() = count >= maxCapacity

    private fun allocateNode(songId: Int): Node =
        Node(songId = songId, address = "0x%04X".format(0x2000 + (slotCounter++ * 0x18)))

    fun snapshotString(): String {
        if (front == null) return "FRONT → NULL | REAR → NULL"
        val items = mutableListOf<String>()
        var node = front
        var i = 0
        while (node != null && i < 8) {
            items.add("#${node.songId}")
            node = node.next
            i++
        }
        val extra = if (node != null) " → …" else ""
        return "FRONT → [${items.joinToString(" → ")}$extra] ← REAR"
    }

    fun resetFromIds(songIds: List<Int>) {
        front = null
        rear = null
        count = 0
        slotCounter = 1
        songIds.take(maxCapacity).forEach { id ->
            val node = allocateNode(id)
            if (rear == null) {
                front = node
                rear = node
            } else {
                rear?.next = node
                rear = node
            }
            count++
        }
    }

    fun enqueue(songId: Int, songTitle: String = "#$songId"): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        if (isFull) {
            return OperationTrace(
                operationName = "Enqueue Song",
                dataStructure = DsaType.QUEUE,
                cFunction = "enqueue(queue, $songId)",
                inputSummary = "$songTitle (#$songId)",
                resultSummary = "Queue overflow! Max capacity ($maxCapacity) reached",
                steps = listOf("Checked count ($count) >= maxCapacity ($maxCapacity)"),
                timeComplexity = "O(1)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                isSuccess = false,
                cCodeSnippet = CReferenceSnippets.QUEUE_ENQUEUE
            )
        }
        val node = allocateNode(songId)
        val steps = mutableListOf("Allocated QueueNode ${node.address} for '$songTitle'")
        var pointerUpdates = 0

        if (rear == null) {
            front = node
            rear = node
            pointerUpdates += 2
            steps.add("Queue empty: set FRONT = REAR = ${node.address}")
        } else {
            rear?.next = node
            rear = node
            pointerUpdates += 2
            steps.add("Linked old rear->next = ${node.address}")
            steps.add("Advanced REAR pointer to ${node.address}")
        }
        count++

        return OperationTrace(
            operationName = "Enqueue Song",
            dataStructure = DsaType.QUEUE,
            cFunction = "enqueue(queue, $songId)",
            inputSummary = "$songTitle (ID #$songId)",
            resultSummary = "Enqueued at REAR (${node.address}). Queue size = $count",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = pointerUpdates,
            cCodeSnippet = CReferenceSnippets.QUEUE_ENQUEUE
        )
    }

    fun dequeue(): Pair<Int?, OperationTrace> {
        val startNs = System.nanoTime()
        val before = snapshotString()
        if (front == null) {
            return null to OperationTrace(
                operationName = "Dequeue Song",
                dataStructure = DsaType.QUEUE,
                cFunction = "dequeue(queue)",
                inputSummary = "FRONT node",
                resultSummary = "Queue underflow! No upcoming songs",
                steps = listOf("Checked FRONT == NULL → underflow"),
                timeComplexity = "O(1)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                isSuccess = false,
                cCodeSnippet = CReferenceSnippets.QUEUE_DEQUEUE
            )
        }
        val removed = front!!
        front = removed.next
        var pointerUpdates = 1
        val steps = mutableListOf("Saved FRONT node ${removed.address} (ID #${removed.songId})")
        steps.add("Advanced FRONT → ${front?.address ?: "NULL"}")
        if (front == null) {
            rear = null
            pointerUpdates++
            steps.add("Queue is now empty: set REAR = NULL")
        }
        removed.next = null
        steps.add("Freed node ${removed.address}")
        count--

        return removed.songId to OperationTrace(
            operationName = "Dequeue Song",
            dataStructure = DsaType.QUEUE,
            cFunction = "dequeue(queue)",
            inputSummary = "Remove FRONT (#${removed.songId})",
            resultSummary = "Dequeued #${removed.songId}. Remaining = $count",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = pointerUpdates,
            cCodeSnippet = CReferenceSnippets.QUEUE_DEQUEUE
        )
    }

    fun peek(): Pair<Int?, OperationTrace> {
        val startNs = System.nanoTime()
        val snap = snapshotString()
        val songId = front?.songId
        return songId to OperationTrace(
            operationName = "Peek Front",
            dataStructure = DsaType.QUEUE,
            cFunction = "peekQueue(queue)",
            inputSummary = "Inspect FRONT pointer",
            resultSummary = if (songId != null) "Next queued song is #$songId (${front?.address})" else "Queue is empty",
            steps = listOf("Read FRONT->songId without removing node"),
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = snap,
            afterSnapshot = snap,
            isSuccess = songId != null,
            cCodeSnippet = CReferenceSnippets.QUEUE_DEQUEUE
        )
    }

    fun removeAt(index: Int): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        if (index !in 0 until count) {
            return OperationTrace(
                operationName = "Remove Queued Item",
                dataStructure = DsaType.QUEUE,
                cFunction = "removeQueueAt(queue, $index)",
                inputSummary = "Position $index",
                resultSummary = "Invalid queue index $index",
                steps = listOf("Bounds check failed for index $index"),
                timeComplexity = "O(n)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                isSuccess = false,
                cCodeSnippet = CReferenceSnippets.QUEUE_DEQUEUE
            )
        }
        if (index == 0) {
            val (_, trace) = dequeue()
            return trace.copy(operationName = "Remove Front Queued Song")
        }
        var prev = front
        repeat(index - 1) { prev = prev?.next }
        val target = prev?.next!!
        prev?.next = target.next
        if (target === rear) {
            rear = prev
        }
        target.next = null
        count--
        return OperationTrace(
            operationName = "Remove Queued Song",
            dataStructure = DsaType.QUEUE,
            cFunction = "removeQueueAt(queue, $index)",
            inputSummary = "Position $index (ID #${target.songId})",
            resultSummary = "Removed ${target.address}. Queue size = $count",
            steps = listOf("Traversed to index ${index - 1}", "Bypassed node ${target.address}", "Updated REAR if tail removed"),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = 2,
            cCodeSnippet = CReferenceSnippets.QUEUE_DEQUEUE
        )
    }

    fun moveItem(fromIndex: Int, toIndex: Int): OperationTrace {
        val ids = toList().toMutableList()
        if (fromIndex in ids.indices && toIndex in ids.indices && fromIndex != toIndex) {
            val startNs = System.nanoTime()
            val before = snapshotString()
            val item = ids.removeAt(fromIndex)
            ids.add(toIndex, item)
            resetFromIds(ids)
            return OperationTrace(
                operationName = "Move Queued Song",
                dataStructure = DsaType.QUEUE,
                cFunction = "moveQueueNode(queue, $fromIndex, $toIndex)",
                inputSummary = "Song #$item ($fromIndex → $toIndex)",
                resultSummary = "Reordered upcoming queue",
                steps = listOf("Relinked queue node #$item from slot $fromIndex to $toIndex"),
                timeComplexity = "O(n)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                pointerUpdates = 4,
                cCodeSnippet = CReferenceSnippets.QUEUE_ENQUEUE
            )
        }
        return OperationTrace(
            operationName = "Move Queued Song",
            dataStructure = DsaType.QUEUE,
            cFunction = "moveQueueNode(queue, $fromIndex, $toIndex)",
            inputSummary = "$fromIndex → $toIndex",
            resultSummary = "No change",
            steps = listOf("Index unchanged or out of range"),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = 0L,
            beforeSnapshot = snapshotString(),
            afterSnapshot = snapshotString(),
            isSuccess = false,
            cCodeSnippet = CReferenceSnippets.QUEUE_ENQUEUE
        )
    }

    fun clear(): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val freed = count
        front = null
        rear = null
        count = 0
        return OperationTrace(
            operationName = "Clear Queue",
            dataStructure = DsaType.QUEUE,
            cFunction = "clearQueue(queue)",
            inputSummary = "$freed node(s)",
            resultSummary = "Freed $freed node(s). Queue empty",
            steps = listOf("Walked from FRONT freeing each node", "Reset FRONT = REAR = NULL"),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = freed + 2,
            cCodeSnippet = CReferenceSnippets.QUEUE_DEQUEUE
        )
    }

    fun toList(): List<Int> {
        val result = mutableListOf<Int>()
        var node = front
        while (node != null) {
            result.add(node.songId)
            node = node.next
        }
        return result
    }

    fun toSnapshots(): List<QueueNodeSnapshot> {
        val result = mutableListOf<QueueNodeSnapshot>()
        var node = front
        var idx = 0
        while (node != null) {
            result.add(
                QueueNodeSnapshot(
                    songId = node.songId,
                    address = node.address,
                    nextAddress = node.next?.address ?: "NULL",
                    position = idx,
                    isFront = node === front,
                    isRear = node === rear
                )
            )
            node = node.next
            idx++
        }
        return result
    }
}
