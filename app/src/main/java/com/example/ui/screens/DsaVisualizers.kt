package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dsa.BstNodeSnapshot
import com.example.dsa.BstTraversalType
import com.example.dsa.SongRecord
import com.example.dsa.SortAlgorithm
import com.example.dsa.SortField
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintEmerald
import com.example.viewmodel.SoniqUiState
import kotlinx.coroutines.delay

@Composable
fun DoublyLinkedListVisualizer(
    uiState: SoniqUiState,
    animSpeed: Float,
    onInsertBegin: (Int) -> Unit,
    onInsertEnd: (Int) -> Unit,
    onDeleteTail: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onReverse: () -> Unit,
    onTraverse: (Boolean) -> Unit
) {
    val songMap = remember(uiState.songs) { uiState.songs.associateBy { it.id } }
    var highlightIdx by remember { mutableIntStateOf(-1) }
    var traversalDirection by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(traversalDirection, uiState.dllNodes.size) {
        val fwd = traversalDirection ?: return@LaunchedEffect
        val nodes = uiState.dllNodes
        if (nodes.isEmpty()) {
            traversalDirection = null
            return@LaunchedEffect
        }
        val stepDelay = (520L / animSpeed.coerceAtLeast(0.4f)).toLong()
        val indices = if (fwd) nodes.indices else nodes.indices.reversed()
        for (i in indices) {
            highlightIdx = i
            delay(stepDelay)
        }
        delay(400L)
        highlightIdx = -1
        traversalDirection = null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal Linked List Diagram
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "HEAD ⇄ TAIL Doubly Linked Nodes (${uiState.dllNodes.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.dllNodes.isEmpty()) {
                    Text(
                        text = "HEAD → NULL  (empty playlist)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PointerCap("NULL")
                        uiState.dllNodes.forEachIndexed { idx, node ->
                            val song = songMap[node.songId]
                            val isActive = idx == highlightIdx
                            val borderColor by animateColorAsState(
                                targetValue = when {
                                    isActive -> AmberGold
                                    node.isCurrent -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline
                                },
                                animationSpec = tween(220),
                                label = "dll_border"
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (node.isHead) MiniTag("HEAD", MaterialTheme.colorScheme.primary)
                                    if (node.isCurrent) MiniTag("CURR", MintEmerald)
                                    if (node.isTail) MiniTag("TAIL", AmberGold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Column(
                                    modifier = Modifier
                                        .width(134.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (node.isCurrent || isActive)
                                                MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .border(if (node.isCurrent || isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(12.dp))
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "${node.address} · #${node.songId}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = song?.title ?: "Song #${node.songId}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "prev: ${node.prevAddress}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGold
                                    )
                                    Text(
                                        text = "next: ${node.nextAddress}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (idx < uiState.dllNodes.lastIndex) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "prev and next link",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(22.dp)
                                )
                            }
                        }
                        PointerCap("NULL")
                    }
                }
            }
        }

        // Interactive DLL Actions
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val pickSong = uiState.songs.firstOrNull { s -> uiState.dllNodes.none { it.songId == s.id } } ?: uiState.songs.firstOrNull()
            OutlinedButton(
                onClick = { pickSong?.let { onInsertBegin(it.id) } },
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text("+ Head", style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = { pickSong?.let { onInsertEnd(it.id) } },
                modifier = Modifier
                    .weight(1f)
                    .testTag("dll_insert_tail_button"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text("+ Tail", style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = onDeleteTail,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Text("Del Tail", color = CoralRose, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPrev, modifier = Modifier.weight(1f)) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Prev")
            }
            OutlinedButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                Text("Next")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp))
            }
            OutlinedButton(onClick = onReverse, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.SwapVert, null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(2.dp))
                Text("Rev")
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    onTraverse(true)
                    traversalDirection = true
                },
                modifier = Modifier.weight(1f)
            ) { Text("Animate Forward →") }
            OutlinedButton(
                onClick = {
                    onTraverse(false)
                    traversalDirection = false
                },
                modifier = Modifier.weight(1f)
            ) { Text("← Animate Backward") }
        }
    }
}

