package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

class TuningTest {
    @Test fun omitUnknownOrInvalidStandardFields() {
        assertEquals(62, BrushInfo().decode(LEVEL, byteArrayOf(62)).battery)
        assertNull(BrushInfo().decode(LEVEL, byteArrayOf(-1)).battery)
        assertNull(BrushInfo().decode(LEVEL, byteArrayOf(1, 2)).battery)
        assertEquals("P20 PRO", BrushInfo().decode(MODEL, "P20 PRO\u0000".toByteArray()).model)
        assertNull(BrushInfo().decode(FIRMWARE, "1\u0003a".toByteArray()).firmware)
    }
}
