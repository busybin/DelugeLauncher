// SPDX-License-Identifier: GPL-3.0-or-later
package dev.delugelauncher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FrequentHomeKeysTest {

    private val labels = mapOf(
        "a" to "Alpha",
        "b" to "bravo",
        "c" to "Charlie",
        "d" to "Delta",
        "e" to "Echo",
        "z" to "Zulu",
    )

    @Test
    fun pinnedComeFirstAndTotalMayExceedTheCount() {
        val keys = frequentHomeKeys(
            pinnedInOrder = listOf("z"),
            counts = mapOf("a" to 9, "b" to 5, "c" to 1),
            excluded = emptySet(),
            pinnedKeys = setOf("z"),
            eligibleKeys = setOf("a", "b", "c", "z"),
            labels = labels,
            frequentCount = 2,
        )
        assertEquals(listOf("z", "a", "b"), keys)
    }

    @Test
    fun pinnedAppIsNotRepeatedInTheCountedSegment() {
        val keys = frequentHomeKeys(
            pinnedInOrder = listOf("a"),
            counts = mapOf("a" to 99, "b" to 3, "c" to 2),
            excluded = emptySet(),
            pinnedKeys = setOf("a"),
            eligibleKeys = setOf("a", "b", "c"),
            labels = labels,
            frequentCount = 2,
        )
        assertEquals(listOf("a", "b", "c"), keys)
    }

    @Test
    fun excludedIneligibleAndUnopenedAppsAreSkippedBeforeTheCut() {
        val keys = frequentHomeKeys(
            pinnedInOrder = emptyList(),
            counts = mapOf("a" to 10, "b" to 9, "c" to 8, "d" to 7, "e" to 0),
            excluded = setOf("a"),
            pinnedKeys = emptySet(),
            eligibleKeys = setOf("a", "c", "d", "e"),
            labels = labels,
            frequentCount = 2,
        )
        assertEquals(listOf("c", "d"), keys)
    }

    @Test
    fun equalCountsBreakByLabelThenKey() {
        val keys = frequentHomeKeys(
            pinnedInOrder = emptyList(),
            counts = mapOf("c" to 4, "b" to 4, "a" to 4),
            excluded = emptySet(),
            pinnedKeys = emptySet(),
            eligibleKeys = setOf("a", "b", "c"),
            labels = labels,
            frequentCount = 3,
        )
        assertEquals(listOf("a", "b", "c"), keys)
    }
}