@Composable
fun QueueVisualizer(
    uiState: SoniqUiState,
    onEnqueue: (Int) -> Unit,
    onDequeue: () -> Unit,
    onPeek: () -> Unit,
    onClear: () -> Unit
) {
    val songMap = remember(uiState.songs) { uiState.songs.associateBy { it.id } }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "FIFO Queue · ${uiState.queueNodes.size} / 40 slots",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.queueNodes.isEmpty()) {
                    Text(
                        text = "FRONT → NULL  |  REAR → NULL (empty)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        uiState.queueNodes.forEachIndexed { idx, node ->
                            val song = songMap[node.songId]
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (node.isFront) MiniTag("FRONT", MaterialTheme.colorScheme.primary)
                                    if (node.isRear) MiniTag("REAR", AmberGold)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Column(
                                    modifier = Modifier
                                        .width(118.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (node.isFront) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .border(
                                            1.5.dp,
                                            when {
                                                node.isFront -> MaterialTheme.colorScheme.primary
                                                node.isRear -> AmberGold
                                                else -> MaterialTheme.colorScheme.outline
                                            },
                                            RoundedCornerShape(12.dp)
                                        )
                                        .padding(10.dp)
                                ) {
                                    Text(node.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = song?.title ?: "#${node.songId}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("next: ${node.nextAddress}", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                                }
                            }
                            if (idx < uiState.queueNodes.lastIndex) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val next = uiState.songs.randomOrNull()
                    if (next != null) onEnqueue(next.id)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("queue_enqueue_button")
            ) { Text("Enqueue") }
            OutlinedButton(onClick = onDequeue, modifier = Modifier.weight(1f)) { Text("Dequeue") }
            OutlinedButton(onClick = onPeek) { Text("Peek") }
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear queue", tint = CoralRose)
            }
        }
    }
}

@Composable
fun StackVisualizer(
    uiState: SoniqUiState,
    onPushSample: () -> Unit,
    onPopHistory: () -> Unit,
    onPeekHistory: () -> Unit,
    onClearHistory: () -> Unit,
    onUndo: () -> Unit
) {
    var showUndoStack by remember { mutableStateOf(false) }
    val songMap = remember(uiState.songs) { uiState.songs.associateBy { it.id } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !showUndoStack,
                onClick = { showUndoStack = false },
                label = { Text("History Stack (${uiState.historyStackNodes.size})") }
            )
            FilterChip(
                selected = showUndoStack,
                onClick = { showUndoStack = true },
                label = { Text("Undo Stack (${uiState.undoStackNodes.size})") }
            )
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (showUndoStack) "LIFO Edit Undo Stack" else "LIFO Playback History Stack",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                val isEmpty = if (showUndoStack) uiState.undoStackNodes.isEmpty() else uiState.historyStackNodes.isEmpty()
                if (isEmpty) {
                    Text(
                        text = "TOP → NULL (stack empty)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else if (!showUndoStack) {
                    uiState.historyStackNodes.take(7).forEach { node ->
                        val song = songMap[node.value]
                        StackBlockRow(
                            isTop = node.isTop,
                            title = song?.title ?: "Song #${node.value}",
                            subtitle = "${node.address} · next: ${node.nextAddress}"
                        )
                    }
                } else {
                    uiState.undoStackNodes.take(7).forEach { node ->
                        StackBlockRow(
                            isTop = node.isTop,
                            title = node.value.label,
                            subtitle = "${node.address} · next: ${node.nextAddress}"
                        )
                    }
                }
            }
        }

        if (!showUndoStack) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onPushSample, modifier = Modifier.weight(1f)) { Text("Push Song") }
                OutlinedButton(onClick = onPopHistory, modifier = Modifier.weight(1f)) { Text("Pop & Play") }
                OutlinedButton(onClick = onPeekHistory) { Text("Peek") }
                IconButton(onClick = onClearHistory) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Clear history", tint = CoralRose)
                }
            }
        } else {
            Button(onClick = onUndo, modifier = Modifier.fillMaxWidth()) {
                Text("Pop & Undo Last Playlist Edit")
            }
        }
    }
}

@Composable
private fun StackBlockRow(isTop: Boolean, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isTop) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = if (isTop) 2.dp else 1.dp,
                color = if (isTop) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isTop) MiniTag("← TOP", AmberGold)
    }
}

