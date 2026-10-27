// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Which letter a name files under when it starts with none.
 *
 * The English fallback is there so a phone whose apps name themselves in another script still
 * sorts somewhere useful. These are the cases where it must not apply.
 */
class FilingLetterTest {

    @Test
    fun `a chosen name starting with a digit files under hash, not the name it replaced`() {
        assertEquals('#', filingLetter("4PDA", renamed = true) { "ForPDA" })
    }

    @Test
    fun `an untouched name with no letter falls back to its english one`() {
        assertEquals('B', filingLetter("\u30d6\u30eb\u30fc", renamed = false) { "Blue" })
    }

    @Test
    fun `a name with no letter and no english name files under hash`() {
        assertEquals('#', filingLetter("\u30d6\u30eb\u30fc", renamed = false) { null })
    }

    @Test
    fun `a chosen name with a letter files under that letter`() {
        assertEquals('Q', filingLetter("Quad PDA", renamed = true) { "ForPDA" })
    }

    @Test
    fun `a japanese phone files kana under its own row, not under a romanization`() {
        assertEquals('\u3042', filingLetter("\u3042\u3093\u305a", renamed = false, japanese = true) { "Apricot" })
        assertEquals('\u304b', filingLetter("\u304c\u3063\u3053\u3046", renamed = false, japanese = true) { "School" })
        assertEquals('\u304b', filingLetter("\u30ab\u30e1\u30e9", renamed = false, japanese = true) { "Camera" })
        assertEquals('\u3042', filingLetter("\u3041\u3044", renamed = false, japanese = true) { null })
        assertEquals('\u3084', filingLetter("\u3086\u304d", renamed = false, japanese = true) { null })
        assertEquals('\u306f', filingLetter("\u30d6\u30eb\u30fc", renamed = false, japanese = true) { "Blue" })
        assertEquals('\u3042', filingLetter("\u30f4\u30a1\u30a4\u30aa\u30ea\u30f3", renamed = false, japanese = true) { null })
        assertEquals('\u3042', filingLetter("\u3094", renamed = false, japanese = true) { null })
    }

    @Test
    fun `a japanese phone files a kanji name under the kanji row`() {
        assertEquals(KANJI_HEADING, filingLetter("\u5929\u6c17", renamed = false, japanese = true) { "Weather" })
        assertEquals('\u6f22', filingLetter("\u6f22\u5b57", renamed = true, japanese = true) { null })
    }

    @Test
    fun `a name an alphabet can carry still files there on a japanese phone`() {
        assertEquals('F', filingLetter("Firefox", renamed = false, japanese = true) { null })
        assertEquals('D', filingLetter("Дом", renamed = false, japanese = true) { null })
    }

    @Test
    fun `the english name is never asked for when the shown name has a letter`() {
        var asked = false
        val letter = filingLetter("Firefox", renamed = false) { asked = true; "Firefox" }
        assertEquals('F', letter)
        assertEquals(false, asked)
    }
}
