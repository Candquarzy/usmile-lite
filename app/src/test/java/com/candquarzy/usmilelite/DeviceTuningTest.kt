package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class DeviceTuningTest {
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
