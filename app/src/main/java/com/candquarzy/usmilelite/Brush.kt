package com.candquarzy.usmilelite

import java.util.UUID

enum class Phase { Idle, Scanning, Selection, Connecting, Reading, Connected }

data class Nearby(val name: String, val address: String, val signal: Int?) {
    val suggested get() = listOf("usmile", "笑容加", "p20").any { name.contains(it, ignoreCase = true) }
}

data class BrushInfo(
    val model: String? = null,
    val firmware: String? = null,
    val battery: Int? = null,
) {
    fun decode(id: UUID, data: ByteArray): BrushInfo {
        fun label() = data.decodeToString().trim { it.isWhitespace() || it == '\u0000' }
            .takeIf { it.isNotEmpty() && it.length <= 64 && it.none(Char::isISOControl) }
        return when (id) {
            MODEL -> copy(model = label())
            FIRMWARE -> copy(firmware = label())
            LEVEL -> copy(battery = data.singleOrNull()?.toInt()?.takeIf { it in 0..100 })
            else -> this
        }
    }
}

private fun standard(hex: String) = UUID.fromString("0000$hex-0000-1000-8000-00805f9b34fb")
fun UUID.displayId(): String {
    val id = toString()
    return if (id.startsWith("0000") && id.endsWith("-0000-1000-8000-00805f9b34fb")) {
        "0x" + id.substring(4, 8).uppercase()
    } else id
}

val MODEL = standard("2a24")
val FIRMWARE = standard("2a26")
val LEVEL = standard("2a19")
val standardReads = listOf(
    standard("180a") to MODEL,
    standard("180a") to FIRMWARE,
    standard("180f") to LEVEL,
)

data class Screen(
    val phase: Phase = Phase.Idle,
    val devices: List<Nearby> = emptyList(),
    val selected: Nearby? = null,
    val info: BrushInfo = BrushInfo(),
    val services: String = "",
    val note: String? = null,
) {
    fun report() = """
        型号：${info.model ?: "未知"}
        固件：${info.firmware ?: "未知"}
    """.trimIndent() + "\n" + services
}
