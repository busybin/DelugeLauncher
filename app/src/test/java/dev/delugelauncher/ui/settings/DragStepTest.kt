// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class DragStepTest {

    private val order = listOf("a", "b", "c", "d")
    private val rowPx = 100f

    @Test
    fun `less than half a row moves nothing`() {
        val step = dragStep(order, 1, 49f, rowPx)
        assertEquals(order, step.order)
        assertEquals(1, step.index)
        assertEquals(49f, step.offsetPx, 0.01f)
    }

    @Test
    fun `past half a row swaps with the neighbour and keeps the rest of the offset`() {
        val step = dragStep(order, 1, 120f, rowPx)
        assertEquals(listOf("a", "c", "b", "d"), step.order)
        assertEquals(2, step.index)
        assertEquals(20f, step.offsetPx, 0.01f)
    }

    @Test
    fun `a fast drag moves several rows at once`() {
        val step = dragStep(order, 3, -260f, rowPx)
        assertEquals(listOf("d", "a", "b", "c"), step.order)
        assertEquals(0, step.index)
        assertEquals(40f, step.offsetPx, 0.01f)
    }

    @Test
    fun `dragging past either end stops at it`() {
        val top = dragStep(order, 1, -900f, rowPx)
        assertEquals(listOf("b", "a", "c", "d"), top.order)
        assertEquals(0, top.index)
        assertEquals(-800f, top.offsetPx, 0.01f)

        val bottom = dragStep(order, 1, 900f, rowPx)
        assertEquals(listOf("a", "c", "d", "b"), bottom.order)
        assertEquals(3, bottom.index)
    }

    @Test
    fun `a nonsense row height or index is left alone`() {
        assertEquals(order, dragStep(order, 1, 500f, 0f).order)
        assertEquals(order, dragStep(order, 9, 500f, rowPx).order)
    }
}
