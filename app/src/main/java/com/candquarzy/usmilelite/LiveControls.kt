package com.candquarzy.usmilelite

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LiveControls(
    actual: BrushSettings, busy: Boolean, connection: BrushConnection,
    onDuration: () -> Unit, onTune: () -> Unit,
) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("清洁模式", Modifier.weight(1f))
            TextButton(onClick = connection::refresh, enabled = !busy) {
                Text(if (busy) "同步中…" else "刷新设置")
            }
        }
        Choices(Mode.entries.map { it.label }, actual.mode.ordinal, enabled = !busy) {
            connection.selectMode(Mode.entries[it])
        }
        actual.tuning?.let { tuning ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Label("${actual.mode.label}清洁")
                    Text("扫动 / 振动  ·  设备值", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    for (side in Side.entries) {
                        val p = tuning[side]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SideMarker(side)
                            Spacer(Modifier.width(6.dp))
                            Text("${side.label}  ${p.sweep} / ${p.vibration}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                PowerMap(tuning.outside, tuning.bite, Modifier.fillMaxWidth(.36f).aspectRatio(1.18f))
            }
            FilledTonalButton(onClick = onTune, enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )) {
                Glyph(Symbol.Tune, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("自定义调节")
            }
        } ?: Text("未读取到此模式的牙面参数，暂时无法调节力度。")
    }
    DevicePreferences(actual.duration, actual.left, actual.travel, enabled = !busy, onDuration = onDuration,
        onHand = connection::setHand, onTravel = connection::setTravel)
}

@Composable
internal fun LiveTuningEditor(mode: Mode, tuning: DeviceTuning, sync: (Side, DevicePower) -> Unit) {
    var side by remember { mutableStateOf(Side.Bite) }
    val original = tuning[side]
    val initial = PowerDials.from(original)
    var selection by remember(mode, tuning, side) { mutableStateOf(initial) }
    val draft = selection
    val changed = draft != null && draft.power != original
    Label("${mode.label}清洁  ·  原值 ${original.sweep} / ${original.vibration}")
    SurfaceChoices(side, enabled = !changed) { side = it }
    if (draft == null) {
        Text("尚未验证此牙面的当前组合，已保留牙刷原值。")
        return
    }
    PowerPicker(draft) { selection = it }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { selection = initial }, enabled = changed, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("撤销调整")
        }
        Button(onClick = { sync(side, draft.power) }, enabled = changed,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp), shapes = ButtonDefaults.shapes()) {
            Text("同步到牙刷")
        }
    }
}
