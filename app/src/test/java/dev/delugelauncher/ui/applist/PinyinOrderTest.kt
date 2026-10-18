// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import android.content.ComponentName
import dev.delugelauncher.data.AppInfo
import dev.delugelauncher.data.Pinyin
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A Chinese launcher orders the apps by pinyin.
 *
 * Filing used to reach for the name the app carries in English, which is what put Alipay under A
 * for Alipay — a name nobody in the list is looking for. The English name is still there for
 * what pinyin cannot read (a Japanese or Korean name has no pinyin to give), and the list in
 * any other language is unchanged.
 *
 * Robolectric rather than a plain JVM test: the romanization is the platform's ICU
 * transliterator, which the android.jar stubs do not answer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PinyinOrderTest {

    @Test
    fun `the pinyin order is asked for by the launcher's own language`() {
        // LanguagePrefs puts the chosen language on the process default, which is what this
        // reads — so it answers for the launcher and not for the phone.
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.SIMPLIFIED_CHINESE)
            assertTrue(Pinyin.ordering())
            Locale.setDefault(Locale.US)
            assertFalse(Pinyin.ordering())
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun `a chinese list files han names under their pinyin letter`() {
        assertEquals('W', indexLetter("\u5fae\u4fe1", pinyin = true))
        assertEquals('Z', indexLetter("\u652f\u4ed8\u5b9d", pinyin = true))
        assertEquals('T', indexLetter("\u6dd8\u5b9d", pinyin = true))
        assertEquals('G', indexLetter("\u9ad8\u5fb7\u5730\u56fe", pinyin = true))
    }

    @Test
    fun `the pinyin wins over the english name the app carries`() {
        // WeChat = weixin → W either way; Alipay is what tells the two apart: Alipay would file
        // it under A, which is not where a reader of the list would look.
        assertEquals('W', filingLetter("\u5fae\u4fe1", renamed = false, pinyin = true) { "WeChat" })
        assertEquals('Z', filingLetter("\u652f\u4ed8\u5b9d", renamed = false, pinyin = true) { "Alipay" })
        assertEquals('A', filingLetter("\u652f\u4ed8\u5b9d", renamed = false, pinyin = false) { "Alipay" })
    }

    @Test
    fun `without pinyin a han name keeps the english fallback`() {
        assertEquals('#', indexLetter("\u5fae\u4fe1"))
        assertEquals('W', filingLetter("\u5fae\u4fe1", renamed = false) { "WeChat" })
    }

    @Test
    fun `what pinyin cannot read is left to the english name`() {
        // Kana and hangul read differently from the same characters in Chinese, so neither gets
        // a pinyin letter even in a Chinese list.
        assertEquals('#', indexLetter("\u30ab\u30e1\u30e9", pinyin = true))
        assertEquals('#', indexLetter("\uce74\uce74\uc624\ud1a1", pinyin = true))
        assertEquals('C', filingLetter("\u30ab\u30e1\u30e9", renamed = false, pinyin = true) { "Camera" })
    }

    @Test
    fun `a name the user typed files by its pinyin too`() {
        // Renaming is the user's own word for the app, so it is exactly what pinyin should read.
        assertEquals('T', filingLetter("\u6dd8\u5b9d", renamed = true, pinyin = true) { "Alibaba" })
    }

    @Test
    fun `the latin reading keeps separators and drops accents`() {
        assertEquals("weixin", Pinyin.latin("\u5fae\u4fe1"))
        assertEquals("call of duty", Pinyin.latin("Call of Duty"))
        assertEquals("cafe", Pinyin.latin("Café"))
    }

    @Test
    fun `the list files and orders han names by pinyin`() {
        val weixin = app("\u5fae\u4fe1")
        val weibo = app("\u5fae\u535a")
        val alipay = app("\u652f\u4ed8\u5b9d")
        val english = mapOf(weixin.key to "WeChat", weibo.key to "Weibo", alipay.key to "Alipay")

        fun build(pinyin: Boolean) = buildAppListModel(
            apps = listOf(weixin, weibo, alipay),
            hidden = emptySet(),
            displayName = { it.label },
            englishName = { english[it.key] },
            pinyin = pinyin,
        )

        val chinese = build(pinyin = true)
        assertEquals(listOf("W", "Z"), chinese.letters)
        // Weibo (weibo) before WeChat (weixin): by codepoint it would be the other way round.
        assertEquals(
            listOf("\u5fae\u535a", "\u5fae\u4fe1", "\u652f\u4ed8\u5b9d"),
            chinese.rows.filterIsInstance<AppListRow.Entry>().map { it.app.label },
        )

        // And without pinyin the same three file by their English names, which is the report.
        // Weibo and WeChat share the one letter, and there they are ordered by codepoint — Wei
        // of the second character (U+4FE1) before the second of the other (U+535A) — which is exactly what pinyin gets right and this
        // cannot.
        val byEnglish = build(pinyin = false)
        assertEquals(listOf("A", "W"), byEnglish.letters)
        assertEquals(
            listOf("\u652f\u4ed8\u5b9d", "\u5fae\u4fe1", "\u5fae\u535a"),
            byEnglish.rows.filterIsInstance<AppListRow.Entry>().map { it.app.label },
        )
    }

    private fun app(label: String) = AppInfo(
        componentName = ComponentName("dev.example.${label.hashCode()}", "Main"),
        label = label,
    )
}
