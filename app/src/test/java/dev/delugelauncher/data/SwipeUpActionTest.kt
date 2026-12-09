// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The app list used to be the only thing a push up could do, and it lived in an on/off switch.
 * That switch is still the stored form of "open the list", so a phone set up before the picker
 * existed has to keep doing exactly what it did (#194).
 */
class SwipeUpActionTest {

    @Test
    fun `a phone that opted into the list keeps opening it`() {
        assertEquals(EntryKeys.APP_LIST, swipeUpFrom(stored = null, opensList = true))
    }

    @Test
    fun `a phone that never opted in keeps doing nothing`() {
        assertNull(swipeUpFrom(stored = null, opensList = false))
    }

    @Test
    fun `a stored choice wins over the old switch`() {
        // Both directions, because the setter clears the key for the list and writes it for
        // everything else; a stale switch value must not be able to override the key.
        assertEquals(EntryKeys.RECENTS, swipeUpFrom(EntryKeys.RECENTS, opensList = true))
        assertEquals(EntryKeys.ASSISTANT, swipeUpFrom(EntryKeys.ASSISTANT, opensList = true))
        assertEquals("com.example.app", swipeUpFrom("com.example.app", opensList = false))
    }

    @Test
    fun `nothing is storable and reads back as nothing`() {
        // The downward pull has a NOTHING word because its usual job is not "do nothing".
        // Upward, "nothing" is simply the absence of a key, and that has to survive a write.
        assertEquals(EntryKeys.NOTHING, swipeUpFrom(EntryKeys.NOTHING, opensList = false))
    }

    @Test
    fun `the down pull word stored upstairs reads as unset`() {
        // Only a hand-edited backup can put NOTIFICATIONS in this slot; the up dispatch
        // has no verb for it, so it falls back to the old switch instead of announcing
        // notifications the gesture would never run.
        assertNull(swipeUpFrom(EntryKeys.NOTIFICATIONS, opensList = false))
        assertEquals(EntryKeys.APP_LIST, swipeUpFrom(EntryKeys.NOTIFICATIONS, opensList = true))
    }
}
