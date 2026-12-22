package com.example.dsa

/**
 * Genuine LIFO Linked Stack mirroring C11 stack.c.
 * Used for both Playback History Stack and Playlist Edit Undo Stack.
 */
class LinkedLifoStack<T>(
    private val stackLabel: String = "History Stack",
    private val baseAddress: Int = 0x3000,
    val maxCapacity: Int = 60
) {
    class Node<T>(
        val value: T,
        val address: String,
        var next: Node<T>? = null
    )

    private var top: Node<T>? = null
    private var count: Int = 0
    private var slotCounter: Int = 1

    val size: Int get() = count
    val isEmpty: Boolean get() = count == 0

    private fun allocate(value: T): Node<T> =
        Node(value = value, address = "0x%04X".format(baseAddress + (slotCounter++ * 0x18)))

    private fun formatValue(v: T): String = when (v) {
        is Int -> "#$v"
        is UndoAction -> v.label
        else -> v.toString()
    }

    fun snapshotString(): String {
        if (top == null) return "TOP → NULL (empty)"
        val parts = mutableListOf<String>()
        var node = top
        var i = 0
        while (node != null && i < 6) {
            parts.add("[${formatValue(node.value)}]")
            node = node.next
            i++
        }
        val tail = if (node != null) " → …" else ""
        return "TOP → ${parts.joinToString(" → ")}$tail"
    }

    fun resetFromTopFirstList(items: List<T>) {
        top = null
        count = 0
        slotCounter = 1
        // Push in reverse so index 0 ends up at TOP
        for (i in items.indices.reversed()) {
            if (count >= maxCapacity) break
            val node = allocate(items[i])
            node.next = top
            top = node
            count++
        }
    }

    fun push(value: T, displayLabel: String = formatValue(value)): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val steps = mutableListOf<String>()
        if (count >= maxCapacity) {
            // Drop oldest bottom node to keep history bounded smoothly
            var walker = top
            while (walker?.next?.next != null) {
                walker = walker.next
            }
            walker?.next = null
            count--
            steps.add("Capacity reached; evicted oldest bottom frame")
        }
        val node = allocate(value)
        node.next = top
        top = node
        count++
        steps.add("Allocated node ${node.address} for '$displayLabel'")
        steps.add("Set newNode.next = old TOP (${node.next?.address ?: "NULL"})")
        steps.add("Updated TOP = ${node.address}")

        return OperationTrace(
            operationName = "Push ($stackLabel)",
            dataStructure = DsaType.STACK,
            cFunction = "push(stack, $displayLabel)",
            inputSummary = displayLabel,
            resultSummary = "Pushed onto TOP (${node.address}). Size = $count",
            steps = steps,
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = 2,
            cCodeSnippet = CReferenceSnippets.STACK_PUSH
        )
    }

    fun pop(): Pair<T?, OperationTrace> {
        val startNs = System.nanoTime()
        val before = snapshotString()
        if (top == null) {
            return null to OperationTrace(
                operationName = "Pop ($stackLabel)",
                dataStructure = DsaType.STACK,
                cFunction = "pop(stack)",
                inputSummary = "TOP frame",
                resultSummary = "Stack underflow! $stackLabel is empty",
                steps = listOf("Checked TOP == NULL → underflow"),
                timeComplexity = "O(1)",
                spaceComplexity = "O(1)",
                executionNanos = System.nanoTime() - startNs,
                beforeSnapshot = before,
                afterSnapshot = snapshotString(),
                isSuccess = false,
                cCodeSnippet = CReferenceSnippets.STACK_POP
            )
        }
        val removed = top!!
        top = removed.next
        removed.next = null
        count--
        return removed.value to OperationTrace(
            operationName = "Pop ($stackLabel)",
            dataStructure = DsaType.STACK,
            cFunction = "pop(stack)",
            inputSummary = "Remove TOP (${formatValue(removed.value)})",
            resultSummary = "Popped ${removed.address}. Size = $count",
            steps = listOf(
                "Saved TOP node ${removed.address}",
                "Moved TOP → ${top?.address ?: "NULL"}",
                "Freed popped node memory"
            ),
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = 2,
            cCodeSnippet = CReferenceSnippets.STACK_POP
        )
    }

    fun peek(): Pair<T?, OperationTrace> {
        val startNs = System.nanoTime()
        val snap = snapshotString()
        val v = top?.value
        return v to OperationTrace(
            operationName = "Peek ($stackLabel)",
            dataStructure = DsaType.STACK,
            cFunction = "peekStack(stack)",
            inputSummary = "Read TOP pointer",
            resultSummary = if (v != null) "TOP is ${formatValue(v)} (${top?.address})" else "$stackLabel is empty",
            steps = listOf("Returned TOP->value without modifying stack pointers"),
            timeComplexity = "O(1)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = snap,
            afterSnapshot = snap,
            isSuccess = v != null,
            cCodeSnippet = CReferenceSnippets.STACK_POP
        )
    }

    fun clear(): OperationTrace {
        val startNs = System.nanoTime()
        val before = snapshotString()
        val freed = count
        top = null
        count = 0
        return OperationTrace(
            operationName = "Clear $stackLabel",
            dataStructure = DsaType.STACK,
            cFunction = "clearStack(stack)",
            inputSummary = "$freed frame(s)",
            resultSummary = "Popped & freed $freed frame(s)",
            steps = listOf("Freed all nodes starting from TOP", "Set TOP = NULL"),
            timeComplexity = "O(n)",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = snapshotString(),
            pointerUpdates = freed + 1,
            cCodeSnippet = CReferenceSnippets.STACK_POP
        )
    }

    fun toList(): List<T> {
        val list = mutableListOf<T>()
        var node = top
        while (node != null) {
            list.add(node.value)
            node = node.next
        }
        return list
    }

    fun toSnapshots(): List<StackNodeSnapshot<T>> {
        val list = mutableListOf<StackNodeSnapshot<T>>()
        var node = top
        var depth = 0
        while (node != null) {
            list.add(
                StackNodeSnapshot(
                    value = node.value,
                    address = node.address,
                    nextAddress = node.next?.address ?: "NULL",
                    depthFromTop = depth,
                    isTop = node === top
                )
            )
            node = node.next
            depth++
        }
        return list
    }
}
