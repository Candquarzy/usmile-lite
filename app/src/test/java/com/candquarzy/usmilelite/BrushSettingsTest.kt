package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class BrushSettingsTest {
    @Test fun changingOneSettingChecksAllOtherSettingsExceptBattery() {
        val tuning = DeviceTuning(Calibration.options(Side.Outside).first(), Calibration.options(Side.Bite).first())
        val expected = BrushSettings(Mode.Daily, 150, 63, left = true, travel = false, tuning = tuning)
        assertTrue(expected.matchesReadback(expected.copy(battery = 62), false))
        for (changed in listOf(
            expected.copy(mode = Mode.Gentle), expected.copy(duration = 120), expected.copy(left = false),
            expected.copy(travel = true), expected.copy(tuning = null),
            expected.copy(tuning = tuning.copy(bite = Calibration.options(Side.Bite).last())),
        )) assertFalse(expected.matchesReadback(changed, false))
        val switched = expected.copy(mode = Mode.Strong)
        val other = tuning.copy(outside = Calibration.options(Side.Outside).last())
        assertTrue(switched.matchesReadback(switched.copy(tuning = other), true))
        assertFalse(switched.matchesReadback(expected.copy(tuning = other), true))
    }

    @Test fun onlyConfirmedReadbackDisplaysSuccess() {
        val pending = Screen(syncState = SyncState.Busy, actual = BrushSettings(Mode.Gentle, 150, 50))
        val reported = BrushSettings(Mode.Daily, 180, 50)
        val mismatch = pending.received(reported, false)
        assertEquals(reported, mismatch.actual)
        assertFalse(mismatch.syncing)
        assertEquals(SyncState.Mismatch, mismatch.syncState)
        assertNotNull(mismatch.note)
        assertEquals(SyncState.Ready, pending.received(reported, null).syncState)
        val confirmed = pending.received(reported, true)
        assertEquals(SyncState.Confirmed, confirmed.syncState)
        assertNull(confirmed.note)
    }

    @Test fun travelRequestAndFeedbackAreDifferentCommands() {
        assertArrayEquals(hex("00080e7a0408011803be"), P20Protocol.packets(BrushCommands.travel(true)).single())
        assertArrayEquals(hex("00080e7a021803fd"), P20Protocol.packets(BrushCommands.travel(false)).single())
        assertArrayEquals(hex("00080f82010218035e"), P20Protocol.packets(BrushCommands.readTravel).single())
        assertEquals(true, BrushSettings.parseTravel(hex("080f82010408011803")))
        assertEquals(false, BrushSettings.parseTravel(hex("080f8201021803")))
        assertNull(BrushSettings.parseTravel(BrushCommands.travel(false)))
    }

    @Test fun handFlagUsesProtobufDefaultForRight() {
        assertArrayEquals(hex("000832920300aa"), P20Protocol.packets(BrushCommands.hand(false)).single())
        assertArrayEquals(hex("000832920302080192"), P20Protocol.packets(BrushCommands.hand(true)).single())
        assertEquals(true, BrushSettings.parseHand(P20Protocol.message(49, hex("08012804"))))
        assertEquals(false, BrushSettings.parseHand(P20Protocol.message(49, hex("2804"))))
        assertNull(BrushSettings.parseHand(P20Protocol.message(49, hex("0803"))))
    }

    @Test fun durationRangeAndEncoding() {
        assertTrue(runCatching { BrushCommands.duration(149) }.isFailure)
        assertArrayEquals(hex("000807420712050801109601d2"), P20Protocol.packets(BrushCommands.duration(150)).single())
        assertArrayEquals(hex("00080742071205080110b40156"), P20Protocol.packets(BrushCommands.duration(180)).single())
        for (seconds in durations) {
            val group = P20Protocol.payload(BrushCommands.duration(seconds), 7).single()
            assertEquals(seconds, P20Protocol.fields(group.bytes!!).int(2))
        }
    }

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
