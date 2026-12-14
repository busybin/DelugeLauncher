// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.settings

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.foundation.layout.heightIn
import dev.delugelauncher.ui.common.DelugeIcons

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.delugelauncher.R
import dev.delugelauncher.data.HapticFeedback
import dev.delugelauncher.service.HapticUtil
import kotlin.math.roundToInt

val REORDER_ROW_HEIGHT = 60.dp

private fun List<String>.moved(from: Int, to: Int): List<String> =
    toMutableList().apply { add(to, removeAt(from)) }

internal data class DragStep(val order: List<String>, val index: Int, val offsetPx: Float)

internal fun dragStep(order: List<String>, from: Int, offsetPx: Float, rowPx: Float): DragStep {
    if (from !in order.indices || rowPx <= 0f) return DragStep(order, from, offsetPx)
    val shift = (offsetPx / rowPx).roundToInt()
    val to = (from + shift).coerceIn(0, order.lastIndex)
    if (to == from) return DragStep(order, from, offsetPx)
    val moved = order.toMutableList().apply { add(to, removeAt(from)) }
    return DragStep(moved, to, offsetPx - (to - from) * rowPx)
}

@Composable
fun ReorderableRows(
    keys: List<String>,
    hapticFeedback: HapticFeedback,
    onReorder: (List<String>) -> Unit,
    row: @Composable RowScope.(key: String) -> Unit,
) {
    val view = LocalView.current
    val rowPx = with(LocalDensity.current) { REORDER_ROW_HEIGHT.toPx() }
    val moveUpLabel = stringResource(R.string.widget_move_up)
    val moveDownLabel = stringResource(R.string.widget_move_down)

    var order by remember(keys) { mutableStateOf(keys) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    fun start(key: String) {
        if (draggingIndex != -1) return
        val at = order.indexOf(key)
        if (at < 0) return
        HapticUtil.tick(view, hapticFeedback)
        draggingIndex = at
        dragOffset = 0f
    }

    fun drag(amount: Float) {
        if (draggingIndex < 0) return
        dragOffset += amount
        val step = dragStep(order, draggingIndex, dragOffset, rowPx)
        if (step.index != draggingIndex) HapticUtil.tick(view, hapticFeedback)
        order = step.order
        draggingIndex = step.index
        dragOffset = step.offsetPx
    }

    fun end(commit: Boolean) {
        if (commit && draggingIndex >= 0) onReorder(order)
        draggingIndex = -1
        dragOffset = 0f
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        order.forEachIndexed { index, key ->
            key(key) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = REORDER_ROW_HEIGHT)
                        .zIndex(if (draggingIndex == index) 1f else 0f)
                        .graphicsLayer {
                            if (draggingIndex == index) {
                                translationY = dragOffset
                                alpha = 0.9f
                            }
                        }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .semantics {
                                customActions = listOfNotNull(
                                    if (index > 0) {
                                        CustomAccessibilityAction(moveUpLabel) {
                                            onReorder(order.moved(index, index - 1)); true
                                        }
                                    } else {
                                        null
                                    },
                                    if (index < order.lastIndex) {
                                        CustomAccessibilityAction(moveDownLabel) {
                                            onReorder(order.moved(index, index + 1)); true
                                        }
                                    } else {
                                        null
                                    },
                                )
                            }
                            .pointerInput(key) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { start(key) },
                                    onDragEnd = { end(commit = true) },
                                    onDragCancel = { end(commit = false) },
                                ) { change, amount ->
                                    change.consume()
                                    drag(amount.y)
                                }
                            },
                    ) {
                        row(key)
                    }
                    Icon(
                        DelugeIcons.DragHandle,
                        contentDescription = stringResource(R.string.home_drag_handle),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(48.dp)
                            .pointerInput(key) {
                                detectDragGestures(
                                    onDragStart = { start(key) },
                                    onDragEnd = { end(commit = true) },
                                    onDragCancel = { end(commit = false) },
                                ) { change, amount ->
                                    change.consume()
                                    drag(amount.y)
                                }
                            },
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            }
        }
    }
}
