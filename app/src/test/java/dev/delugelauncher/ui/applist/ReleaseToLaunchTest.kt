// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.ui.applist

import dev.delugelauncher.data.EdgeSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sliding off the letters onto the list and letting go on an app (#175).
 *
 * The gesture itself needs a finger, but the two decisions behind it do not: when a finger
 * counts as being over the list, and what the holder says about what it is over.
 */
class ReleaseToLaunchTest {
    private val enter = 28f
    private val exit = 16f

    @Test
    fun `reaching for the list needs to pass the enter threshold`() {
        assertFalse(overApps(20f, alreadyOver = false, enter, exit))
        assertTrue(overApps(30f, alreadyOver = false, enter, exit))
    }

    @Test
    fun `coming back out keeps it over the list until the exit threshold`() {
        // Between the two, a finger that is already over the list stays over it: at a single
        // threshold this is where the strip flickered.
        assertTrue(overApps(20f, alreadyOver = true, enter, exit))
        assertFalse(overApps(10f, alreadyOver = true, enter, exit))
    }

    @Test
    fun `the hovered app is what the release opens`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        state.updateOnApps(true)
        state.setHover("com.example.alpha/.Main")
        assertTrue(state.onApps)
        assertEquals("com.example.alpha/.Main", state.hoverKey)
    }

    @Test
    fun `leaving the list for the letters drops the hover`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        state.updateOnApps(true)
        state.setHover("com.example.alpha/.Main")
        state.updateOnApps(false)
        assertFalse(state.onApps)
        assertNull(state.hoverKey)
    }

    @Test
    fun `a cancelled gesture forgets the app it was over`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        state.updateOnApps(true)
        state.setHover("com.example.alpha/.Main")
        state.cancel()
        assertFalse(state.onApps)
        assertNull(state.hoverKey)
    }

    @Test
    fun `a new gesture starts on the letters`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        state.updateOnApps(true)
        state.begin(EdgeSide.LEFT)
        assertFalse(state.onApps)
        assertNull(state.hoverKey)
    }

    @Test
    fun `letting go decides between opening, closing and nothing`() {
        assertEquals(ReleaseEffect.LAUNCH, releaseEffect(onApps = true, hoverKey = "k"))
        assertEquals(ReleaseEffect.DISMISS, releaseEffect(onApps = true, hoverKey = null))
        assertEquals(ReleaseEffect.PARK, releaseEffect(onApps = false, hoverKey = null))
        // Not on the list at all: a letter was being picked, which only parks the list.
        assertEquals(ReleaseEffect.PARK, releaseEffect(onApps = false, hoverKey = "k"))
    }

    @Test
    fun `the thresholds come from the strip and not from the test`() {
        assertTrue(overApps(ON_APPS_ENTER_DP + 1f, alreadyOver = false, ON_APPS_ENTER_DP, ON_APPS_EXIT_DP))
        assertFalse(overApps(ON_APPS_ENTER_DP - 1f, alreadyOver = false, ON_APPS_ENTER_DP, ON_APPS_EXIT_DP))
        assertTrue(overApps(ON_APPS_EXIT_DP + 1f, alreadyOver = true, ON_APPS_ENTER_DP, ON_APPS_EXIT_DP))
        assertFalse(overApps(ON_APPS_EXIT_DP - 1f, alreadyOver = true, ON_APPS_ENTER_DP, ON_APPS_EXIT_DP))
    }

    @Test
    fun `a two column row splits at the overlap, not the middle`() {
        // 1000px of content inset by 40, cells pulled together by 28: each is 514 wide, the
        // right one starts 28 inside the middle, so the boundary sits at 486 of content.
        assertTrue(isRightColumn(localX = 530f, contentLeft = 40f, contentWidth = 1000f, overlapPx = 28f))
        assertFalse(isRightColumn(localX = 500f, contentLeft = 40f, contentWidth = 1000f, overlapPx = 28f))
        // In the gutter before the content, which is no cell at all.
        assertFalse(isRightColumn(localX = 20f, contentLeft = 40f, contentWidth = 1000f, overlapPx = 28f))
    }

    @Test
    fun `the row under a still finger is asked again, not remembered`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        var asked = 0
        state.appAt = { _, _ -> asked++; if (asked == 1) "com.stale/.Main" else "com.fresh/.Main" }
        state.updateOnApps(true)
        state.noteAppsFinger(100f, 300f)
        state.refreshHover()
        assertEquals("com.stale/.Main", state.hoverKey)
        // The list settled under the finger: the same point is a different row now.
        state.refreshHover()
        assertEquals("com.fresh/.Main", state.hoverKey)
        assertEquals(ReleaseEffect.LAUNCH, releaseEffect(state.onApps, state.hoverKey))
    }

    @Test
    fun `asking without a list leaves the hover alone`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        state.updateOnApps(true)
        state.setHover("com.example.alpha/.Main")
        state.refreshHover()
        assertEquals("com.example.alpha/.Main", state.hoverKey)
    }

    @Test
    fun `letting go decisions come from the refreshed row`() {
        val state = ScrubState()
        state.begin(EdgeSide.RIGHT)
        var key: String? = "com.first/.Main"
        state.appAt = { _, _ -> key }
        state.updateOnApps(true)
        state.noteAppsFinger(0f, 0f)
        state.refreshHover()
        key = null // the row under the finger slid away into a heading
        state.refreshHover()
        assertEquals(ReleaseEffect.DISMISS, releaseEffect(state.onApps, state.hoverKey))
    }

    @Test
    fun `letting go on the settings row opens the settings, not an app`() {
        // The row sits after the last letter, so a push past the end can land on it (#221).
        // Without its own case the key would be looked up among apps, find nothing, and the
        // release would quietly do nothing at all.
        assertEquals(ReleaseEffect.SETTINGS, releaseEffect(onApps = true, hoverKey = SETTINGS_HOVER_KEY))
    }

    @Test
    fun `the settings row is only reachable from over the list`() {
        // On the letters themselves the gesture is a letter pick, which only parks the list —
        // that has to stay true even though the settings row is a valid thing to be over.
        // The mark is the one strip-side exception, tested just below.
        assertEquals(ReleaseEffect.PARK, releaseEffect(onApps = false, hoverKey = SETTINGS_HOVER_KEY))
    }

    @Test
    fun `letting go on the strip while parked on the settings mark opens the settings`() {
        // The ⚙ cell is a destination, not a letter section: sliding along the strip to it
        // (or pushing past Z onto it) and letting go there opens Settings without the
        // finger ever leaving the strip (#221). Everywhere else on the strip still parks.
        assertEquals(
            ReleaseEffect.SETTINGS,
            releaseEffect(onApps = false, hoverKey = null, onSettingsMark = true),
        )
        assertEquals(
            ReleaseEffect.PARK,
            releaseEffect(onApps = false, hoverKey = null, onSettingsMark = false),
        )
    }

    @Test
    fun `letting go on the settings cell opens the settings with release to open off`() {
        // The bug the trap: the cell is drawn by the settings row, not by the
        // release switch, so gating the release on that switch left a visible cell that only
        // parked the list. The cell decides; the switch only governs releasing onto the list.
        val letters = listOf("A", "B", SETTINGS_LETTER)
        assertTrue(onSettingsMarkCell(letters, 2))
        assertEquals(
            ReleaseEffect.SETTINGS,
            releaseEffectOnStrip(
                releaseToLaunch = false,
                onApps = false,
                releasedOn = null,
                onSettingsMark = true,
            ),
        )
    }

    @Test
    fun `the settings cell is found by position so a tag named the same cannot answer`() {
        // A tag may be called "⚙"; it gets no cell of its own, so the only cell that can
        // test true is the last one, and the string alone must never be enough.
        assertFalse(onSettingsMarkCell(listOf("A", "B", SETTINGS_LETTER), 1))
        assertFalse(onSettingsMarkCell(listOf("A", SETTINGS_LETTER, "C"), 1))
        assertFalse(onSettingsMarkCell(listOf("A", "B"), -1))
        assertFalse(onSettingsMarkCell(emptyList(), 0))
    }

    @Test
    fun `release to open still governs letting go onto the list`() {
        // The other half of the pairing: on the list the switch is the only gate, and the
        // cell check must not smuggle a launch through while it is off.
        assertEquals(
            ReleaseEffect.PARK,
            releaseEffectOnStrip(
                releaseToLaunch = false,
                onApps = true,
                releasedOn = "app/key",
                onSettingsMark = false,
            ),
        )
        assertEquals(
            ReleaseEffect.LAUNCH,
            releaseEffectOnStrip(
                releaseToLaunch = true,
                onApps = true,
                releasedOn = "app/key",
                onSettingsMark = false,
            ),
        )
    }

    @Test
    fun `the settings row is found before an app with the same key`() {
        // An app really can be installed under a name that collides with the sentinel; the
        // row is checked first so the sentinel can never leak into the app lookup.
        val state = ScrubState()
        state.appAt = { _, _ -> null }
        state.settingsAt = { _, _ -> true }
        assertEquals(SETTINGS_HOVER_KEY, state.hoverAt(0f, 0f))
        // And with the row gone, the same point is nothing at all.
        state.settingsAt = { _, _ -> false }
        assertNull(state.hoverAt(0f, 0f))
    }

    @Test
    fun `an app under the finger wins over the row behind it`() {
        val state = ScrubState()
        state.appAt = { _, _ -> "com.example.alpha/.Main" }
        state.settingsAt = { _, _ -> true }
        assertEquals("com.example.alpha/.Main", state.hoverAt(0f, 0f))
    }
}
