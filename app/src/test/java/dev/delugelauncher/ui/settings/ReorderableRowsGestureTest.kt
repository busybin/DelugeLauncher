// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import dev.delugelauncher.data.HapticFeedback
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ReorderableRowsGestureTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aLongPressDragOnTheRowItselfMovesItAndCommitsTheNewOrder() {
        val commits = mutableListOf<List<String>>()
        compose.setContent {
            ReorderableRows(
                keys = listOf("a", "b", "c"),
                hapticFeedback = HapticFeedback.OFF,
                onReorder = { commits += it },
            ) { key ->
                Text(key, modifier = Modifier.fillMaxWidth().testTag("row_$key"))
            }
        }

        compose.onNodeWithTag("row_a").performTouchInput {
            down(center)
            advanceEventTime(700)
            moveBy(Offset(0f, 120f))
            moveBy(Offset(0f, 120f))
            up()
        }
        compose.waitForIdle()

        assertEquals(listOf(listOf("b", "a", "c")), commits)
    }

    @Test
    fun aCancelledDragLeavesTheOrderAlone() {
        val commits = mutableListOf<List<String>>()
        compose.setContent {
            ReorderableRows(
                keys = listOf("a", "b", "c"),
                hapticFeedback = HapticFeedback.OFF,
                onReorder = { commits += it },
            ) { key ->
                Text(key, modifier = Modifier.fillMaxWidth().testTag("row_$key"))
            }
        }

        compose.onNodeWithTag("row_a").performTouchInput {
            down(center)
            advanceEventTime(700)
            moveBy(Offset(0f, 240f))
            cancel()
        }
        compose.waitForIdle()

        assertEquals(emptyList<List<String>>(), commits)
    }
}
