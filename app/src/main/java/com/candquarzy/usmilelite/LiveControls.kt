package com.candquarzy.usmilelite

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Graph coordinates only. The preview percentages are never encoded as device settings.
private fun DevicePower.plot() = Power((sweep * 5).toInt().coerceIn(0, 100),
    (vibration * 6).toInt().coerceIn(0, 100))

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
                        val dot = if (side == Side.Outside) outsideColor else biteColor
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).background(dot, CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Text("${side.label}  ${p.sweep} / ${p.vibration}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                PowerMap(tuning.outside.plot(), tuning.bite.plot(), Modifier.fillMaxWidth(.36f).aspectRatio(1.18f))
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
    Panel {
        OptionRow(Symbol.Timer, "刷牙时长", Modifier.clickable(enabled = !busy, onClick = onDuration)) {
            Text(durationLabel(actual.duration), color = MaterialTheme.colorScheme.primary)
            Glyph(Symbol.Arrow)
        }
        actual.left?.let { isLeft ->
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f))
            OptionRow(Symbol.Hand, "惯用手") {
                Box(Modifier.width(134.dp)) {
                    Choices(listOf("左", "右"), if (isLeft) 0 else 1, enabled = !busy) {
                        connection.setHand(it == 0)
                    }
                }
            }
        }
        actual.travel?.let { enabled ->
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f))
            OptionRow(Symbol.Plane, "旅行模式", Modifier.toggleable(
                enabled, enabled = !busy, role = Role.Switch, onValueChange = connection::setTravel,
            )) {
                Switch(enabled, onCheckedChange = null, enabled = !busy)
            }
        }
    }
}

@Composable
internal fun LiveTuningEditor(mode: Mode, tuning: DeviceTuning, sync: (Side, DevicePower) -> Unit) {
    var side by remember { mutableStateOf(Side.Bite) }
    val original = tuning[side]
    val options = Calibration.options(side)
    var draft by remember(mode, tuning, side) { mutableStateOf(original) }
    val changed = draft != original
    Label("${mode.label}清洁  ·  原值 ${original.sweep} / ${original.vibration}")
    Choices(Side.entries.map { it.label }, side.ordinal, enabled = !changed) { side = Side.entries[it] }
    if (original !in options) {
        Text("尚未验证此牙面的当前组合，已保留牙刷原值。")
        return
    }
    val sweeps = options.map { it.sweep }.distinct()
    val vibrations = options.filter { it.sweep == draft.sweep }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PowerControl(Modifier.weight(1.5f), "扫动力度", sweeps.indexOf(draft.sweep),
            arc = true, display = draft.sweep.toString(), maxValue = sweeps.lastIndex) {
            draft = Calibration.changeSweep(side, draft, sweeps[it])
        }
        PowerControl(Modifier.weight(1f), "振动力度", vibrations.indexOf(draft),
            arc = false, display = draft.vibration.toString(), maxValue = vibrations.lastIndex) {
            draft = vibrations[it]
        }
    }
    Text("仅提供实机记录的组合。调节扫动时，振动会匹配最接近的可用值。同步只更改当前牙面。",
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { draft = original }, enabled = changed, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("撤销调整")
        }
        Button(onClick = { sync(side, draft) }, enabled = changed,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp), shapes = ButtonDefaults.shapes()) {
            Text("同步到牙刷")
        }
    }
}
