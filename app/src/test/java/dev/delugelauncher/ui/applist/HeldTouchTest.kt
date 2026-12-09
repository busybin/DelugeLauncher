// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import org.junit.Assert.assertEquals
import org.junit.Test

class HeldTouchTest {
    private val slop = 10f

    @Test
    fun `a still finger that lifts is a tap for the widget`() {
        assertEquals(HeldTouch.TAP, heldTouch(pressed = false, travelPx = 2f, slopPx = slop))
    }

    @Test
    fun `travel wins over the lift, so a flick is still a scrub`() {
        assertEquals(HeldTouch.SCRUB, heldTouch(pressed = false, travelPx = 12f, slopPx = slop))
    }

    @Test
    fun `travel while still down is a scrub too`() {
        assertEquals(HeldTouch.SCRUB, heldTouch(pressed = true, travelPx = 12f, slopPx = slop))
    }

    @Test
    fun `a finger that has not decided yet keeps waiting`() {
        assertEquals(HeldTouch.WAITING, heldTouch(pressed = true, travelPx = slop, slopPx = slop))
    }
}