@Composable
fun ArraySortVisualizer(
    uiState: SoniqUiState,
    animSpeed: Float,
    onRunSort: (SortField, SortAlgorithm, Boolean) -> Unit
) {
    val songMap = remember(uiState.songs) { uiState.songs.associateBy { it.id } }
    val frames = uiState.sortFrames
    var frameIdx by remember(frames) { mutableIntStateOf(0) }
    var isPlayingAnim by remember(frames) { mutableStateOf(false) }

    LaunchedEffect(isPlayingAnim, frameIdx, frames, animSpeed) {
        if (isPlayingAnim && frames.isNotEmpty()) {
            if (frameIdx < frames.lastIndex) {
                delay((420L / animSpeed.coerceAtLeast(0.4f)).toLong())
                frameIdx++
            } else {
                isPlayingAnim = false
            }
        }
    }

    val currentFrame = frames.getOrNull(frameIdx.coerceIn(0, (frames.size - 1).coerceAtLeast(0)))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Controls for choosing field & algorithm
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SortField.entries.forEach { field ->
                FilterChip(
                    selected = uiState.sortField == field,
                    onClick = { onRunSort(field, uiState.sortAlgorithm, uiState.sortAscending) },
                    label = { Text(field.label) }
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SortAlgorithm.entries.forEach { algo ->
                FilterChip(
                    selected = uiState.sortAlgorithm == algo,
                    onClick = { onRunSort(uiState.sortField, algo, uiState.sortAscending) },
                    label = { Text(algo.label) }
                )
            }
        }

        // Visual Array Bars
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Step ${frameIdx + 1}/${frames.size.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Comps: ${currentFrame?.comparisons ?: 0} · Moves: ${currentFrame?.moves ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberGold
                    )
                }
                if (currentFrame != null) {
                    val maxDur = uiState.songs.maxOfOrNull { it.durationMs }?.coerceAtLeast(1L) ?: 1L
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        currentFrame.arrayIds.forEachIndexed { idx, sid ->
                            val song = songMap[sid]
                            val valueFrac = when (uiState.sortField) {
                                SortField.DURATION -> ((song?.durationMs ?: 1000L).toFloat() / maxDur.toFloat())
                                SortField.TITLE -> {
                                    val c = (song?.title?.firstOrNull()?.uppercaseChar()?.code ?: 65) - 64
                                    (c.toFloat() / 26f)
                                }
                                SortField.ARTIST -> {
                                    val c = (song?.artist?.firstOrNull()?.uppercaseChar()?.code ?: 65) - 64
                                    (c.toFloat() / 26f)
                                }
                            }.coerceIn(0.22f, 1f)

                            val barColor = when {
                                currentFrame.comparingIndices?.first == idx || currentFrame.comparingIndices?.second == idx -> AmberGold
                                currentFrame.activeIndex == idx -> CoralRose
                                idx in currentFrame.sortedIndices -> MintEmerald
                                else -> MaterialTheme.colorScheme.primary
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((112f * valueFrac).dp)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(barColor)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "[${idx}]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = song?.title?.take(4) ?: "#$sid",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text(
                        text = currentFrame.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Step Playback Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (frameIdx >= frames.lastIndex) frameIdx = 0
                    isPlayingAnim = !isPlayingAnim
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("array_play_sort_button")
            ) {
                Icon(if (isPlayingAnim) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (isPlayingAnim) "Pause" else "Animate")
            }
            OutlinedButton(
                onClick = {
                    isPlayingAnim = false
                    if (frameIdx < frames.lastIndex) frameIdx++
                }
            ) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Next step", modifier = Modifier.size(18.dp))
                Text("Step")
            }
            IconButton(onClick = {
                isPlayingAnim = false
                frameIdx = 0
            }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset animation")
            }
        }
    }
}

