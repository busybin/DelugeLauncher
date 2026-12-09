// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The record can lag the device: a freeze run suspends an app and writes the record after the
 * command returns, so a process killed in between leaves a paused app the list never says is
 * frozen. Every row then draws it as free, and a tap starts an app the system has suspended,
 * which dead-ends on the "unpause and open" dialog.
 *
 * [FreezeSelection.stranded] is what repairs that without adopting pauses the list never made.
 */
class FreezeStrandedTest {

    private val plan = mapOf(
        "com.example.listed" to FreezeMethod.SUSPEND,
        "com.example.recorded" to FreezeMethod.SUSPEND,
        "com.example.locked" to FreezeMethod.SUSPEND,
        "com.example.disabled" to FreezeMethod.DISABLE,
        "com.example.work|u10" to FreezeMethod.SUSPEND,
    )

    @Test
    fun `a paused app the list names but the record lost is adopted`() {
        val stranded = FreezeSelection.stranded(
            plan = plan,
            applied = setOf("com.example.recorded"),
            paused = setOf("com.example.listed"),
        )
        assertEquals(listOf("com.example.listed"), stranded)
    }

    @Test
    fun `a pause that is already recorded is not adopted twice`() {
        val stranded = FreezeSelection.stranded(
            plan = plan,
            applied = setOf("com.example.recorded"),
            paused = setOf("com.example.recorded"),
        )
        assertEquals(emptyList<String>(), stranded)
    }

    @Test
    fun `a lock's own pause is not the freeze list's to record`() {
        // The lock suspends and hides on its own and keeps a separate record; adopting its
        // pause here would make the freeze screen claim an app the owner never listed.
        val stranded = FreezeSelection.stranded(
            plan = plan,
            applied = emptySet(),
            locked = setOf("com.example.locked"),
            paused = setOf("com.example.locked"),
        )
        assertEquals(emptyList<String>(), stranded)
    }

    @Test
    fun `another profile's pause is left alone`() {
        // Its flag cannot be read with the same confidence, and a wrong adoption there would
        // leave a record nothing on this profile can lift.
        val stranded = FreezeSelection.stranded(
            plan = plan,
            applied = emptySet(),
            paused = setOf("com.example.work|u10"),
        )
        assertEquals(emptyList<String>(), stranded)
    }

    @Test
    fun `a disabled row that the platform reports paused is not adopted as a pause`() {
        // DISABLE is a different state; only a SUSPEND row is a pause the freeze path made.
        val stranded = FreezeSelection.stranded(
            plan = plan,
            applied = emptySet(),
            paused = setOf("com.example.disabled"),
        )
        assertEquals(emptyList<String>(), stranded)
    }

    @Test
    fun `an app the device does not report as paused is never adopted`() {
        val stranded = FreezeSelection.stranded(
            plan = plan,
            applied = emptySet(),
            paused = emptySet(),
        )
        assertEquals(emptyList<String>(), stranded)
    }
}
