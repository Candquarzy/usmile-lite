package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class TuningTest {
    @Test fun allSixProfilesHaveIndependentSweepAndVibration() {
        var tuning = Tuning()
        for (mode in Mode.entries) for (side in Side.entries) {
            val n = mode.ordinal * 2 + side.ordinal
            tuning = tuning.copy(mode = mode).change(side, Power(n, 100 - n))
        }
        val restored = Tuning.decode(tuning.encode())
        assertEquals(tuning, restored)
        for (mode in Mode.entries) for (side in Side.entries) {
            val n = mode.ordinal * 2 + side.ordinal
            assertEquals(Power(n, 100 - n), restored.copy(mode = mode)[side])
        }
    }

    @Test fun resetIsLimitedToTheSelectedMode() {
        val initial = Tuning()
        val strong = initial.copy(mode = Mode.Strong).change(Side.Bite, Power(4, 5))
        val daily = strong.copy(mode = Mode.Daily)
            .change(Side.Outside, Power(0, 0)).change(Side.Bite, Power(100, 100))
        assertEquals(strong.copy(mode = Mode.Daily), daily.resetMode())
    }

    @Test fun omitUnknownOrInvalidStandardFields() {
        assertEquals(62, BrushInfo().decode(LEVEL, byteArrayOf(62)).battery)
        assertNull(BrushInfo().decode(LEVEL, byteArrayOf(-1)).battery)
        assertNull(BrushInfo().decode(LEVEL, byteArrayOf(1, 2)).battery)
        assertEquals("P20 PRO", BrushInfo().decode(MODEL, "P20 PRO\u0000".toByteArray()).model)
        assertNull(BrushInfo().decode(FIRMWARE, "1\u0003a".toByteArray()).firmware)
    }
}
