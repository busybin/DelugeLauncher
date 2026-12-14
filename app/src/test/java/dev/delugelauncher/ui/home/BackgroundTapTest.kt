// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundTapTest {

    private fun decide(
        folderOpen: Boolean = false,
        doubleTapEnabled: Boolean = true,
        nowMs: Long = 1_000L,
        lastTapMs: Long = 0L,
        timeoutMs: Long = 300L,
    ) = backgroundTapDecision(folderOpen, doubleTapEnabled, nowMs, lastTapMs, timeoutMs)

    @Test
    fun `a first tap on bare wallpaper does nothing`() {
        assertEquals(BackgroundTap.Nothing, decide())
    }

    @Test
    fun `a first tap closes an open folder at once`() {
        assertEquals(BackgroundTap.CloseFolder, decide(folderOpen = true))
    }

    @Test
    fun `a second tap within the timeout locks`() {
        assertEquals(BackgroundTap.Lock, decide(nowMs = 1_200L, lastTapMs = 1_000L))
        assertEquals(BackgroundTap.Lock, decide(folderOpen = true, nowMs = 1_200L, lastTapMs = 1_000L))
    }

    @Test
    fun `a tap too late is a first tap again`() {
        assertEquals(BackgroundTap.Nothing, decide(nowMs = 1_400L, lastTapMs = 1_000L))
        assertEquals(BackgroundTap.CloseFolder, decide(folderOpen = true, nowMs = 1_400L, lastTapMs = 1_000L))
    }

    @Test
    fun `without a lock target there is no double tap`() {
        assertEquals(BackgroundTap.Nothing, decide(doubleTapEnabled = false, nowMs = 1_200L, lastTapMs = 1_000L))
    }

    @Test
    fun `a clock that went backwards is not a double tap`() {
        assertEquals(BackgroundTap.Nothing, decide(nowMs = 900L, lastTapMs = 1_000L))
    }
}