@Composable
fun BstVisualizer(
    uiState: SoniqUiState,
    onSearch: (String) -> Unit,
    onTraverse: (BstTraversalType) -> Unit,
    onRebuild: () -> Unit,
    onDeleteDemoNode: (Int) -> Unit
) {
    var query by remember { mutableStateOf("Aurora") }
    val nodes = uiState.bstNodes
    val searchResult = uiState.lastBstSearch
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Search box
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Exact Song Title") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("bst_search_input")
            )
            Button(
                onClick = { onSearch(query) },
                modifier = Modifier
                    .height(54.dp)
                    .testTag("bst_search_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = "Search BST")
            }
        }

        // Interactive Tree Canvas
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BST (${nodes.size} nodes · Title + ID key)",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor
                    )
                    Text(
                        text = "Rebuild",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRebuild)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                if (nodes.isEmpty()) {
                    Text("BST is empty.", modifier = Modifier.padding(24.dp))
                } else {
                    val maxDepth = (nodes.maxOfOrNull { it.depth } ?: 0).coerceAtLeast(1)
                    val nodeByAddr = nodes.associateBy { it.address }
                    val canvasHeight = (92 + maxDepth * 64).coerceIn(220, 380).dp

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(canvasHeight)
                    ) {
                        val w = size.width
                        val padX = 28.dp.toPx()
                        val padY = 28.dp.toPx()
                        val usableW = (w - padX * 2).coerceAtLeast(1f)
                        val usableH = (size.height - padY * 2).coerceAtLeast(1f)

                        fun centerOf(n: BstNodeSnapshot): Offset = Offset(
                            x = padX + n.xFraction * usableW,
                            y = padY + (n.depth.toFloat() / maxDepth.toFloat()) * usableH
                        )

                        // Draw edges first
                        nodes.forEach { n ->
                            val p = n.parentAddress?.let { nodeByAddr[it] }
                            if (p != null) {
                                val visitedBoth = searchResult != null &&
                                    n.address in searchResult.visitedAddresses &&
                                    p.address in searchResult.visitedAddresses
                                drawLine(
                                    color = if (visitedBoth) AmberGold else outlineColor,
                                    start = centerOf(p),
                                    end = centerOf(n),
                                    strokeWidth = if (visitedBoth) 3.5.dp.toPx() else 1.8.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }

                        // Draw nodes
                        nodes.forEach { n ->
                            val c = centerOf(n)
                            val isFound = searchResult != null && n.songId in searchResult.foundSongIds
                            val isVisited = searchResult != null && n.address in searchResult.visitedAddresses
                            val radius = if (isFound) 18.dp.toPx() else 15.dp.toPx()
                            val fill = when {
                                isFound -> MintEmerald
                                isVisited -> AmberGold.copy(alpha = 0.28f)
                                n.isDuplicateTitle -> CoralRose.copy(alpha = 0.28f)
                                else -> surfaceHigh
                            }
                            val stroke = when {
                                isFound -> MintEmerald
                                isVisited -> AmberGold
                                n.isDuplicateTitle -> CoralRose
                                else -> primaryColor
                            }
                            drawCircle(color = fill, radius = radius, center = c)
                            drawCircle(color = stroke, radius = radius, center = c, style = Stroke(width = 2.dp.toPx()))
                        }
                    }

                    // Legend + clickable nodes list with delete option
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendDot(MintEmerald, "Match")
                        LegendDot(AmberGold, "Visited")
                        LegendDot(CoralRose, "Duplicate Title")
                    }
                }
            }
        }

        // Traversal controls
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BstTraversalType.entries.forEach { type ->
                FilterChip(
                    selected = uiState.lastBstTraversalType == type && uiState.lastBstTraversalOrder.isNotEmpty(),
                    onClick = { onTraverse(type) },
                    label = { Text(type.label) }
                )
            }
        }

        if (uiState.lastBstTraversalOrder.isNotEmpty()) {
            val map = remember(uiState.songs) { uiState.songs.associateBy { it.id } }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${uiState.lastBstTraversalType.label}: " +
                        uiState.lastBstTraversalOrder.joinToString(" → ") { map[it]?.title ?: "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        // Compact Node Chip List for deleting a node to demonstrate BST Delete
        if (nodes.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                nodes.forEach { node ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onDeleteDemoNode(node.songId) }
                    ) {
                        Text(
                            text = "× ${node.title.take(10)} #${node.songId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (node.isDuplicateTitle) CoralRose else onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniTag(label: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.2f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun PointerCap(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
