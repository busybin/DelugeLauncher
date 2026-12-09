// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A pull down that was never configured has to keep doing what it always did, and "nothing"
 * has to be storable without also being readable as "unset".
 *
 * The distinction is what lets a pull that does nothing stay that way across an upgrade: the
 * stored word is [EntryKeys.NOTHING], while a missing value means the notifications.
 */
class SwipeDownActionTest {

    @Test
    fun `nothing stored keeps pulling the notifications`() {
        assertEquals(EntryKeys.NOTIFICATIONS, swipeDownFrom(null))
    }

    @Test
    fun `the stored word for nothing reads back as no action`() {
        assertNull(swipeDownFrom(EntryKeys.NOTHING))
    }

    @Test
    fun `an app key is handed back as itself`() {
        assertEquals("com.example.app", swipeDownFrom("com.example.app"))
    }

    @Test
    fun `the up pull word stored downstairs reads as the default`() {
        // Only a hand-edited backup can put APP_LIST in this slot; the down dispatch has
        // no verb for it, so it must read as the notifications it would otherwise
        // silently swallow while announcing the app list.
        assertEquals(EntryKeys.NOTIFICATIONS, swipeDownFrom(EntryKeys.APP_LIST))
    }

    @Test
    fun `an app whose key happens to be a built-in word still reads back as itself`() {
        // Only NOTHING is special on the way back; the other three are ordinary keys here,
        // which is what lets the notifications be stored explicitly rather than inferred.
        assertEquals(EntryKeys.RECENTS, swipeDownFrom(EntryKeys.RECENTS))
        assertEquals(EntryKeys.ASSISTANT, swipeDownFrom(EntryKeys.ASSISTANT))
        assertEquals(EntryKeys.NOTIFICATIONS, swipeDownFrom(EntryKeys.NOTIFICATIONS))
    }

    @Test
    fun `round trip through the stored form is stable`() {
        // What the setter writes for each choice has to read back as that same choice; the
        // two that map to a different stored word are the pair that could drift.
        assertEquals(null, swipeDownFrom(EntryKeys.NOTHING))
        assertEquals(EntryKeys.NOTIFICATIONS, swipeDownFrom(null))
    }
}
