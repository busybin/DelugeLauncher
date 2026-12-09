// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A row drawn from the record alone goes stale for as long as the record trails the device.
 * [FreezeSelection.heldOnDevice] is what the list builder uses to draw a listed app frozen
 * from the device's own flags, so the grey icon and the one-tap lift agree with what the
 * system will actually do when the app is tapped.
 */
class FreezeHeldOnDeviceTest {

    private val planned = setOf(
        "com.example.listed",
        "com.example.recorded",
        "com.example.free",
        "com.example.gone",
        "com.example.work|u10",
    )

    private val held = mapOf(
        "com.example.listed" to FreezeMethod.SUSPEND,
        "com.example.recorded" to FreezeMethod.SUSPEND,
        "com.example.gone" to FreezeMethod.SUSPEND,
        "com.example.work" to FreezeMethod.SUSPEND,
    )

    @Test
    fun `a listed app the device holds is drawn frozen even without a record`() {
        val drawn = FreezeSelection.heldOnDevice(
            planned = planned,
            frozen = emptyMap(),
            held = held,
        )
        assertEquals(FreezeMethod.SUSPEND, drawn["com.example.listed"])
    }

    @Test
    fun `a row the record already covers is not asked about again`() {
        val drawn = FreezeSelection.heldOnDevice(
            planned = planned,
            frozen = mapOf("com.example.recorded" to FreezeMethod.SUSPEND),
            held = mapOf("com.example.recorded" to FreezeMethod.HIDE),
        )
        // The record is the user's answer and wins over a device flag that might mean
        // something else; the row is already drawn frozen either way.
        assertEquals(emptyMap<String, FreezeMethod>(), drawn)
    }

    @Test
    fun `a listed app the device reads free is not drawn frozen`() {
        val drawn = FreezeSelection.heldOnDevice(
            planned = planned,
            frozen = emptyMap(),
            held = emptyMap(),
        )
        assertEquals(emptyMap<String, FreezeMethod>(), drawn)
    }

    @Test
    fun `another profile's row is left to its own read`() {
        // Its flags are not in the main-profile map; adopting the bare package name here would
        // report the wrong app's state as the work profile's.
        val drawn = FreezeSelection.heldOnDevice(
            planned = planned,
            frozen = emptyMap(),
            held = held,
        )
        assertEquals(null, drawn["com.example.work|u10"])
    }

    @Test
    fun `a suspended app reports suspend, and the other states report their own method`() {
        assertEquals(
            FreezeMethod.SUSPEND,
            FreezeSelection.heldMethod(installed = true, suspended = true, hidden = false, enabled = true),
        )
        assertEquals(
            FreezeMethod.HIDE,
            FreezeSelection.heldMethod(installed = true, suspended = false, hidden = true, enabled = true),
        )
        assertEquals(
            FreezeMethod.DISABLE,
            FreezeSelection.heldMethod(installed = true, suspended = false, hidden = false, enabled = false),
        )
        assertEquals(
            null,
            FreezeSelection.heldMethod(installed = true, suspended = false, hidden = false, enabled = true),
        )
    }

    @Test
    fun `an uninstalled app is never drawn frozen from its flags`() {
        assertEquals(
            null,
            FreezeSelection.heldMethod(installed = false, suspended = true, hidden = false, enabled = false),
        )
    }
}
