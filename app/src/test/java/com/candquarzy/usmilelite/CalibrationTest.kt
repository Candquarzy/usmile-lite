package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class CalibrationTest {
    @Test fun unavailablePositionsStayAtTheEndOfTheTenStepTrack() {
        for (i in 0..9) {
            val touch = (i * 100 + 4) / 9
            assertEquals(i, sliderStep(touch, 9, 9))
            assertEquals(minOf(i, 5), sliderStep(touch, 9, 5))
        }
        for (row in Calibration.rows.indices) for (column in 0..9) {
            val dials = PowerDials(row, column)
            assertTrue(dials.sweepLimit >= row)
            assertTrue(dials.vibrationIndex <= dials.maxVibration)
            assertEquals(Calibration.rows[row][minOf(column, dials.maxVibration)], dials.power)
        }
        assertEquals(6, PowerDials(0, 9).sweepLimit)
        assertEquals(7, PowerDials(0, 7).sweepLimit)
        assertEquals(9, PowerDials(0, 5).sweepLimit)
    }

    private fun power(level: Int) = requireNotNull(Calibration.find(level))
    private val initial = DeviceTuning(power(78), power(60))

    @Test fun everyAvailableCombinationHasAUniqueLevelAndRoundTrips() {
        val rows = Calibration.rows
        assertEquals(listOf(10, 10, 10, 10, 10, 10, 10, 8, 7, 6), rows.map { it.size })
        assertEquals(91, rows.flatten().distinctBy { it.level }.size)
        assertTrue(rows.zipWithNext().all { (a, b) -> a.first().sweep < b.first().sweep })
        for ((i, row) in rows.withIndex()) {
            assertTrue(row.zipWithNext().all { (a, b) -> a.sweep == b.sweep && a.vibration < b.vibration })
            for ((j, p) in row.withIndex()) {
                assertEquals(PowerDials(i, j), PowerDials.from(p))
                assertEquals(p, PowerDials(i, j).power)
                for (side in Side.entries) {
                    if (initial[side] == p) continue
                    val after = Calibration.adjusted(initial, side, p)!!
                    assertEquals(p, after[side])
                    assertEquals(initial, Calibration.adjusted(after, side, initial[side]))
                }
            }
        }
    }

    @Test fun sweepRetainsColumnEvenWhenNearestNumericValueWouldSwitchColumns() {
        val start = PowerDials.from(power(12))!!
        val target = PowerDials.from(power(52))!!
        assertEquals(4f, start.power.vibration)
        assertEquals(5.3f, start.sweep(target.sweepIndex).power.vibration)
        assertEquals(start, target.sweep(start.sweepIndex))
    }

    @Test fun crossingLimitRestoresPreferredPositionUnlessVibrationIsAdjusted() {
        val start = PowerDials.from(power(60))!!
        val limited = start.sweep(Calibration.rows.lastIndex)
        assertEquals(power(96), limited.power)
        assertEquals(start, limited.sweep(start.sweepIndex))
        assertEquals(power(54), limited.vibrate(3).sweep(start.sweepIndex).power)
    }

    @Test fun observedPositionsIncludeAllIntermediateLevels() {
        assertEquals(DevicePower(5.5f, 195f, 16f, 5.6f, 62), power(62))
        assertEquals(DevicePower(10.9f, 195f, 9f, 4.4f, 37), power(37))
        assertEquals(DevicePower(7.6f, 195f, 12f, 4.8f, 44), power(44))
        assertEquals(DevicePower(12f, 195f, 18f, 6f, 78), power(78))
        assertEquals(DevicePower(14.4f, 195f, 14f, 5.2f, 60), power(60))
    }

    @Test fun unknownOrUnchangedParametersCannotBeSent() {
        assertNull(Calibration.adjusted(initial, Side.Bite, initial.bite))
        val altered = initial.bite.copy(factor = 6f)
        assertNull(Calibration.adjusted(initial, Side.Bite, altered))
        assertNull(Calibration.adjusted(initial.copy(bite = altered), Side.Bite, initial.bite))
        for (level in listOf(0, 79, 80, 88, 89, 90, 97, 98, 99, 100, 101)) {
            assertNull(Calibration.find(level))
            val unknown = initial.outside.copy(level = level)
            assertNull(PowerDials.from(unknown))
            assertTrue(runCatching { DeviceTuning.encode(Mode.Daily, Side.Outside, unknown) }.isFailure)
        }
    }
}
