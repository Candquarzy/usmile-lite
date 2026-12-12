package com.candquarzy.usmilelite

enum class Phase { Idle, Scanning, Selection }

data class Nearby(val name: String, val address: String, val signal: Int) {
    val suggested get() = listOf("usmile", "笑容加", "p20").any { name.contains(it, ignoreCase = true) }
}

data class Screen(
    val phase: Phase = Phase.Idle,
    val devices: List<Nearby> = emptyList(),
    val note: String? = null,
)
