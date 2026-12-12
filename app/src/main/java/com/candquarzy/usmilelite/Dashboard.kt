package com.candquarzy.usmilelite

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Dashboard(
    screen: Screen, connection: BrushConnection, denied: Boolean,
    scan: () -> Unit, settings: () -> Unit, copy: () -> Unit,
) {
    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp)) {
        Text("我的牙刷", style = MaterialTheme.typography.headlineMedium)
        if (screen.phase == Phase.Idle) {
            Button(onClick = scan) { Text("搜索牙刷") }
            if (denied) TextButton(onClick = settings) { Text("打开应用设置") }
        } else {
            Button(onClick = { connection.reset() }) { Text("取消") }
            when (screen.phase) {
                Phase.Scanning, Phase.Selection -> Devices(screen, scan, connection::connect)
                Phase.Connected -> {
                    Text("已连接 · 只读")
                    Text(screen.info.battery?.let { "电量 $it%" } ?: "电量未知")
                    TextButton(onClick = copy) { Text("复制设备信息") }
                }
                else -> LinearProgressIndicator()
            }
        }
        screen.note?.let { Text(it) }
    }
}
