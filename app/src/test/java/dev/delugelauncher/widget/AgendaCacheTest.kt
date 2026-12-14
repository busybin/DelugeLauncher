// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AgendaCacheTest {

    @Test
    fun `a fresh answer stands for the whole ttl`() {
        assertFalse(ClockWidgetAgenda.isStale(setOf(1L), cachedAt = 1_000L, now = 1_000L, ttlMs = 30_000L))
        assertFalse(ClockWidgetAgenda.isStale(setOf(1L), cachedAt = 1_000L, now = 30_999L, ttlMs = 30_000L))
    }

    @Test
    fun `an old answer is asked again`() {
        assertTrue(ClockWidgetAgenda.isStale(setOf(1L), cachedAt = 1_000L, now = 31_000L, ttlMs = 30_000L))
    }

    @Test
    fun `a failed read is never cached`() {
        assertTrue(ClockWidgetAgenda.isStale(null, cachedAt = 1_000L, now = 1_000L, ttlMs = 30_000L))
    }

    @Test
    fun `a clock that went backwards is not trusted`() {
        assertTrue(ClockWidgetAgenda.isStale(setOf(1L), cachedAt = 5_000L, now = 1_000L, ttlMs = 30_000L))
    }
}
