// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrefsMigrationFixTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `an activity rename follows rules tags exclusions limits nicknames and sleep rules`() = runBlocking {
        val prefs = Prefs(context)
        val old = "com.example.migration/.OldActivity"
        val new = "com.example.migration/.NewActivity"
        prefs.setFavorites(listOf(old))
        prefs.upsertFolder(Folder(id = "mig1", name = "Work", apps = listOf(old)))
        prefs.setNameOverride(old, "Renamed")
        prefs.setIconOverride(old, "pack:dev.delugelauncher:ic_test")
        prefs.setFavoriteRules(listOf(FavoriteRule(id = "rule1", tokens = setOf(old))))
        prefs.setAppTags(old, setOf("guest"))
        prefs.setFrequentExcluded(old, true)
        prefs.setOpenLimit(old, 3)
        prefs.setSearchNickname(old, "Cam")
        prefs.setSleepRules(listOf(SleepRule(id = "sleep1", tokens = setOf(old))))

        prefs.followMovedActivities(listOf(new))

        assertEquals(listOf(new), prefs.favorites.first())
        assertEquals(listOf(new), prefs.folders.first().single().apps)
        assertEquals("Renamed", prefs.nameOverrides.first()[new])
        assertEquals("pack:dev.delugelauncher:ic_test", prefs.iconOverrides.first()[new])
        assertEquals(setOf(new), prefs.favoriteRules.first().single().tokens)
        assertEquals(mapOf(new to setOf("guest")), prefs.appTags.first())
        assertTrue(new in prefs.frequentExcluded.first())
        assertFalse(old in prefs.frequentExcluded.first())
        assertEquals(3, prefs.openLimits.first()[new])
        assertFalse(old in prefs.openLimits.first())
        assertEquals("Cam", prefs.searchNicknames.first()[new])
        assertFalse(old in prefs.searchNicknames.first())
        assertEquals(setOf(new), prefs.sleepRules.first().single().tokens)
    }

    @Test
    fun `a daily limit sees launches counted under the activity key`() = runBlocking {
        val prefs = Prefs(context)
        prefs.incrementLaunchCount("com.example.daily/.MainActivity")

        assertEquals(1, prefs.dailyOpens.first().counts["com.example.daily"])
    }
}
