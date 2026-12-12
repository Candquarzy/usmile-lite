package com.candquarzy.usmilelite

internal val Mode.wireId get() = when (this) {
    Mode.Gentle -> 3
    Mode.Daily -> 1
    Mode.Strong -> 2
}

internal object BrushCommands {
    private fun setting(entry: ByteArray) = P20Protocol.message(7, P20Protocol.group(2, entry))

    fun duration(seconds: Int): ByteArray {
        require(seconds in durations)
        return setting(P20Protocol.uint(1, 1) + P20Protocol.uint(2, seconds))
    }

    val readTravel get() = P20Protocol.message(15, P20Protocol.uint(3, 3))

    fun travel(enabled: Boolean): ByteArray {
        val flag = if (enabled) P20Protocol.uint(1, 1) else byteArrayOf()
        return P20Protocol.message(14, flag + P20Protocol.uint(3, 3))
    }

    fun hand(left: Boolean) = P20Protocol.message(50,
        if (left) P20Protocol.uint(1, 1) else byteArrayOf())

    fun mode(mode: Mode) = setting(P20Protocol.uint(1, 2) + P20Protocol.uint(3, mode.wireId))
}

data class BrushSettings(
    val mode: Mode,
    val duration: Int,
    val battery: Int?,
    val left: Boolean? = null,
    val travel: Boolean? = null,
    val tuning: DeviceTuning? = null,
) {
    // Battery can change independently. A mode switch loads that mode's own tuning.
    fun matchesReadback(reported: BrushSettings, modeChanged: Boolean): Boolean =
        copy(battery = reported.battery, tuning = if (modeChanged) reported.tuning else tuning) == reported

    companion object {
        fun parseTravel(response: ByteArray): Boolean? = runCatching {
            val fields = P20Protocol.payload(response, 15)
            require(fields.int(3) == 3)
            when (fields.int(1)) {
                1 -> true
                0 -> false
                null -> if (fields.none { it.id == 1 }) false else null
                else -> null
            }
        }.getOrNull()

        fun parseHand(response: ByteArray): Boolean? = runCatching {
            val fields = P20Protocol.payload(response, P20Protocol.STATUS)
            require(fields.isNotEmpty())
            when (fields.int(1)) {
                1 -> true
                0 -> false
                null -> if (fields.none { it.id == 1 }) false else null
                else -> null
            }
        }.getOrNull()

        fun parse(response: ByteArray): BrushSettings? = runCatching {
            val entries = P20Protocol.payload(response, P20Protocol.SETTINGS)
                .filter { it.id == 2 }.map { P20Protocol.fields(requireNotNull(it.bytes)) }
            val seconds = requireNotNull(entries.single { it.int(1) == 1 }.int(2))
            require(seconds in durations)
            val mode = when (entries.single { it.int(1) == 2 }.int(3)) {
                1 -> Mode.Daily
                2 -> Mode.Strong
                3 -> Mode.Gentle
                else -> error("Unknown mode")
            }
            val battery = entries.singleOrNull { it.int(1) == 10 }?.int(11)?.takeIf { it in 0..100 }
            BrushSettings(mode, seconds, battery)
        }.getOrNull()
    }
}
