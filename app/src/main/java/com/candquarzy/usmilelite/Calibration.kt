package com.candquarzy.usmilelite

import kotlin.math.abs

// Keep the observed P20 PRO tuples intact. In particular, a level is not a percentage.
internal object Calibration {
    private fun power(level: Int, sweep: Float, vibration: Float, factor: Float) =
        DevicePower(vibration, 195f, sweep, factor, level)

    private val bite = listOf(
        power(11, 3f, 2.8f, 3.5f),
        power(13, 3f, 5.2f, 3.5f),
        power(15, 3f, 7.7f, 3.5f),
        power(17, 3f, 10.3f, 3.5f),
        power(18, 3f, 11.6f, 3.5f),
        power(20, 3f, 14.4f, 3.5f),
        power(25, 6f, 8.3f, 4f),
        power(29, 6f, 13f, 4f),
        power(31, 9f, 3.3f, 4.4f),
        power(40, 9f, 14.4f, 4.4f),
        power(41, 12f, 3.5f, 4.8f),
        power(50, 12f, 14.4f, 4.8f),
        power(51, 14f, 3.8f, 5.2f),
        power(53, 14f, 6.6f, 5.2f),
        power(55, 14f, 9f, 5.2f),
        power(57, 14f, 11f, 5.2f),
        power(58, 14f, 12f, 5.2f),
        power(59, 14f, 13f, 5.2f),
        power(60, 14f, 14.4f, 5.2f),
    )
    private val outside = listOf(
        power(31, 9f, 3.3f, 4.4f),
        power(32, 9f, 4.6f, 4.4f),
        power(55, 14f, 9f, 5.2f),
        power(58, 14f, 12f, 5.2f),
        power(68, 16f, 12f, 5.6f),
        power(71, 18f, 4.5f, 6f),
        power(72, 18f, 5.8f, 6f),
        power(73, 18f, 7f, 6f),
        power(75, 18f, 9f, 6f),
        power(77, 18f, 11f, 6f),
        power(78, 18f, 12f, 6f),
    )
    fun options(side: Side) = if (side == Side.Bite) bite else outside

    fun changeSweep(side: Side, from: DevicePower, sweep: Float) = options(side)
        .filter { it.sweep == sweep }.minBy { abs(it.vibration - from.vibration) }

    // Require a known starting point so the original setting can be selected again.
    fun adjusted(tuning: DeviceTuning, side: Side, power: DevicePower): DeviceTuning? {
        val allowed = options(side)
        if (tuning[side] !in allowed || power !in allowed || power == tuning[side]) return null
        return when (side) {
            Side.Outside -> tuning.copy(outside = power)
            Side.Bite -> tuning.copy(bite = power)
        }
    }
}
