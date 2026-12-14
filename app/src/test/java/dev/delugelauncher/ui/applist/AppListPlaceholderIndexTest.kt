// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListPlaceholderIndexTest {

    @Test
    fun `only the empty list draws a placeholder`() {
        assertEquals(1, placeholderRowCount(0))
        assertEquals(0, placeholderRowCount(1))
        assertEquals(0, placeholderRowCount(30))
    }

    @Test
    fun `the settings row is one past the rows, and the placeholder`() {
        assertEquals(
            1,
            endPlacementRowIndex(
                settingsMark = false, showSettingsRow = true, tail = 0, rowCount = 0, placeholderRows = 1,
            ),
        )
        assertEquals(
            3,
            endPlacementRowIndex(
                settingsMark = false, showSettingsRow = true, tail = 2, rowCount = 3, placeholderRows = 0,
            ),
        )
    }

    @Test
    fun `the settings mark outranks the tail, which outranks nothing`() {
        assertEquals(
            3,
            endPlacementRowIndex(
                settingsMark = true, showSettingsRow = false, tail = 1, rowCount = 3, placeholderRows = 0,
            ),
        )
        assertEquals(
            1,
            endPlacementRowIndex(
                settingsMark = false, showSettingsRow = false, tail = 1, rowCount = 3, placeholderRows = 0,
            ),
        )
        assertEquals(
            -1,
            endPlacementRowIndex(
                settingsMark = false, showSettingsRow = false, tail = 3, rowCount = 3, placeholderRows = 0,
            ),
        )
    }
}
