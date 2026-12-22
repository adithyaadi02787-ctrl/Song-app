package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dsa.BstTraversalType
import com.example.dsa.DsaType
import com.example.dsa.OperationTrace
import com.example.dsa.SortAlgorithm
import com.example.dsa.SortField
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.MintEmerald
import com.example.viewmodel.SoniqUiState

@Composable
fun DsaLabScreen(
    uiState: SoniqUiState,
    animSpeed: Float,
    onSelectDsaTab: (DsaType) -> Unit,
    onDllInsertBegin: (Int) -> Unit,
    onDllInsertEnd: (Int) -> Unit,
    onDllDeleteTail: () -> Unit,
    onDllPrev: () -> Unit,
    onDllNext: () -> Unit,
    onDllReverse: () -> Unit,
    onDllTraverse: (Boolean) -> Unit,
    onQueueEnqueue: (Int) -> Unit,
    onQueueDequeue: () -> Unit,
    onQueuePeek: () -> Unit,
    onQueueClear: () -> Unit,
    onStackPushSample: () -> Unit,
    onStackPopHistory: () -> Unit,
    onStackPeekHistory: () -> Unit,
    onStackClearHistory: () -> Unit,
    onUndo: () -> Unit,
    onRunSort: (SortField, SortAlgorithm, Boolean) -> Unit,
    onBstSearch: (String) -> Unit,
    onBstTraverse: (BstTraversalType) -> Unit,
    onBstRebuild: () -> Unit,
    onBstDeleteDemo: (Int) -> Unit,
    onStartPresentation: () -> Unit,
    contentPadding: PaddingValues
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DSA Laboratory",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Live structures wired directly to SONIQ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onStartPresentation)
                        .testTag("dsa_lab_presentation_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("10-Step", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // 5 Visualizer Selector Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DsaType.entries.forEach { tab ->
                    FilterChip(
                        selected = uiState.selectedDsaTab == tab,
                        onClick = { onSelectDsaTab(tab) },
                        label = { Text(tab.shortLabel) },
                        modifier = Modifier.testTag("dsa_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        // Active Interactive Visualizer
        item {
            when (uiState.selectedDsaTab) {
                DsaType.DOUBLY_LINKED_LIST -> DoublyLinkedListVisualizer(
                    uiState = uiState,
                    animSpeed = animSpeed,
                    onInsertBegin = onDllInsertBegin,
                    onInsertEnd = onDllInsertEnd,
                    onDeleteTail = onDllDeleteTail,
                    onPrev = onDllPrev,
                    onNext = onDllNext,
                    onReverse = onDllReverse,
                    onTraverse = onDllTraverse
                )
                DsaType.QUEUE -> QueueVisualizer(
                    uiState = uiState,
                    onEnqueue = onQueueEnqueue,
                    onDequeue = onQueueDequeue,
                    onPeek = onQueuePeek,
                    onClear = onQueueClear
                )
                DsaType.STACK -> StackVisualizer(
                    uiState = uiState,
                    onPushSample = onStackPushSample,
                    onPopHistory = onStackPopHistory,
                    onPeekHistory = onStackPeekHistory,
                    onClearHistory = onStackClearHistory,
                    onUndo = onUndo
                )
                DsaType.ARRAY_SORT -> ArraySortVisualizer(
                    uiState = uiState,
                    animSpeed = animSpeed,
                    onRunSort = onRunSort
                )
                DsaType.BST -> BstVisualizer(
                    uiState = uiState,
                    onSearch = onBstSearch,
                    onTraverse = onBstTraverse,
                    onRebuild = onBstRebuild,
                    onDeleteDemoNode = onBstDeleteDemo
                )
            }
        }

        // Live Algorithm Inspector Card
        uiState.latestTrace?.let { trace ->
            item {
                LiveAlgorithmInspectorCard(trace = trace)
            }
        }

        // Recent Trace History
        if (uiState.traceLog.size > 1) {
            item {
                Text(
                    text = "Recent Engine Trace (${uiState.traceLog.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            items(uiState.traceLog.drop(1).take(6), key = { it.id }) { trace ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trace.operationName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${trace.cFunction} · ${trace.dataStructure.shortLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = trace.timeComplexity,
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveAlgorithmInspectorCard(trace: OperationTrace) {
    var showCode by remember { mutableStateOf(false) }
    val statusColor = if (trace.isSuccess) MintEmerald else CoralRose
    val microSec = "%.1f µs".format(trace.executionNanos / 1000.0)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_algorithm_inspector")
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE ALGORITHM INSPECTOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = microSec,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberGold
                )
            }
            Text(
                text = trace.operationName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = trace.cFunction,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                color = AmberGold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricChip("Time: ${trace.timeComplexity}", MaterialTheme.colorScheme.primary)
                MetricChip("Space: ${trace.spaceComplexity}", AmberGold)
            }

            Text(
                text = "Input: ${trace.inputSummary}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Result: ${trace.resultSummary}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = statusColor
            )

            // Before / After snapshot
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "BEFORE: ${trace.beforeSnapshot}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "AFTER:  ${trace.afterSnapshot}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Steps
            trace.steps.forEachIndexed { i, step ->
                Text(
                    text = "${i + 1}. $step",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Collapsible C11 reference code
            if (trace.cCodeSnippet.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { showCode = !showCode }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Code, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Equivalent C11 Implementation", style = MaterialTheme.typography.labelLarge)
                    }
                    Icon(
                        if (showCode) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null
                    )
                }
                AnimatedVisibility(visible = showCode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = trace.cCodeSnippet,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
