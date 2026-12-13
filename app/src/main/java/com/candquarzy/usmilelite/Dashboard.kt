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
import androidx.compose.ui.platform.LocalDensity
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
internal fun Dashboard(
    screen: Screen, connection: BrushConnection, denied: Boolean,
    appearance: Appearance, onAppearanceChange: (Appearance) -> Unit,
    scan: () -> Unit, settings: () -> Unit, copy: () -> Unit,
) {
    var showColors by rememberSaveable { mutableStateOf(false) }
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
    BackHandler(showColors && sheet == null) { showColors = false }
    Box(Modifier.safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(scroll).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val status = when {
                preview -> "本地预览"
                live != null -> screen.syncState.label
                connected -> "只读连接"
                searching -> "附近设备"
                else -> "正在连接"
            }
            DashboardHeader(status, preview, showColors) { showColors = !showColors }
            ColorPanel(showColors, appearance, onAppearanceChange) { showColors = false }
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
                Label("连接牙刷")
                Text("唤醒牙刷，点「连接牙刷」并允许蓝牙权限。核对名称和地址末尾再连接。切到后台会断开本应用的连接。")
                Label("设备控制")
                Text("选择模式、惯用手或旅行模式后会立即同步。调整时长或力度需要点「同步到牙刷」。看到「已同步」表示牙刷返回的设置已核对。")
                Label("自定义调节")
                Text("选择清洁模式和牙面，左右拖动弧线调扫动，上下拖动竖条调振动。每次同步一个牙面。切换牙面前请先同步或撤销调整。")
                Label("本地预览")
                Text("预览刻度仅用于体验操作。连接后会重新读取牙刷设置，预览值不会写入设备。")
                Label("设备维护")
                Text("本应用不执行固件更新、恢复出厂设置或解绑。需要这些操作时请使用官方 App。")
            }
            Sheet.Report -> ReportDetail()
            Sheet.Device -> {
                screen.selected?.let { Text("蓝牙名称　${it.name}") }
                Text("型号　${if (offline) "P20 PRO（预览）" else screen.modelText}")
                Text("固件　${screen.firmwareText}")
                Text("电量　${screen.batteryText}")
                live?.tuning?.let { tuning ->
                    Label("${live.mode.label}清洁 · 设备读数")
                    for (side in Side.entries) {
                        val p = tuning[side]
                        Text("${side.label}　档位 ${p.level}\n扫动 ${p.sweep}　振动 ${p.vibration}　频率 ${p.frequency}　系数 ${p.factor}",
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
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
private fun DashboardHeader(status: String, preview: Boolean, showColors: Boolean, toggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        val stacked = maxWidth < 276.dp * LocalDensity.current.fontScale
        val badge = @Composable {
            Surface(
                color = if (preview) colors.tertiaryContainer else colors.primaryContainer,
                contentColor = if (preview) colors.onTertiaryContainer else colors.onPrimaryContainer,
                shape = RoundedCornerShape(22.dp),
            ) {
                Text(status, Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.labelLarge)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("我的牙刷", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                if (stacked) badge()
            }
            if (!stacked) badge()
            PaletteButton(showColors, toggle)
        }
    }
}

@Composable
private fun DeviceCard(screen: Screen, action: () -> Unit) {
    val phase = screen.phase
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(34.dp), color = colors.primaryContainer) {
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
                Button(
                    onClick = action, shapes = ButtonDefaults.shapes(), modifier = Modifier.heightIn(min = 48.dp),
                    // Primary and primaryContainer can have very similar tones in expressive palettes.
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.onPrimaryContainer, contentColor = colors.primaryContainer,
                    ),
                ) {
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
