package com.candquarzy.usmilelite

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val connection by viewModels<BrushConnection>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val screen by connection.screen.collectAsStateWithLifecycle()
            var denied by rememberSaveable { mutableStateOf(false) }
            val enable = rememberLauncherForActivityResult(StartActivityForResult()) {
                if (it.resultCode == RESULT_OK) connection.scan() else connection.reset("需要开启蓝牙才能搜索牙刷。")
            }
            @android.annotation.SuppressLint("MissingPermission")
            fun start() {
                denied = !connection.permitted()
                if (denied) connection.reset("请允许附近设备权限。Android 11 及以下需要定位权限。")
                else if (getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == false) {
                    enable.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                } else connection.scan()
            }
            val request = rememberLauncherForActivityResult(RequestMultiplePermissions()) { start() }
            val colors = if (isSystemInDarkTheme()) darkColorScheme(
                primary = Color(0xff94e4cd), onPrimary = Color(0xff00382f),
                primaryContainer = Color(0xff104c43), onPrimaryContainer = Color(0xffb3f7e0),
                surface = Color(0xff101815), onSurface = Color(0xffe1efe9),
                surfaceContainer = Color(0xff1d2925), onSurfaceVariant = Color(0xffbdcec7),
            ) else lightColorScheme(
                primary = Color(0xff006357), onPrimary = Color.White,
                primaryContainer = Color(0xffb8f2dc), onPrimaryContainer = Color(0xff063d35),
                surface = Color(0xfff3f8f5), onSurface = Color(0xff132f28),
                surfaceContainer = Color.White, onSurfaceVariant = Color(0xff4e645e),
            )
            MaterialExpressiveTheme(colorScheme = colors) {
                Surface(Modifier.fillMaxSize()) {
                    Dashboard(screen, connection, denied,
                        scan = { if (connection.permitted()) start() else request.launch(permissions) },
                        settings = {
                            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                        },
                        copy = {
                            getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("设备信息", screen.report()))
                            if (android.os.Build.VERSION.SDK_INT < 33) {
                                Toast.makeText(this, "已复制型号、固件与服务信息", Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && connection.screen.value.phase != Phase.Idle) {
            connection.reset("已停止蓝牙连接。")
        }
    }
}

@Composable
internal fun Devices(screen: Screen, scan: () -> Unit, connect: (Nearby) -> Unit) {
    var showAll by remember { mutableStateOf(false) }
    val choices = screen.devices.filter { showAll || it.suggested }
    Text("请选择自己的牙刷", style = MaterialTheme.typography.titleMedium)
    if (choices.isEmpty()) Text("未找到匹配名称。可查看全部设备，或关闭官方 App 后重试。")
    for (item in choices) {
        Surface(onClick = { connect(item) }, shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    val detail = item.signal?.let { "$it dBm" } ?: "手机已连接"
                    Text("地址末尾 ${item.address.takeLast(5)}  ·  $detail", fontSize = 13.sp)
                }
                Text("连接", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
    TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "仅看匹配名称" else "显示全部可连接设备") }
    if (screen.phase == Phase.Selection) OutlinedButton(onClick = scan) { Text("重新搜索") }
}
