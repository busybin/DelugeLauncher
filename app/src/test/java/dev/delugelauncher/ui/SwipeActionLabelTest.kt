// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui

import dev.delugelauncher.R
import dev.delugelauncher.data.EntryKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The settings rows for swipe up/down must name every built-in choice their picker can
 * store. A sentinel missing here falls through to the app-name lookup, finds nothing,
 * and the row reads as "none" while the gesture itself is the built-in (#225).
 */
class SwipeActionLabelTest {

    @Test
    fun `every swipe-up built-in has its word`() {
        assertEquals(R.string.swipe_up_app_list, swipeBuiltinLabelRes(EntryKeys.APP_LIST))
        assertEquals(R.string.swipe_up_recents, swipeBuiltinLabelRes(EntryKeys.RECENTS))
        assertEquals(R.string.corner_action_assistant, swipeBuiltinLabelRes(EntryKeys.ASSISTANT))
    }

    @Test
    fun `open notifications has its word`() {
        assertEquals(
            R.string.swipe_down_notifications,
            swipeBuiltinLabelRes(EntryKeys.NOTIFICATIONS),
        )
    }

    @Test
    fun `an app key and nothing have no built-in word`() {
        assertNull(swipeBuiltinLabelRes("com.example.alpha/.Main"))
        assertNull(swipeBuiltinLabelRes(null))
        assertNull(swipeBuiltinLabelRes(EntryKeys.NOTHING))
    }
}
