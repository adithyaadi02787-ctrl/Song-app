package com.example.dsa

/**
 * Array-backed Music Library Engine with manual Merge Sort and Insertion Sort.
 * Deliberately avoids built-in Kotlin/Java sorting to mirror C11 sorting.c.
 */
class LibraryArrayEngine {

    private var records: Array<SongRecord?> = arrayOfNulls(16)
    private var length: Int = 0

    val size: Int get() = length

    fun load(songs: List<SongRecord>) {
        val cap = maxOf(16, songs.size * 2)
        records = arrayOfNulls(cap)
        length = 0
        songs.forEach { song ->
            records[length++] = song
        }
    }

    fun toList(): List<SongRecord> {
        val out = mutableListOf<SongRecord>()
        for (i in 0 until length) {
            records[i]?.let { out.add(it) }
        }
        return out
    }

    private fun compareSongs(a: SongRecord, b: SongRecord, field: SortField): Int {
        val primary = when (field) {
            SortField.TITLE -> a.title.compareTo(b.title, ignoreCase = true)
            SortField.ARTIST -> a.artist.compareTo(b.artist, ignoreCase = true)
            SortField.DURATION -> a.durationMs.compareTo(b.durationMs)
        }
        return if (primary != 0) primary else a.id.compareTo(b.id)
    }

    fun sort(
        songs: List<SongRecord>,
        field: SortField,
        algorithm: SortAlgorithm,
        ascending: Boolean = true
    ): SortResult {
        val arr = songs.toTypedArray()
        val beforeIds = arr.map { "#${it.id}" }.joinToString(", ", "[", "]")
        val frames = mutableListOf<SortFrame>()
        var comparisons = 0
        var moves = 0
        val startNs = System.nanoTime()

        frames.add(
            SortFrame(
                arrayIds = arr.map { it.id },
                description = "Initial unsorted array (${arr.size} songs)",
                comparisons = 0,
                moves = 0
            )
        )

        if (arr.size > 1) {
            when (algorithm) {
                SortAlgorithm.INSERTION_SORT -> {
                    for (i in 1 until arr.size) {
                        val key = arr[i]
                        var j = i - 1
                        frames.add(
                            SortFrame(
                                arrayIds = arr.map { it.id },
                                activeIndex = i,
                                comparingIndices = if (j >= 0) j to i else null,
                                sortedIndices = (0 until i).toSet(),
                                description = "Pick key '${key.title}' at index $i",
                                comparisons = comparisons,
                                moves = moves
                            )
                        )
                        while (j >= 0) {
                            comparisons++
                            val cmp = compareSongs(arr[j], key, field)
                            val shouldShift = if (ascending) cmp > 0 else cmp < 0
                            frames.add(
                                SortFrame(
                                    arrayIds = arr.map { it.id },
                                    activeIndex = i,
                                    comparingIndices = j to (j + 1),
                                    sortedIndices = (0 until i).toSet(),
                                    description = if (shouldShift)
                                        "Shift '${arr[j].title}' right of '${key.title}'"
                                    else
                                        "'${arr[j].title}' is in correct order",
                                    comparisons = comparisons,
                                    moves = moves
                                )
                            )
                            if (shouldShift) {
                                arr[j + 1] = arr[j]
                                moves++
                                j--
                            } else {
                                break
                            }
                        }
                        arr[j + 1] = key
                        moves++
                        frames.add(
                            SortFrame(
                                arrayIds = arr.map { it.id },
                                activeIndex = j + 1,
                                sortedIndices = (0..i).toSet(),
                                description = "Placed '${key.title}' at index ${j + 1}",
                                comparisons = comparisons,
                                moves = moves
                            )
                        )
                    }
                }

                SortAlgorithm.MERGE_SORT -> {
                    val temp = arr.copyOf()
                    fun merge(left: Int, mid: Int, right: Int) {
                        var i = left
                        var j = mid + 1
                        var k = left
                        while (i <= mid && j <= right) {
                            comparisons++
                            val cmp = compareSongs(arr[i], arr[j], field)
                            val takeLeft = if (ascending) cmp <= 0 else cmp >= 0
                            frames.add(
                                SortFrame(
                                    arrayIds = arr.map { it.id },
                                    comparingIndices = i to j,
                                    activeIndex = k,
                                    description = "Merge [${left}..$right]: compare '${arr[i].title}' vs '${arr[j].title}'",
                                    comparisons = comparisons,
                                    moves = moves
                                )
                            )
                            if (takeLeft) {
                                temp[k++] = arr[i++]
                            } else {
                                temp[k++] = arr[j++]
                            }
                            moves++
                        }
                        while (i <= mid) {
                            temp[k++] = arr[i++]
                            moves++
                        }
                        while (j <= right) {
                            temp[k++] = arr[j++]
                            moves++
                        }
                        for (idx in left..right) {
                            arr[idx] = temp[idx]
                        }
                        frames.add(
                            SortFrame(
                                arrayIds = arr.map { it.id },
                                sortedIndices = (left..right).toSet(),
                                description = "Merged sorted range [$left..$right]",
                                comparisons = comparisons,
                                moves = moves
                            )
                        )
                    }

                    fun mergeSortRec(left: Int, right: Int) {
                        if (left >= right) return
                        val mid = left + (right - left) / 2
                        mergeSortRec(left, mid)
                        mergeSortRec(mid + 1, right)
                        merge(left, mid, right)
                    }

                    mergeSortRec(0, arr.lastIndex)
                }
            }
        }

        val sortedList = arr.toList()
        frames.add(
            SortFrame(
                arrayIds = sortedList.map { it.id },
                sortedIndices = sortedList.indices.toSet(),
                description = "Sort complete! $comparisons comparisons, $moves element moves",
                comparisons = comparisons,
                moves = moves
            )
        )

        val elapsed = System.nanoTime() - startNs
        val afterIds = sortedList.map { "#${it.id}" }.joinToString(", ", "[", "]")
        val directionLabel = if (ascending) "ASC" else "DESC"
        val trace = OperationTrace(
            operationName = "${algorithm.label} by ${field.label}",
            dataStructure = DsaType.ARRAY_SORT,
            cFunction = algorithm.cFunction.replace(")", ", ${field.name}, $directionLabel)"),
            inputSummary = "${songs.size} songs, field=${field.label} ($directionLabel)",
            resultSummary = "Sorted ${sortedList.size} songs ($comparisons comparisons, $moves moves)",
            steps = listOf(
                "Copied library records into contiguous array[0..${(songs.size - 1).coerceAtLeast(0)}]",
                "Executed manual ${algorithm.label} comparing by ${field.label}",
                "Generated ${frames.size} visualization step frames"
            ),
            timeComplexity = algorithm.timeComplexity,
            spaceComplexity = algorithm.spaceComplexity,
            executionNanos = elapsed,
            beforeSnapshot = beforeIds,
            afterSnapshot = afterIds,
            comparisons = comparisons,
            pointerUpdates = moves,
            cCodeSnippet = if (algorithm == SortAlgorithm.MERGE_SORT)
                CReferenceSnippets.MERGE_SORT else CReferenceSnippets.INSERTION_SORT
        )
        return SortResult(sortedList, frames, comparisons, moves, trace)
    }
}
