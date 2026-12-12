package com.candquarzy.usmilelite

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LiveControls(actual: BrushSettings, busy: Boolean, connection: BrushConnection) {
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
        Text("${actual.mode.label}清洁  ·  ${durationLabel(actual.duration)}")
    }
}
