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

enum class Sheet(val label: String) {
    Tune("自定义调节"), Duration("刷牙时长"), Report("刷牙报告"), Head("刷头状态"),
    Guide("使用指南"), Device("设备信息"), Reset("重置预览设置")
}

private val tuningSaver = Saver<Tuning, IntArray>({ it.encode() }, { Tuning.decode(it) })

@Composable
fun Dashboard(
    screen: Screen, connection: BrushConnection, denied: Boolean,
    scan: () -> Unit, settings: () -> Unit, copy: () -> Unit,
) {
    var sheet by rememberSaveable { mutableStateOf<Sheet?>(null) }
    var tuning by rememberSaveable(stateSaver = tuningSaver) { mutableStateOf(Tuning()) }
    var duration by rememberSaveable { mutableIntStateOf(180) }
    var left by rememberSaveable { mutableStateOf(true) }
    var travel by rememberSaveable { mutableStateOf(false) }
    var fresh by rememberSaveable { mutableStateOf(false) }
    val phase = screen.phase
    val offline = phase == Phase.Idle
    val searching = phase == Phase.Scanning || phase == Phase.Selection
    val connected = phase == Phase.Connected
    var expandPreview by rememberSaveable(phase) { mutableStateOf(false) }
    val live = screen.actual
    val preview = offline || (connected && live == null && expandPreview)
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    LaunchedEffect(phase) {
        sheet = null
        scroll.scrollTo(0)
    }
    BackHandler(!offline && sheet == null) {
        if (expandPreview) expandPreview = false else connection.reset()
    }
    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(scroll).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("我的牙刷", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold)
                Surface(
                    color = if (preview) Color(0xffffe3b1) else colors.primaryContainer,
                    contentColor = if (preview) Color(0xff664008) else colors.onPrimaryContainer,
                    shape = RoundedCornerShape(22.dp),
                ) {
                    Text(when {
                        preview -> "本地预览"
                        live != null -> if (screen.syncing) "同步中" else "设备控制"
                        connected -> "只读连接"
                        searching -> "附近设备"
                        else -> "正在连接"
                    }, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
            DeviceCard(screen) {
                when {
                    offline -> scan()
                    phase == Phase.Scanning -> connection.finishScan()
                    else -> connection.reset()
                }
            }
            screen.note?.let { Text(it, color = colors.onSurfaceVariant) }
            if (denied && offline) TextButton(onClick = settings) { Text("打开应用设置") }
            if (phase in listOf(Phase.Connecting, Phase.Scanning, Phase.Reading)) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (searching) Devices(screen, scan, connection::connect)
            if (live != null) {
                LiveControls(live, screen.syncing, connection,
                    onDuration = { sheet = Sheet.Duration }, onTune = { sheet = Sheet.Tune })
            } else if (connected) {
                Panel {
                    Label("只读连接")
                    Text("这台设备暂时只能读取标准信息。预览调节只在手机上生效。")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { sheet = Sheet.Device }) { Text("查看蓝牙服务") }
                        Spacer(Modifier.weight(1f))
                        FilledTonalButton(onClick = { expandPreview = !expandPreview }) {
                            Text(if (expandPreview) "收起预览" else "预览调节")
                        }
                    }
                }
            }
            if (preview) {
                ModePanel(tuning, { tuning = tuning.copy(mode = it) }, { sheet = Sheet.Tune })
                DeviceOptions(duration, left, travel, fresh,
                    onSelect = { sheet = it }, onHand = { left = it }, onTravel = { travel = it })
            } else if (connected) {
                DeviceLinks(false) { sheet = it }
            }
        }
    }

    val open = sheet ?: return
    DetailSheet(open, onClose = { sheet = null }) {
        when (open) {
            Sheet.Tune -> when {
                live?.tuning != null -> LiveTuningEditor(live.mode, live.tuning) { side, power ->
                    connection.setPower(live.mode, side, power)
                    sheet = null
                }
                preview -> TuningEditor(tuning) { tuning = it }
                else -> Text("请重新连接牙刷。")
            }
            Sheet.Duration -> DurationEditor(live?.duration ?: duration, live != null) {
                if (live != null) connection.setDuration(it) else duration = it
                sheet = null
            }
            Sheet.Head -> HeadDetail(fresh) { fresh = true; sheet = null }
            Sheet.Reset -> {
                Text("恢复本地示例的三组参数、旅行模式、刷牙时长、惯用手和刷头状态。不会更改牙刷。")
                Button(onClick = {
                    tuning = Tuning()
                    duration = 180
                    travel = false
                    left = true
                    fresh = false
                    sheet = null
                }, modifier = Modifier.fillMaxWidth()) { Text("重置预览") }
            }
            Sheet.Guide -> {
                Label("预览调节")
                Text("选择呵护、日常或强效清洁，再打开自定义调节。拖动扇形两侧调节扫动，拖动竖条调节振动。两种牙面分别设置，修改只在本地预览中生效。")
                Label("连接牙刷")
                Text("唤醒牙刷，点「连接牙刷」并允许蓝牙权限。若系统已连接牙刷，可直接选择标有「手机已连接」的设备。切到后台会断开本应用的连接。")
                Label("设备维护")
                Text("本应用不执行固件更新、恢复出厂设置或解绑。需要这些操作时请使用官方 App。")
            }
            Sheet.Report -> ReportDetail()
            Sheet.Device -> {
                screen.selected?.let { Text("蓝牙名称　${it.name}") }
                Text("型号　${if (offline) "P20 PRO（预览）" else screen.modelText}")
                Text("固件　${screen.firmwareText}")
                Text("电量　${screen.batteryText}")
                Text("固件更新、恢复出厂设置和解绑请在官方 App 中进行。", color = colors.onSurfaceVariant)
                if (connected) {
                    Label("蓝牙服务")
                    Text(screen.services.ifBlank { "没有可用的服务信息" },
                        style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = copy) { Text("复制设备信息") }
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(screen: Screen, action: () -> Unit) {
    val phase = screen.phase
    Surface(shape = RoundedCornerShape(34.dp), color = MaterialTheme.colorScheme.primaryContainer) {
        Box(Modifier.fillMaxWidth()) {
            BrushArt(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.46f).height(178.dp))
            Column(
                Modifier.fillMaxWidth(.63f).padding(start = 22.dp, top = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(when (phase) {
                    Phase.Idle -> "笑容加  /  未连接"
                    Phase.Scanning, Phase.Selection -> "发现 ${screen.devices.size} 台设备"
                    Phase.Connecting -> "正在连接"
                    Phase.Reading -> "读取设备信息"
                    Phase.Connected -> "已连接  ·  电量 ${screen.batteryText}"
                }, style = MaterialTheme.typography.labelLarge)
                Text(screen.info.model ?: screen.selected?.name ?: "P20 PRO",
                    fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(5.dp))
                Button(onClick = action, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp)) {
                    Glyph(Symbol.Bluetooth, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(when (phase) {
                        Phase.Idle -> "连接牙刷"
                        Phase.Scanning -> "停止搜索"
                        Phase.Connected -> "断开连接"
                        else -> "取消"
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailSheet(sheet: Sheet, onClose: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onClose, sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        sheetGesturesEnabled = sheet != Sheet.Tune,
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sheet.label, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) { Glyph(Symbol.Close, modifier = Modifier.size(24.dp)
                    .semantics { contentDescription = "关闭" }) }
            }
            body()
        }
    }
}
