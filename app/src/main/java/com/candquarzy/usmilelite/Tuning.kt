package com.candquarzy.usmilelite

// Values are normalized UI examples, never sent to a Bluetooth characteristic.
enum class Mode(val label: String) {
    Gentle("呵护"), Daily("日常"), Strong("强效")
}

enum class Side(val label: String) {
    Outside("内外齿面"), Bite("咬合面")
}

data class Power(val sweep: Int, val vibration: Int) {
    init {
        require(sweep in 0..100 && vibration in 0..100)
    }
}

private val examples = listOf(
    Power(26, 22), Power(31, 38),
    Power(57, 48), Power(47, 73),
    Power(74, 72), Power(65, 86),
)

private fun index(mode: Mode, side: Side) = mode.ordinal * Side.entries.size + side.ordinal

data class Tuning(
    val mode: Mode = Mode.Daily,
    private val powers: List<Power> = examples,
) {
    init { require(powers.size == Mode.entries.size * Side.entries.size) }

    operator fun get(side: Side) = powers[index(mode, side)]

    fun change(side: Side, value: Power) = copy(
        powers = powers.toMutableList().apply { set(index(mode, side), value) },
    )

    fun resetMode() = Side.entries.fold(this) { result, side ->
        result.change(side, examples[index(mode, side)])
    }

    fun encode() = intArrayOf(mode.ordinal, *powers.flatMap { listOf(it.sweep, it.vibration) }.toIntArray())

    companion object {
        fun decode(data: IntArray) = Tuning(
            Mode.entries[data.first()],
            data.drop(1).chunked(2).map { Power(it[0], it[1]) },
        )
    }
}

val durations = listOf(120, 150, 180, 210, 240)
fun durationLabel(seconds: Int) = "${seconds / 60} 分钟" + if (seconds % 60 == 0) "" else " ${seconds % 60} 秒"
