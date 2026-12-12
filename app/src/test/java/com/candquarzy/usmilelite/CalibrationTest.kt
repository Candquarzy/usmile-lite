package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class CalibrationTest {
    @Test fun eachObservedModeCanChangeOutsideVibrationWithoutMovingSweep() {
        val options = Calibration.options(Side.Outside)
        for ((lower, upper) in listOf(31 to 32, 55 to 58, 77 to 78)) {
            val from = options.single { it.level == upper }
            val to = options.single { it.level == lower }
            val before = initial.copy(outside = from)
            val after = Calibration.adjusted(before, Side.Outside, to)!!
            assertEquals(from.sweep, after.outside.sweep)
            assertTrue(after.outside.vibration < from.vibration)
            assertEquals(before, Calibration.adjusted(after, Side.Outside, from))
        }
    }

    @Test fun outsideSweepCanReturnToHigherSettingWithoutChangingVibration() {
        val lower = Calibration.changeSweep(Side.Outside, initial.outside, 16f)
        assertEquals(DevicePower(12f, 195f, 16f, 5.6f, 68), lower)
        val edited = Calibration.adjusted(initial, Side.Outside, lower)!!
        assertEquals(initial.bite, edited.bite)
        assertEquals(initial, Calibration.adjusted(edited, Side.Outside, initial.outside))
    }

    private val initial = DeviceTuning(Calibration.options(Side.Outside).last(), Calibration.options(Side.Bite).last())

    @Test fun sweepUsesNearestKnownVibrationAndCanReturnToOriginal() {
        val lower = Calibration.changeSweep(Side.Bite, initial.bite, 12f)
        assertEquals(50, lower.level)
        assertEquals(initial.bite, Calibration.changeSweep(Side.Bite, lower, 14f))
        val tuned = Calibration.adjusted(initial, Side.Bite, lower)!!
        assertEquals(initial.outside, tuned.outside)
        assertEquals(initial, Calibration.adjusted(tuned, Side.Bite, initial.bite))
    }

    @Test fun unknownOrUnchangedParametersCannotBeSent() {
        assertNull(Calibration.adjusted(initial, Side.Bite, initial.outside))
        assertNull(Calibration.adjusted(initial, Side.Bite, initial.bite))
        val altered = initial.bite.copy(factor = 6f)
        assertNull(Calibration.adjusted(initial, Side.Bite, altered))
        assertNull(Calibration.adjusted(initial.copy(bite = altered), Side.Bite, initial.bite))
    }

    @Test fun dialsCanSelectEveryPairInOrder() {
        for (side in Side.entries) {
            val options = Calibration.options(side)
            assertEquals(options.size, options.distinctBy { it.level }.size)
            val groups = options.groupBy { it.sweep }
            assertEquals(groups.keys.sorted(), groups.keys.toList())
            for ((sweep, entries) in groups) {
                assertTrue(Calibration.changeSweep(side, initial[side], sweep) in entries)
                assertEquals(entries.size, entries.distinctBy { it.vibration }.size)
                assertEquals(entries.sortedBy { it.vibration }, entries)
            }
        }
    }
}
