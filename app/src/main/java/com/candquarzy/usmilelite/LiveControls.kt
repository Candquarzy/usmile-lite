package com.candquarzy.usmilelite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LiveControls(actual: BrushSettings, busy: Boolean, connection: BrushConnection, onDuration: () -> Unit) {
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
            for (side in Side.entries) {
                val p = tuning[side]
                Text("${side.label}　扫动 ${p.sweep}　振动 ${p.vibration}")
            }
        }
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
