package com.candquarzy.usmilelite

import org.junit.Assert.*
import org.junit.Test

internal fun hex(value: String) = value.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

class P20ProtocolTest {
    @Test fun knownReadFrames() {
        assertArrayEquals(hex("0008063a021200e4"), P20Protocol.packets(P20Protocol.readSettings).single())
        assertArrayEquals(hex("000831d4"), P20Protocol.packets(P20Protocol.readStatus).single())
    }

    @Test fun rejectDamageAndMissingFragments() {
        val a = P20Protocol.Assembler()
        val data = P20Protocol.message(20, ByteArray(51) { it.toByte() })
        val packets = P20Protocol.packets(data)
        assertEquals(3, packets.size)
        assertNull(a.accept(packets[0]))
        assertNull(a.accept(packets[2]))
        assertNull(a.accept(packets[0]))
        assertNull(a.accept(packets[1]))
        assertArrayEquals(data, a.accept(packets[2]))
        assertNull(a.accept(hex("000831d5")))
        assertNull(a.accept(byteArrayOf()))
        assertNull(a.accept(byteArrayOf(100)))
    }

    @Test fun decodeValidReplyOnly() {
        val msg = P20Protocol.Assembler().accept(hex("0008063a071205080110b40137"))!!
        val entry = P20Protocol.payload(msg, 6).single()
        assertEquals(180, P20Protocol.fields(entry.bytes!!).int(2))
        assertTrue(runCatching { P20Protocol.payload(msg, 7) }.isFailure)
        assertTrue(runCatching { P20Protocol.fields(hex("3a070000")) }.isFailure)
    }
}
