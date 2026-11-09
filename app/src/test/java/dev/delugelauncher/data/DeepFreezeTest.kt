// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The hardening layer's pure half: which levers a platform gets, the order they run in, and
 * the undo record that has to survive a second freeze.
 */
class DeepFreezeTest {

    private val target = FreezeTarget(packageName = "com.example.app", userId = 0, userSerial = 0)
    private val key = target.key

    @Test
    fun `notification lever waits for android 13`() {
        assertFalse(DeepFreezeCommands.levers(32).contains(DeepFreezeLever.NOTIFICATIONS))
        assertTrue(DeepFreezeCommands.levers(33).contains(DeepFreezeLever.NOTIFICATIONS))
    }

    @Test
    fun `foreground lever waits for android 9 and network for android 11`() {
        val old = DeepFreezeCommands.levers(27)
        assertFalse(old.contains(DeepFreezeLever.FOREGROUND))
        assertFalse(old.contains(DeepFreezeLever.NETWORK))
        assertTrue(DeepFreezeCommands.levers(28).contains(DeepFreezeLever.FOREGROUND))
        assertTrue(DeepFreezeCommands.levers(30).contains(DeepFreezeLever.NETWORK))
    }

    @Test
    fun `hardening cuts the network first and then the app-ops`() {
        val script = DeepFreezeCommands.hardenScript(listOf(target), DeepFreezeCommands.levers(34))

        assertTrue(script.startsWith("cmd connectivity set-chain3-enabled true"))
        assertTrue(
            script.indexOf("set-package-networking-enabled false com.example.app") <
                script.indexOf("RUN_IN_BACKGROUND ignore")
        )
        assertTrue(script.contains("appops set --user 0 com.example.app RUN_IN_BACKGROUND ignore"))
        assertTrue(script.contains("appops set --user 0 com.example.app POST_NOTIFICATION ignore"))
        assertTrue(script.contains("appops set --user 0 com.example.app WAKE_LOCK ignore"))
        assertTrue(script.contains("appops set --user 0 com.example.app START_FOREGROUND ignore"))
    }

    @Test
    fun `reading the prior modes tells an explicit mode from the default`() {
        val probes = listOf(
            DeepFreezeCommands.Probe(key, target.packageName, 0, "WAKE_LOCK"),
            DeepFreezeCommands.Probe(key, target.packageName, 0, "POST_NOTIFICATION"),
        )
        val output = """
            __P0__
            WAKE_LOCK: ignore; time=+1s
            __P1__
            No operations.
            Default mode: allow
        """.trimIndent()

        val modes = DeepFreezeCommands.parseCaptures(output, probes)

        assertEquals("ignore", modes[key to "WAKE_LOCK"])
        assertEquals("default", modes[key to "POST_NOTIFICATION"])
    }

    @Test
    fun `a second freeze keeps the mode recorded before the first one`() {
        val once = DeepFreezeJournal.merge(
            emptyMap(),
            mapOf(key to target),
            DeepFreezeCommands.levers(34),
            mapOf((key to "WAKE_LOCK") to "allow"),
        )
        val twice = DeepFreezeJournal.merge(
            once,
            mapOf(key to target),
            DeepFreezeCommands.levers(34),
            mapOf((key to "WAKE_LOCK") to "default"),
        )

        assertEquals("allow", twice.getValue(key).ops["WAKE_LOCK"])
        assertEquals("default", twice.getValue(key).ops["RUN_IN_BACKGROUND"])
        assertTrue(twice.getValue(key).network)
        assertEquals(twice, DeepFreezeJournal.decode(DeepFreezeJournal.encode(twice)))
    }

    @Test
    fun `release puts the recorded mode back and marks a failed command`() {
        val journal = mapOf(
            key to DeepFreezeRecord(
                packageName = target.packageName,
                userId = 0,
                network = true,
                ops = mapOf("WAKE_LOCK" to "allow"),
            )
        )

        val script = DeepFreezeCommands.releaseScript(journal, network = true, ops = true)

        assertTrue(script.contains("set-package-networking-enabled true com.example.app"))
        assertTrue(script.contains("appops set --user 0 com.example.app WAKE_LOCK allow"))
        assertTrue(script.contains(DeepFreezeCommands.FAIL_MARK))
        // Every row starts in its own block, so a failure can be charged to that row alone.
        val marker = "echo ${DeepFreezeCommands.RECORD_MARK}"
        assertTrue(script.lines().any { it.startsWith(marker) })
        assertTrue(
            script.lines()
                .filterNot { it.isBlank() || it.startsWith(marker) }
                .all { it.endsWith("|| echo ${DeepFreezeCommands.FAIL_MARK}") }
        )
    }

