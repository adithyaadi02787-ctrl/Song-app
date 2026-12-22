package com.example.dsa

/**
 * Genuine Binary Search Tree mirroring C11 bst.c.
 * Composite key (lowercase title, songId) correctly handles duplicate song titles.
 */
class SongBinarySearchTree {

    class Node(
        val titleKey: String,
        val displayTitle: String,
        val songId: Int,
        val address: String,
        var left: Node? = null,
        var right: Node? = null
    )

    private var root: Node? = null
    private var count: Int = 0
    private var slotCounter: Int = 1

    val size: Int get() = count

    private fun compareKey(titleA: String, idA: Int, titleB: String, idB: Int): Int {
        val t = titleA.compareTo(titleB)
        return if (t != 0) t else idA.compareTo(idB)
    }

    private fun allocate(song: SongRecord): Node = Node(
        titleKey = song.title.trim().lowercase(),
        displayTitle = song.title,
        songId = song.id,
        address = "0x%04X".format(0x4000 + (slotCounter++ * 0x24))
    )

    fun rebuild(songs: List<SongRecord>) {
        root = null
        count = 0
        slotCounter = 1
        songs.forEach { insertInternal(it) }
    }

    private fun insertInternal(song: SongRecord): Pair<Node, List<String>> {
        val key = song.title.trim().lowercase()
        val steps = mutableListOf<String>()
        if (root == null) {
            val node = allocate(song)
            root = node
            count++
            steps.add("Tree empty: inserted '${song.title}' as ROOT (${node.address})")
            return node to steps
        }
        var current = root
        while (current != null) {
            val cmp = compareKey(key, song.id, current.titleKey, current.songId)
            if (cmp == 0) {
                steps.add("Duplicate key (title+ID) #${song.id} already exists at ${current.address}")
                return current to steps
            } else if (cmp < 0) {
                steps.add("Compare '${song.title}' < '${current.displayTitle}' → go LEFT")
                if (current.left == null) {
                    val newNode = allocate(song)
                    current.left = newNode
                    count++
                    steps.add("Inserted '${song.title}' as left child (${newNode.address})")
                    return newNode to steps
                }
                current = current.left
            } else {
                val dupNote = if (key == current.titleKey) " (duplicate title tie-break by ID)" else ""
                steps.add("Compare '${song.title}' >= '${current.displayTitle}'$dupNote → go RIGHT")
                if (current.right == null) {
                    val newNode = allocate(song)
                    current.right = newNode
                    count++
                    steps.add("Inserted '${song.title}' as right child (${newNode.address})")
                    return newNode to steps
                }
                current = current.right
            }
        }
        error("Unreachable BST insertion path")
    }

    fun insert(song: SongRecord): OperationTrace {
        val startNs = System.nanoTime()
        val before = "Nodes = $count, Root = ${root?.displayTitle ?: "NULL"}"
        val (node, steps) = insertInternal(song)
        return OperationTrace(
            operationName = "BST Insert",
            dataStructure = DsaType.BST,
            cFunction = "bstInsert(root, \"${song.title}\", ${song.id})",
            inputSummary = "${song.title} (ID #${song.id})",
            resultSummary = "Stored at ${node.address}. Total nodes = $count",
            steps = steps,
            timeComplexity = "O(log n) avg / O(n) worst",
            spaceComplexity = "O(1)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = "Nodes = $count, Root = ${root?.displayTitle ?: "NULL"}",
            comparisons = steps.size.coerceAtLeast(1),
            pointerUpdates = 1,
            cCodeSnippet = CReferenceSnippets.BST_INSERT
        )
    }

