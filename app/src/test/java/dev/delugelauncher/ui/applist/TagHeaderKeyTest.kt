// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import android.content.ComponentName
import dev.delugelauncher.data.AppInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A tag is whatever the owner typed, so one called "A" sits right beside the letter A. Both
 * are headings that read the same, and the list refuses to draw the same key twice: before
 * the kind went into the key, that combination crashed the list on every open, with no way
 * back out because the tag is edited from the list that is crashing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TagHeaderKeyTest {

    private fun app(label: String) = AppInfo(
        componentName = ComponentName("com.example.${label.lowercase()}", "com.example.${label.lowercase()}.Main"),
        label = label,
    )

    private fun model(tag: String) = buildAppListModel(
        apps = listOf(app("Alpha"), app("Aardvark"), app("Zulu")),
        hidden = emptySet(),
        displayName = { it.label },
        tagSections = listOf(tag to listOf(app("Alpha"))),
    )

    @Test
    fun `a tag named like a letter does not collide with that letter`() {
        val cells = model("A").toCells(twoColumn = false)
        val headers = cells.rows.filterIsInstance<CellRow.Header>()

        // Both are present: the tag group above the alphabet, and the letter A itself. A tag
        // gathers the apps it names without taking them out of the alphabet, so Zulu keeps
        // its own letter row after them.
        assertEquals(listOf("A", "A", "Z"), headers.map { it.text })
        // Different kinds, so the row keys differ even though the text does not.
        assertEquals(HeaderKind.TAG, headers[0].kind)
        assertEquals(HeaderKind.LETTER, headers[1].kind)
        assertEquals(HeaderKind.LETTER, headers[2].kind)
    }

    @Test
    fun `every row key in that list is unique`() {
        // The crash was a duplicate key handed to itemsIndexed, so this reads the same list
        // the screen reads: one key per cell, no repeats.
        for (twoColumn in listOf(false, true)) {
            val cells = model("A").toCells(twoColumn)
            val keys = cells.rows.map { cellKey(it) }
            assertEquals(
                "duplicate keys in ${if (twoColumn) "two" else "one"} column: $keys",
                keys.size,
                keys.toSet().size,
            )
        }
    }

    @Test
    fun `plain letter headings still carry the letter kind`() {
        val cells = buildAppListModel(
            apps = listOf(app("Alpha"), app("Zulu")),
            hidden = emptySet(),
            displayName = { it.label },
        ).toCells(twoColumn = false)
        assertTrue(cells.rows.filterIsInstance<CellRow.Header>().all { it.kind == HeaderKind.LETTER })
    }
}
