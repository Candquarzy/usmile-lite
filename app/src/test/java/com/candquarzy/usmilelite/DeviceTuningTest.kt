package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class DeviceTuningTest {
    @Test fun lowestSweepOmitsTwoFieldsAndCanStillBeSaved() {
        val minimum = DevicePower(2.5f, 195f, 0f, 0f, 1)
        // Surface 2, vibration 2.5, frequency 195, level 1. No trial flag.
        assertArrayEquals(hex("0815aa01120801120e080215000020401d000043433001"),
            DeviceTuning.encode(Mode.Daily, Side.Bite, minimum))
    }

    @Test fun missingSweepIsOnlyAcceptedForAnExactLowestRowTuple() {
        val outside = hex("080315000020401d000043433001")
        val bite = hex("080215666666411d00004343300a")
        fun parse(b: ByteArray) = DeviceTuning.parse(Mode.Daily, P20Protocol.message(20,
            P20Protocol.uint(1, 1) + P20Protocol.group(2, outside) + P20Protocol.group(2, b)))
        val result = requireNotNull(parse(bite))
        assertEquals(Calibration.find(1), result.outside)
        assertEquals(Calibration.find(10), result.bite)
        assertNull(parse(bite + hex("2500004040")))
        assertNull(parse(bite + hex("2d00006040")))
        assertNull(parse(bite.clone().also { it[13] = 9 }))
        assertNull(parse(bite.clone().also { it[13] = 20 }))
        assertNull(parse(bite.clone().also { it[10] = 0 }))
    }

    @Test fun everySelectablePairEncodesAndDecodesForBothSurfacesInEveryMode() {
        for (mode in Mode.entries) for (p in Calibration.rows.flatten()) {
            val pairs = Side.entries.map { side ->
                val message = DeviceTuning.encode(mode, side, p)
                val payload = P20Protocol.payload(message, 21)
                assertEquals(mode.wireId, payload.int(1))
                assertTrue(payload.none { it.id == 3 })
                P20Protocol.group(2, payload.single { it.id == 2 }.bytes!!)
            }
            val readback = P20Protocol.message(20, P20Protocol.uint(1, mode.wireId) + pairs[0] + pairs[1])
            assertEquals(DeviceTuning(p, p), DeviceTuning.parse(mode, readback))
        }
    }

    @Test fun saveOneSurfaceDoesNotForceBrushDemonstration() {
        val data = DeviceTuning.encode(Mode.Daily, Side.Bite, DevicePower(14.4f, 195f, 14f, 5.2f, 60))
        val packets = P20Protocol.packets(data)
        assertEquals(2, packets.size)
        assertArrayEquals(hex("010815aa011c08011218080215666666411d0000"), packets[0])
        assertArrayEquals(hex("00434325000060412d6666a640303c23"), packets[1])
        val reply = hex("000815aa011c08011218080215666666411d0000434325000060412d6666a640303c23")
        assertArrayEquals(data, P20Protocol.Assembler().accept(reply))
    }

    @Test fun parseTwoSurfacesWithoutConfusingThem() {
        val data = hex("0814a2013608011218080315000040411d0000434325000090412d0000c040304e" +
            "1218080215666666411d0000434325000060412d6666a640303c")
        val power = DeviceTuning.parse(Mode.Daily, data)!!
        assertEquals(DevicePower(12f, 195f, 18f, 6f, 78), power[Side.Outside])
        assertEquals(DevicePower(14.4f, 195f, 14f, 5.2f, 60), power[Side.Bite])
        assertNull(DeviceTuning.parse(Mode.Strong, data))
        assertNull(DeviceTuning.parse(Mode.Daily, data.copyOf(32)))
        assertArrayEquals(hex("000814a201020801fd"), P20Protocol.packets(DeviceTuning.request(Mode.Daily)).single())
    }
}