    /**
     * Exact-title search collecting ALL matching song IDs (handles duplicate titles).
     */
    fun searchByExactTitle(query: String): BstSearchResult {
        val startNs = System.nanoTime()
        val key = query.trim().lowercase()
        val visitedAddr = mutableListOf<String>()
        val visitedIds = mutableListOf<Int>()
        val foundIds = mutableListOf<Int>()
        val steps = mutableListOf<String>()
        var comparisons = 0

        fun walk(node: Node?) {
            if (node == null) return
            visitedAddr.add(node.address)
            visitedIds.add(node.songId)
            comparisons++
            val cmp = key.compareTo(node.titleKey)
            when {
                cmp == 0 -> {
                    foundIds.add(node.songId)
                    steps.add("MATCH at '${node.displayTitle}' (#${node.songId}, ${node.address})")
                    // Duplicates tie-break by songId, so equal titles may sit in either subtree
                    if (node.left != null) walk(node.left)
                    if (node.right != null) walk(node.right)
                }
                cmp < 0 -> {
                    steps.add("'$query' < '${node.displayTitle}' → traverse LEFT")
                    walk(node.left)
                }
                else -> {
                    steps.add("'$query' > '${node.displayTitle}' → traverse RIGHT")
                    walk(node.right)
                }
            }
        }

        if (key.isNotEmpty()) {
            walk(root)
        }
        val summary = if (foundIds.isEmpty()) {
            "No exact title match for '$query'"
        } else {
            "Found ${foundIds.size} match(es): ${foundIds.joinToString { "#$it" }}"
        }
        val trace = OperationTrace(
            operationName = "BST Exact Search",
            dataStructure = DsaType.BST,
            cFunction = "bstSearchByTitle(root, \"$query\")",
            inputSummary = "title=\"$query\"",
            resultSummary = summary,
            steps = if (steps.isEmpty()) listOf("Tree empty or blank query") else steps,
            timeComplexity = "O(log n) avg / O(n) worst",
            spaceComplexity = "O(h)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = "Nodes = $count",
            afterSnapshot = "Visited ${visitedIds.size} node(s), found ${foundIds.size}",
            comparisons = comparisons,
            isSuccess = foundIds.isNotEmpty(),
            cCodeSnippet = CReferenceSnippets.BST_SEARCH
        )
        return BstSearchResult(query, foundIds, visitedAddr, visitedIds, comparisons, trace)
    }

    fun deleteBySong(title: String, songId: Int): OperationTrace {
        val startNs = System.nanoTime()
        val key = title.trim().lowercase()
        val before = "Nodes = $count"
        val steps = mutableListOf<String>()
        var deleted = false
        var comparisons = 0

        fun findMin(node: Node): Node {
            var cur = node
            while (cur.left != null) cur = cur.left!!
            return cur
        }

        fun deleteRec(node: Node?): Node? {
            if (node == null) return null
            comparisons++
            val cmp = compareKey(key, songId, node.titleKey, node.songId)
            return when {
                cmp < 0 -> {
                    steps.add("Go LEFT from '${node.displayTitle}'")
                    node.left = deleteRec(node.left)
                    node
                }
                cmp > 0 -> {
                    steps.add("Go RIGHT from '${node.displayTitle}'")
                    node.right = deleteRec(node.right)
                    node
                }
                else -> {
                    deleted = true
                    when {
                        node.left == null && node.right == null -> {
                            steps.add("Leaf node '${node.displayTitle}' (#${node.songId}) removed")
                            null
                        }
                        node.left == null -> {
                            steps.add("One right child: promoted ${node.right?.address}")
                            node.right
                        }
                        node.right == null -> {
                            steps.add("One left child: promoted ${node.left?.address}")
                            node.left
                        }
                        else -> {
                            val successor = findMin(node.right!!)
                            steps.add("Two children: replacing with inorder successor '${successor.displayTitle}' (#${successor.songId})")
                            val replaced = Node(
                                titleKey = successor.titleKey,
                                displayTitle = successor.displayTitle,
                                songId = successor.songId,
                                address = node.address,
                                left = node.left,
                                right = deleteSuccessor(node.right, successor.titleKey, successor.songId)
                            )
                            replaced
                        }
                    }
                }
            }
        }

        root = deleteRec(root)
        if (deleted) count--

        return OperationTrace(
            operationName = "BST Delete",
            dataStructure = DsaType.BST,
            cFunction = "bstDelete(root, \"$title\", $songId)",
            inputSummary = "$title (ID #$songId)",
            resultSummary = if (deleted) "Deleted node. Remaining = $count" else "Song not found in BST",
            steps = if (steps.isEmpty()) listOf("Reached NULL; song not found") else steps,
            timeComplexity = "O(log n) avg / O(n) worst",
            spaceComplexity = "O(h)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = before,
            afterSnapshot = "Nodes = $count",
            comparisons = comparisons,
            pointerUpdates = if (deleted) 2 else 0,
            isSuccess = deleted,
            cCodeSnippet = CReferenceSnippets.BST_DELETE
        )
    }