    @Test
    fun `a failed undo is attributed to the row that owns it`() {
        val output = """
            ${DeepFreezeCommands.RECORD_MARK}0
            cmd appops set --user 0 com.example.app WAKE_LOCK allow
            ${DeepFreezeCommands.RECORD_MARK}1
            cmd appops set --user 0 com.example.app WAKE_LOCK allow || echo ${DeepFreezeCommands.FAIL_MARK}
            ${DeepFreezeCommands.RECORD_MARK}2
            cmd appops set --user 0 com.example.app WAKE_LOCK allow || echo ${DeepFreezeCommands.FAIL_MARK}
        """.trimIndent()

        assertEquals(setOf(1, 2), DeepFreezeCommands.releaseFailures(output, 3))
    }

    @Test
    fun `a work profile record never touches the shared network rule`() {
        val work = mapOf(
            key to DeepFreezeRecord(
                packageName = target.packageName,
                userId = 1,
                network = true,
                ops = mapOf("WAKE_LOCK" to "allow"),
            )
        )

        val script = DeepFreezeCommands.releaseScript(work, network = true, ops = true)

        assertFalse(script.contains("set-package-networking-enabled"))
        assertTrue(script.contains("appops set --user 1 com.example.app WAKE_LOCK allow"))
    }

    @Test
    fun `hardening skips a lever the caller already has on record`() {
        val script = DeepFreezeCommands.hardenScript(
            listOf(target),
            DeepFreezeCommands.levers(34),
        ) { _, lever -> lever != DeepFreezeLever.WAKE_LOCK }

        assertFalse(script.contains("WAKE_LOCK"))
        assertTrue(script.contains("RUN_IN_BACKGROUND ignore"))
        assertTrue(script.contains("set-package-networking-enabled false"))
    }

    @Test
    fun `hardening a work profile leaves the network alone`() {
        val work = FreezeTarget(
            packageName = target.packageName,
            userId = 1,
            userSerial = 10,
        )

        val script = DeepFreezeCommands.hardenScript(
            listOf(work),
            DeepFreezeCommands.levers(34),
        )

        assertFalse(script.contains("set-chain3-enabled"))
        assertFalse(script.contains("set-package-networking-enabled"))
        assertTrue(script.contains("appops set --user 1 com.example.app RUN_IN_BACKGROUND ignore"))
    }

    @Test
    fun `the journal records only the levers that were sent`() {
        val merged = DeepFreezeJournal.merge(
            emptyMap(),
            mapOf(key to target),
            DeepFreezeCommands.levers(34),
            emptyMap(),
        ) { _, lever -> lever == DeepFreezeLever.NETWORK }

        val record = merged.getValue(key)
        assertTrue(record.network)
        assertTrue(record.ops.isEmpty())
    }

    @Test
    fun `the journal never records a network rule for a work profile`() {
        val work = FreezeTarget(
            packageName = target.packageName,
            userId = 1,
            userSerial = 10,
        )

        val merged = DeepFreezeJournal.merge(
            emptyMap(),
            mapOf(work.key to work),
            DeepFreezeCommands.levers(34),
            emptyMap(),
        )

        assertFalse(merged.getValue(work.key).network)
    }

    @Test
    fun `releasing only the network keeps the app-op record`() {
        val journal = mapOf(
            key to DeepFreezeRecord(
                packageName = target.packageName,
                userId = 0,
                network = true,
                ops = mapOf("WAKE_LOCK" to "allow"),
            )
        )

        val script = DeepFreezeCommands.releaseScript(journal, network = true, ops = false)

        assertFalse(script.contains("WAKE_LOCK"))
        assertTrue(script.contains("set-package-networking-enabled true"))
    }

    @Test
    fun `a package name with a shell metacharacter is refused`() {
        val bad = FreezeTarget(packageName = "com.example; rm -rf /", userId = 0, userSerial = 0)

        assertTrue(DeepFreezeCommands.hardenScript(listOf(bad), DeepFreezeCommands.levers(34)).isBlank())
    }
}
