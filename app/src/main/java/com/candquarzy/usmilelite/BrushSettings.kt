package com.candquarzy.usmilelite

data class BrushSettings(val mode: Mode, val duration: Int, val battery: Int?) {
    companion object {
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
