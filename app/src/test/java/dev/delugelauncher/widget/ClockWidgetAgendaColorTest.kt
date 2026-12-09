// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockWidgetAgendaColorTest {

    @Test
    fun `an RGB-only calendar color gains an opaque alpha`() {
        assertEquals(
            0xFFFF8800.toInt(),
            ClockWidgetAgenda.displayColor(0x00FF8800),
        )
    }

    @Test
    fun `a translucent calendar color keeps its alpha`() {
        assertEquals(
            0x80FF8800.toInt(),
            ClockWidgetAgenda.displayColor(0x80FF8800.toInt()),
        )
    }

    @Test
    fun `an opaque calendar color is untouched`() {
        assertEquals(
            0xFF112233.toInt(),
            ClockWidgetAgenda.displayColor(0xFF112233.toInt()),
        )
    }

    @Test
    fun `the invalid zero color becomes opaque black rather than invisible`() {
        assertEquals(0xFF000000.toInt(), ClockWidgetAgenda.displayColor(0))
    }
}
