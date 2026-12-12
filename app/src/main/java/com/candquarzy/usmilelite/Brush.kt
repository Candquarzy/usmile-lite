package com.candquarzy.usmilelite

import java.util.UUID

enum class SyncState(val label: String) {
    Ready("设备控制"), Busy("同步中"), Confirmed("已同步"), Mismatch("请核对")
}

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

enum class ReadStatus { Missing, Unreadable, Failed, Pending }

fun fieldText(value: String?, status: ReadStatus?): String = value ?: when (status) {
    ReadStatus.Missing -> "无标准字段"
    ReadStatus.Unreadable -> "字段不可读"
    ReadStatus.Failed -> "读取失败"
    ReadStatus.Pending -> "读取中"
    null -> "未读取"
}

data class Screen(
    val phase: Phase = Phase.Idle,
    val devices: List<Nearby> = emptyList(),
    val selected: Nearby? = null,
    val info: BrushInfo = BrushInfo(),
    val actual: BrushSettings? = null,
    val syncState: SyncState = SyncState.Ready,
    val fields: Map<UUID, ReadStatus> = emptyMap(),
    val services: String = "",
    val note: String? = null,
) {
    val syncing get() = syncState == SyncState.Busy

    fun received(settings: BrushSettings, matches: Boolean?): Screen {
        val state = when (matches) {
            true -> SyncState.Confirmed
            false -> SyncState.Mismatch
            null -> SyncState.Ready
        }
        return copy(phase = Phase.Connected, actual = settings, syncState = state,
            note = if (matches == false) "牙刷返回的设置与请求不同，已显示实际值。" else null)
    }

    val modelText get() = fieldText(info.model, fields[MODEL])
    val firmwareText get() = fieldText(info.firmware, fields[FIRMWARE])
    val battery get() = actual?.battery ?: info.battery
    val batteryText get() = fieldText(battery?.let { "$it%" }, fields[LEVEL])

    fun report() = """
        型号：$modelText
        固件：$firmwareText
        电量：$batteryText
    """.trimIndent() + "\n" + services
}
