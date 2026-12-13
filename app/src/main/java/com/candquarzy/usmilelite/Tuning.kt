package com.candquarzy.usmilelite

enum class Mode(val label: String) {
    Gentle("呵护"), Daily("日常"), Strong("强效")
}

enum class Side(val label: String) {
    Outside("内外齿面"), Bite("咬合面")
}

// Local preview positions, kept separate from the connected brush.
private val examples = listOf(
    PowerDials(2, 2), PowerDials(2, 3),
    PowerDials(5, 4), PowerDials(4, 6),
    PowerDials(7, 5), PowerDials(6, 7),
)

private fun index(mode: Mode, side: Side) = mode.ordinal * Side.entries.size + side.ordinal

internal data class Tuning(
    val mode: Mode = Mode.Daily,
    private val powers: List<PowerDials> = examples,
) {
    init { require(powers.size == Mode.entries.size * Side.entries.size) }

    operator fun get(side: Side) = powers[index(mode, side)]

    fun change(side: Side, value: PowerDials) = copy(
        powers = powers.toMutableList().apply { set(index(mode, side), value) },
    )

    fun resetMode() = Side.entries.fold(this) { result, side ->
        result.change(side, examples[index(mode, side)])
    }

    fun encode() = intArrayOf(mode.ordinal, *powers.flatMap { listOf(it.sweepIndex, it.preferredVibration) }.toIntArray())

    companion object {
        fun decode(data: IntArray): Tuning {
            // A restored task might still contain the old percentage-based preview.
            if (data.size != 1 + 2 * examples.size || data.first() !in Mode.entries.indices ||
                data.drop(1).any { it !in 0..9 }
            ) return Tuning()
            return Tuning(Mode.entries[data.first()], data.drop(1).chunked(2).map { PowerDials(it[0], it[1]) })
        }
    }
}

val durations = listOf(120, 150, 180, 210, 240)
fun durationLabel(seconds: Int) = "${seconds / 60} 分钟" + if (seconds % 60 == 0) "" else " ${seconds % 60} 秒"
