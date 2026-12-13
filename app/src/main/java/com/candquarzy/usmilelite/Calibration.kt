package com.candquarzy.usmilelite

// Both surfaces returned the same tuples. Each row keeps the official vibration
// positions in order. Ends of rows in the warning region are deliberately absent.
internal object Calibration {
    private fun row(firstLevel: Int, sweep: Float, factor: Float, vararg vibrations: Float) =
        vibrations.mapIndexed { i, value -> DevicePower(value, 195f, sweep, factor, firstLevel + i) }

    val rows = listOf(
        row(1, 0f, 0f, 2.5f, 3.8f, 5.1f, 6.4f, 7.7f, 9f, 10.3f, 11.6f, 13f, 14.4f),
        row(11, 3f, 3.5f, 2.8f, 4f, 5.2f, 6.4f, 7.7f, 9f, 10.3f, 11.6f, 13f, 14.4f),
        row(21, 6f, 4f, 3f, 4.3f, 5.6f, 7f, 8.3f, 9.5f, 10.6f, 11.8f, 13f, 14.4f),
        row(31, 9f, 4.4f, 3.3f, 4.6f, 6f, 7.3f, 8.6f, 9.8f, 10.9f, 12f, 13f, 14.4f),
        row(41, 12f, 4.8f, 3.5f, 5f, 6.3f, 7.6f, 8.8f, 10f, 11f, 12f, 13f, 14.4f),
        row(51, 14f, 5.2f, 3.8f, 5.3f, 6.6f, 7.8f, 9f, 10f, 11f, 12f, 13f, 14.4f),
        row(61, 16f, 5.6f, 4.2f, 5.5f, 6.8f, 8f, 9f, 10f, 11f, 12f, 13f, 14.4f),
        row(71, 18f, 6f, 4.5f, 5.8f, 7f, 8f, 9f, 10f, 11f, 12f),
        row(81, 20f, 6.4f, 4.8f, 6f, 7f, 8f, 9f, 10f, 11f),
        row(91, 22f, 6.8f, 5f, 6f, 7f, 8f, 9f, 10f),
    )
    private val byLevel = rows.flatten().associateBy { it.level }
    fun find(level: Int): DevicePower? = byLevel[level]
    fun supports(power: DevicePower) = find(power.level) == power

    fun adjusted(tuning: DeviceTuning, side: Side, power: DevicePower): DeviceTuning? {
        if (!supports(tuning[side]) || !supports(power) || power == tuning[side]) return null
        return when (side) {
            Side.Outside -> tuning.copy(outside = power)
            Side.Bite -> tuning.copy(bite = power)
        }
    }
}

// Keep the user's vibration position while crossing a shorter row. Moving back
// restores the requested position unless the user explicitly changed vibration.
internal data class PowerDials(val sweepIndex: Int, val preferredVibration: Int) {
    init {
        require(sweepIndex in Calibration.rows.indices && preferredVibration in 0..9)
    }

    val maxVibration = Calibration.rows[sweepIndex].lastIndex
    val vibrationIndex = preferredVibration.coerceAtMost(maxVibration)
    val power = Calibration.rows[sweepIndex][vibrationIndex]
    val sweepLimit = Calibration.rows.indexOfLast { vibrationIndex <= it.lastIndex }

    fun sweep(index: Int) = copy(sweepIndex = index)
    fun vibrate(index: Int) = copy(preferredVibration = index.coerceIn(0, maxVibration))

    companion object {
        fun from(power: DevicePower): PowerDials? {
            if (!Calibration.supports(power)) return null
            val row = Calibration.rows.indexOfFirst { power in it }
            return PowerDials(row, Calibration.rows[row].indexOf(power))
        }
    }
}
