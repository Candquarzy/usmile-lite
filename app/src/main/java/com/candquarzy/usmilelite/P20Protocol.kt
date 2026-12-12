package com.candquarzy.usmilelite

import java.io.ByteArrayOutputStream

// Only the small subset of the wire format used by P20 PRO settings.
internal object P20Protocol {
    const val SETTINGS = 6
    const val STATUS = 49

    fun matches(name: String) = Regex("P20P-[A-F0-9]{4}", RegexOption.IGNORE_CASE).matches(name)

    // BLE payload byte 0 counts down the remaining 19-byte fragments.
    // The final byte of the reassembled message is the low byte of CRC-16/CCITT-FALSE.
    private fun check(data: ByteArray): Byte {
        var crc = 0xffff
        for (b in data) {
            crc = crc xor ((b.toInt() and 255) shl 8)
            repeat(8) {
                crc = ((crc shl 1) xor (if (crc and 0x8000 != 0) 0x1021 else 0)) and 0xffff
            }
        }
        return crc.toByte()
    }

    fun packets(message: ByteArray): List<ByteArray> {
        require(message.size in 2..151)
        val bytes = message + check(message)
        val last = bytes.lastIndex / 19
        return (0..last).map { i ->
            byteArrayOf((last - i).toByte()) +
                bytes.copyOfRange(19 * i, minOf(19 * (i + 1), bytes.size))
        }
    }

    class Assembler {
        private var remaining = -1
        private val buffer = ByteArrayOutputStream()

        fun accept(packet: ByteArray): ByteArray? {
            val next = packet.firstOrNull()?.toInt() ?: return null
            if (next != remaining - 1) buffer.reset()
            remaining = next
            if (next !in 0..7 || packet.size !in 2..153 || (next > 0 && packet.size != 20)) {
                clear()
                return null
            }
            buffer.write(packet, 1, packet.size - 1)
            if (next > 0) return null
            val bytes = buffer.toByteArray()
            clear()
            if (bytes.size !in 3..152 || bytes[0].toInt() != 8) return null
            val data = bytes.copyOf(bytes.size - 1)
            return data.takeIf { check(it) == bytes.last() }
        }

        fun clear() {
            remaining = -1
            buffer.reset()
        }
    }

    private fun number(value: Int): ByteArray {
        require(value in 0..16383)
        return if (value < 128) byteArrayOf(value.toByte())
        else byteArrayOf((value or 128).toByte(), (value ushr 7).toByte())
    }

    fun uint(id: Int, value: Int) = number(id * 8) + number(value)
    fun group(id: Int, body: ByteArray) = number(id * 8 + 2) + number(body.size) + body
    private fun payloadId(command: Int) = when (command) {
        6, 7, 14, 15 -> command + 1
        20, 21, 49, 50 -> command
        else -> throw IllegalArgumentException("Unsupported command")
    }

    fun message(command: Int, body: ByteArray? = null): ByteArray =
        uint(1, command) + (body?.let { group(payloadId(command), it) } ?: byteArrayOf())

    val readSettings get() = message(SETTINGS, group(2, byteArrayOf()))
    val readStatus get() = message(STATUS)

    data class Field(val id: Int, val value: Long? = null, val bytes: ByteArray? = null)

    fun fields(data: ByteArray): List<Field> {
        var pos = 0
        fun take(n: Int): ByteArray {
            require(n in 0..(data.size - pos))
            return data.copyOfRange(pos, pos + n).also { pos += n }
        }
        fun read(): Long {
            var value = 0L
            for (i in 0..9) {
                require(pos < data.size)
                val b = data[pos++].toInt() and 255
                require(i < 9 || b <= 1)
                value = value or ((b and 127).toLong() shl (7 * i))
                if (b < 128) return value
            }
            error("varint")
        }
        return buildList {
            while (pos < data.size) {
                val tag = read()
                require(tag in 8..65535)
                val id = tag.toInt() ushr 3
                add(when (tag.toInt() and 7) {
                    0 -> Field(id, read())
                    1 -> Field(id, bytes = take(8))
                    2 -> Field(id, bytes = take(read().also { require(it in 0..152) }.toInt()))
                    5 -> Field(id, bytes = take(4))
                    else -> throw IllegalArgumentException("wire type")
                })
            }
        }
    }

    fun payload(data: ByteArray, command: Int): List<Field> {
        val root = fields(data)
        require(root.single { it.id == 1 }.value == command.toLong())
        return fields(requireNotNull(root.single { it.id == payloadId(command) }.bytes))
    }
}

internal fun List<P20Protocol.Field>.int(id: Int): Int? =
    singleOrNull { it.id == id }?.value?.takeIf { it in 0..Int.MAX_VALUE.toLong() }?.toInt()
