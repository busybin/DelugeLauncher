// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import android.content.ComponentName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A nickname (#206) is a second name for search, never the name that is shown. It ranks like
 * the app's own name would, so an owner who typed "no" for an app they named "Notes" gets the
 * app and not a weaker fuzzy hit — and taking the nickname away leaves the app findable.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchNicknameTest {

    private val packageName = "com.example.notes"

    @Test
    fun `a nickname is found the way its own name would be`() {
        assertEquals(0, Pinyin.rank("Notes", packageName, "no", nickname = "Memos"))
        assertEquals(0, Pinyin.rank("Notes", packageName, "me", nickname = "Memos"))
        // Not at the start: a hit, and ranked as a mid-name hit rather than ignored.
        assertEquals(2, Pinyin.rank("Notes", packageName, "emo", nickname = "Memos"))
    }

    @Test
    fun `the name it shows keeps working`() {
        // Every one of these matches without the nickname, so adding one cannot take a name away.
        assertEquals(0, Pinyin.rank("Notes", packageName, "no", nickname = "Memos"))
        assertEquals(0, Pinyin.rank("Notes", packageName, "notes", nickname = "Memos"))
        assertEquals(Pinyin.NO_MATCH, Pinyin.rank("Notes", packageName, "memos"))
    }

    @Test
    fun `a blank or missing nickname changes nothing`() {
        assertEquals(Pinyin.rank("Notes", packageName, "zz"), Pinyin.rank("Notes", packageName, "zz", "  "))
        assertEquals(Pinyin.rank("Notes", packageName, "no"), Pinyin.rank("Notes", packageName, "no", null))
    }

    @Test
    fun `a nickname can be the only way to find the app`() {
        // A Han-named app on an English phone: search finds it by the nickname alone.
        val app = AppInfo(
            componentName = ComponentName("com.tencent.mm", "com.tencent.mm.ui.LauncherUI"),
            label = "\u5fae\u4fe1",
        )
        assertTrue(Pinyin.rank(app.label, app.componentName.packageName, "wechat", "WeChat") == 0)
    }

    @Test
    fun `a nickname never ranks an app below the match its own name earned`() {
        // The failure this pins down: the nickname's "contains" was checked before the name's
        // word-start, so an app whose nickname merely contained the letters fell behind one
        // whose name began a word with them — adding a nickname made search worse.
        val packageName = "com.example.cam"
        // "Cam" starts a word of the name, so the name alone ranks 1.
        assertEquals(1, Pinyin.rank("My Cam", packageName, "cam"))
        // The nickname contains the term too, but must not push that 1 down to 2.
        assertEquals(1, Pinyin.rank("My Cam", packageName, "cam", nickname = "Webcam Tool"))
        // A nickname can still win on its own when the name does not match at all.
        assertEquals(2, Pinyin.rank("Notes", packageName, "cam", nickname = "Webcam Tool"))
    }
}
