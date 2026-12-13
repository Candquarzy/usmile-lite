package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class TuningTest {
    @Test fun previewRestoresPreferredPositionWithoutImportingOldPercentageValues() {
        val preview = Tuning().change(Side.Bite, PowerDials(9, 9))
        val restored = Tuning.decode(preview.encode())[Side.Bite]
        assertEquals(96, restored.power.level)
        assertEquals(60, restored.sweep(5).power.level)
        assertEquals(Tuning(), Tuning.decode(intArrayOf(0, 100, 55, 40, 73, 20, 90, 0, 20, 0, 0, 0, 0)))
        assertEquals(Tuning(), Tuning.decode(intArrayOf()))
    }

    @Test fun allSixProfilesHaveIndependentSweepAndVibration() {
        var tuning = Tuning()
        for (mode in Mode.entries) for (side in Side.entries) {
            val n = mode.ordinal * 2 + side.ordinal
            tuning = tuning.copy(mode = mode).change(side, PowerDials(n, 9 - n))
        }
        val restored = Tuning.decode(tuning.encode())
        assertEquals(tuning, restored)
        for (mode in Mode.entries) for (side in Side.entries) {
            val n = mode.ordinal * 2 + side.ordinal
            assertEquals(PowerDials(n, 9 - n), restored.copy(mode = mode)[side])
        }
    }

    @Test fun resetIsLimitedToTheSelectedMode() {
        val initial = Tuning()
        val strong = initial.copy(mode = Mode.Strong).change(Side.Bite, PowerDials(4, 5))
        val daily = strong.copy(mode = Mode.Daily)
            .change(Side.Outside, PowerDials(0, 0)).change(Side.Bite, PowerDials(9, 9))
        assertEquals(strong.copy(mode = Mode.Daily), daily.resetMode())
    }

    @Test fun mirroredArcDragsAreEqualAndClamped() {
        fun angle(x: Float, y: Float) = dialValue(true, x, y, 200f, 140f, 18f)
        assertEquals(angle(50f, 60f), angle(150f, 60f))
        assertEquals(0, angle(100f, 0f))
        assertEquals(100, angle(-20f, 160f))
        assertTrue(angle(158f, 60f) > angle(120f, 60f))
    }

    @Test fun verticalControlClampsOutsideTheTrack() {
        fun slider(y: Float) = dialValue(false, 20f, y, 80f, 140f, 18f)
        assertEquals(100, slider(-50f))
        assertEquals(50, slider(70f))
        assertEquals(0, slider(154f))
    }

    @Test fun durationsUseTheObservedHalfMinuteSteps() {
        assertEquals((120..240 step 30).toList(), durations)
        assertEquals("2 分钟 30 秒", durationLabel(150))
        assertEquals("3 分钟", durationLabel(180))
    }

    @Test fun shortenOnlyBluetoothBaseIds() {
        assertEquals("0x2A19", LEVEL.displayId())
        val custom = java.util.UUID.fromString("00002a19-1234-1000-8000-00805f9b34fb")
        assertEquals(custom.toString(), custom.displayId())
    }

    @Test fun missingFieldsDifferFromFailedReadsAndNeverUsePreviewValues() {
        val screen = Screen(fields = mapOf(LEVEL to ReadStatus.Missing, FIRMWARE to ReadStatus.Failed))
        assertEquals("无标准字段", screen.batteryText)
        assertEquals("读取失败", screen.firmwareText)
        assertEquals("未读取", screen.modelText)
        assertEquals("0%", screen.copy(info = BrushInfo(battery = 0)).batteryText)
    }

    @Test fun omitUnknownOrInvalidStandardFields() {
        assertEquals(62, BrushInfo().decode(LEVEL, byteArrayOf(62)).battery)
        assertNull(BrushInfo().decode(LEVEL, byteArrayOf(-1)).battery)
        assertNull(BrushInfo().decode(LEVEL, byteArrayOf(1, 2)).battery)
        assertEquals("P20 PRO", BrushInfo().decode(MODEL, "P20 PRO\u0000".toByteArray()).model)
        assertNull(BrushInfo().decode(FIRMWARE, "1\u0003a".toByteArray()).firmware)
    }
}
