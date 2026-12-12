package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class BrushSettingsTest {
    @Test fun modeValuesFollowDeviceOrder() {
        val samples = mapOf(
            Mode.Gentle to "000807420612040802180352",
            Mode.Strong to "000807420612040802180273",
            Mode.Daily to "000807420612040802180110",
        )
        for ((mode, sample) in samples) {
            assertArrayEquals(hex(sample), P20Protocol.packets(BrushCommands.mode(mode)).single())
        }
    }

    @Test fun settingsRequireKnownModeAndDuration() {
        val sample = hex("08063a1a1205080110b4011204080218011204080a583e12050814a80100")
        assertEquals(Mode.Daily, BrushSettings.parse(sample)?.mode)
        assertEquals(62, BrushSettings.parse(sample)?.battery)
        assertNull(BrushSettings.parse(sample.clone().also { it[22] = 101 })?.battery)
        assertEquals(180, BrushSettings.parse(sample)?.duration)
        assertNull(BrushSettings.parse(sample.copyOf(12)))
        assertNull(BrushSettings.parse(sample.clone().also { it[16] = 9 }))
        assertNull(BrushSettings.parse(sample.clone().also { it[9] = 0 }))
    }
}
