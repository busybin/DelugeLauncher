// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import android.content.ComponentName
import dev.delugelauncher.data.AppInfo
import dev.delugelauncher.data.Folder
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The strip marks for the folders section (•) and the settings row (⚙) are single cells.
 * A user tag typed with the same character already owns that cell, so the marks must not
 * add a second copy jumping somewhere else.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppListSettingsMarkTest {

    private fun app(pkg: String, label: String) = AppInfo(
        componentName = ComponentName("com.example.$pkg", "com.example.$pkg.Main"),
        label = label,
    )

    private val alpha = app("alpha", "Alpha")
    private val beta = app("beta", "Beta")

    /**
     * A laid-out list whose alphabet is followed by a tag section, so alphabetEnd stops
     * before the last row and withSettingsMark would add its mark.
     */
    private fun cellsWithTag(mark: String, tagOwnsMark: Boolean): CellModel {
        val letterIndex = mutableListOf("A" to 1)
        if (tagOwnsMark) letterIndex.add(0, mark to 0)
        return CellModel(
            rows = listOf(
                CellRow.Header(mark, HeaderKind.TAG),
                CellRow.Header("A"),
                CellRow.One(ListItem.AppItem(AppListRow.Entry(alpha))),
                CellRow.One(ListItem.AppItem(AppListRow.Entry(beta, section = "tag:x"))),
            ),
            letterIndex = letterIndex,
            alphabetStart = 1,
        )
    }

    @Test
    fun `the settings mark is added when no tag owns it`() {
        val marked = cellsWithTag(SETTINGS_LETTER, tagOwnsMark = false).withSettingsMark()
        assertEquals(listOf("A", SETTINGS_LETTER), marked.letters)
        assertEquals(4, marked.letterIndex.last().second)
    }

    @Test
    fun `the settings mark is drawn even when nothing follows the alphabet`() {
        // A default list has no Recent/private section after the alphabet; the mark is the
        // only sign that pushing past Z lands on Settings, so it must not wait for a tail.
        val cells = CellModel(
            rows = listOf(
                CellRow.Header("A"),
                CellRow.One(ListItem.AppItem(AppListRow.Entry(alpha))),
                CellRow.One(ListItem.AppItem(AppListRow.Entry(beta))),
            ),
            letterIndex = listOf("A" to 0),
            alphabetStart = 0,
        )
        val marked = cells.withSettingsMark()
        assertEquals(listOf("A", SETTINGS_LETTER), marked.letters)
        assertEquals(3, marked.letterIndex.last().second)
    }

    @Test
    fun `a tag named like the settings mark keeps the only cell`() {
        val marked = cellsWithTag(SETTINGS_LETTER, tagOwnsMark = true).withSettingsMark()
        assertEquals(listOf(SETTINGS_LETTER, "A"), marked.letters)
    }

    @Test
    fun `a tag named like the settings mark gets no strip cell of its own`() {
        // The widening reserves the one-letter labels (alphabet, # , kana, •, ⚙), so a tag
        // literally named ⚙ never mints a second ⚙ cell; the mark added afterwards is the
        // only ⚙ entry and it points at the settings row, past every laid-out row.
        val model = buildAppListModel(
            apps = listOf(alpha, beta),
            hidden = emptySet(),
            displayName = { it.label },
            tagSections = listOf(SETTINGS_LETTER to listOf(alpha)),
        )
        val cells = model.toCells(twoColumn = false).withSettingsMark()
        assertEquals(1, cells.letters.count { it == SETTINGS_LETTER })
        assertEquals(cells.rows.size, cells.letterIndex.last { it.first == SETTINGS_LETTER }.second)
    }

    @Test
    fun `a one-letter tag shares no cell with the alphabet`() {
        val model = buildAppListModel(
            apps = listOf(alpha, beta),
            hidden = emptySet(),
            displayName = { it.label },
            tagSections = listOf("A" to listOf(alpha)),
        )
        assertEquals(1, model.toCells(twoColumn = false).letters.count { it == "A" })
    }

    @Test
    fun `a tag named like the folders dot keeps the only cell`() {
        val model = buildAppListModel(
            apps = listOf(alpha, beta),
            hidden = emptySet(),
            displayName = { it.label },
            folders = listOf(Folder(id = "f1", name = "Photos", apps = listOf(beta.key))),
            showFolders = true,
            foldersSection = "Folders",
            tagSections = listOf(FOLDERS_LETTER to listOf(alpha)),
        )
        val letters = model.toCells(twoColumn = false).letters
        assertEquals(1, letters.count { it == FOLDERS_LETTER })
    }

    @Test
    fun `the folders dot is marked when no tag owns it`() {
        val model = buildAppListModel(
            apps = listOf(alpha, beta),
            hidden = emptySet(),
            displayName = { it.label },
            folders = listOf(Folder(id = "f1", name = "Photos", apps = listOf(beta.key))),
            showFolders = true,
            foldersSection = "Folders",
        )
        val letters = model.toCells(twoColumn = false).letters
        assertEquals(1, letters.count { it == FOLDERS_LETTER })
    }
}
