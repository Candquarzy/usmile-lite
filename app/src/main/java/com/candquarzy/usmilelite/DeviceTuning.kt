package com.candquarzy.usmilelite

import java.nio.ByteBuffer
import java.nio.ByteOrder

// Treat the two linked calibration fields as part of the device value, not UI percentages.
data class DevicePower(
    val vibration: Float, val frequency: Float, val sweep: Float, val factor: Float, val level: Int,
)

data class DeviceTuning(val outside: DevicePower, val bite: DevicePower) {
    operator fun get(side: Side) = if (side == Side.Outside) outside else bite

    companion object {
        fun request(mode: Mode) = P20Protocol.message(20, P20Protocol.uint(1, mode.wireId))

        fun parse(mode: Mode, response: ByteArray): DeviceTuning? = runCatching {
            val fields = P20Protocol.payload(response, 20)
            require(fields.int(1) == mode.wireId)
            val sides = fields.filter { it.id == 2 }.map { P20Protocol.fields(requireNotNull(it.bytes)) }
            fun readSide(id: Int): DevicePower {
                val values = sides.single { it.int(1) == id }
                fun float(field: Int): Float {
                    val bytes = requireNotNull(values.single { it.id == field }.bytes)
                    require(bytes.size == 4)
                    return ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).float.also {
                        require(it.isFinite() && it > 0)
                    }
                }
                return DevicePower(float(2), float(3), float(4), float(5), requireNotNull(values.int(6)))
            }
            DeviceTuning(readSide(3), readSide(2))
        }.getOrNull()
    }
}