    private fun deleteSuccessor(node: Node?, key: String, songId: Int): Node? {
        if (node == null) return null
        val cmp = compareKey(key, songId, node.titleKey, node.songId)
        return when {
            cmp < 0 -> {
                node.left = deleteSuccessor(node.left, key, songId)
                node
            }
            cmp > 0 -> {
                node.right = deleteSuccessor(node.right, key, songId)
                node
            }
            node.left == null -> node.right
            else -> node.left
        }
    }

    fun traverse(type: BstTraversalType): Pair<List<Int>, OperationTrace> {
        val startNs = System.nanoTime()
        val result = mutableListOf<Int>()
        val titles = mutableListOf<String>()

        fun inorder(n: Node?) {
            if (n == null) return
            inorder(n.left)
            result.add(n.songId)
            titles.add(n.displayTitle)
            inorder(n.right)
        }

        fun preorder(n: Node?) {
            if (n == null) return
            result.add(n.songId)
            titles.add(n.displayTitle)
            preorder(n.left)
            preorder(n.right)
        }

        fun postorder(n: Node?) {
            if (n == null) return
            postorder(n.left)
            postorder(n.right)
            result.add(n.songId)
            titles.add(n.displayTitle)
        }

        when (type) {
            BstTraversalType.INORDER -> inorder(root)
            BstTraversalType.PREORDER -> preorder(root)
            BstTraversalType.POSTORDER -> postorder(root)
        }

        val rule = when (type) {
            BstTraversalType.INORDER -> "LEFT → ROOT → RIGHT (alphabetical order)"
            BstTraversalType.PREORDER -> "ROOT → LEFT → RIGHT"
            BstTraversalType.POSTORDER -> "LEFT → RIGHT → ROOT"
        }

        val trace = OperationTrace(
            operationName = "BST ${type.label} Traversal",
            dataStructure = DsaType.BST,
            cFunction = type.cFunction,
            inputSummary = "$count nodes",
            resultSummary = titles.take(5).joinToString(" → ") + if (titles.size > 5) " → …" else "",
            steps = listOf("Traversal order: $rule", "Visited ${result.size} nodes recursively"),
            timeComplexity = "O(n)",
            spaceComplexity = "O(h)",
            executionNanos = System.nanoTime() - startNs,
            beforeSnapshot = "Nodes = $count",
            afterSnapshot = result.joinToString(" → ") { "#$it" },
            comparisons = result.size,
            cCodeSnippet = CReferenceSnippets.BST_TRAVERSAL
        )
        return result to trace
    }

    /**
     * Produces inorder-spaced normalized X coordinates and depth Y coordinates for Canvas rendering.
     */
    fun toLayoutSnapshots(): List<BstNodeSnapshot> {
        val result = mutableListOf<BstNodeSnapshot>()
        val titleCounts = mutableMapOf<String, Int>()
        fun countTitles(n: Node?) {
            if (n == null) return
            titleCounts[n.titleKey] = (titleCounts[n.titleKey] ?: 0) + 1
            countTitles(n.left)
            countTitles(n.right)
        }
        countTitles(root)

        val total = count.coerceAtLeast(1)
        var xCursor = 0

        fun layout(node: Node?, parentAddr: String?, depth: Int) {
            if (node == null) return
            layout(node.left, node.address, depth + 1)
            val xFrac = (xCursor + 0.5f) / total.toFloat()
            xCursor++
            result.add(
                BstNodeSnapshot(
                    songId = node.songId,
                    title = node.displayTitle,
                    address = node.address,
                    parentAddress = parentAddr,
                    leftAddress = node.left?.address,
                    rightAddress = node.right?.address,
                    xFraction = xFrac,
                    depth = depth,
                    isDuplicateTitle = (titleCounts[node.titleKey] ?: 0) > 1
                )
            )
            layout(node.right, node.address, depth + 1)
        }
        layout(root, null, 0)
        return result
    }
}
