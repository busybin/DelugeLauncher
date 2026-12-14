// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.common

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IconImageBytesTest {

    @Test
    fun `an svg is recognised by its tag`() {
        assertTrue(looksLikeSvg("<svg xmlns=\"http://www.w3.org/2000/svg\"></svg>".toByteArray()))
        assertTrue(looksLikeSvg("<?xml version=\"1.0\"?>\n<SVG width=\"1\"></SVG>".toByteArray()))
        assertFalse(looksLikeSvg(byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47)))
        assertFalse(looksLikeSvg(ByteArray(0)))
    }

    @Test
    fun `the tag is found past binary junk, and only within the sniffed head`() {
        val junk = ByteArray(2000) { 0x00 }
        val svg = "<svg></svg>".toByteArray()
        assertTrue(looksLikeSvg(junk + svg))
        assertFalse(looksLikeSvg(junk + junk + junk + svg))
    }

    @Test
    fun `a stream under the cap is read whole`() {
        val data = ByteArray(100_000) { (it % 251).toByte() }
        assertEquals(data.toList(), readIconBytes(ByteArrayInputStream(data))?.toList())
    }

    @Test
    fun `a stream past the cap gives up`() {
        assertNull(readIconBytes(ByteArrayInputStream(ByteArray(101)), maxBytes = 100))
        assertEquals(100, readIconBytes(ByteArrayInputStream(ByteArray(100)), maxBytes = 100)?.size)
    }
}
