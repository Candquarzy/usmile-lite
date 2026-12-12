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
    val preview = phase == Phase.Idle
    val searching = phase == Phase.Scanning || phase == Phase.Selection
    val connected = phase == Phase.Connected
    val colors = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    LaunchedEffect(phase) {
        sheet = null
        scroll.scrollTo(0)
    }
    BackHandler(!preview && sheet == null) { connection.reset() }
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
                        connected -> "只读连接"
                        searching -> "附近设备"
                        else -> "正在连接"
                    }, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
            DeviceCard(screen) {
                when {
                    preview -> scan()
                    phase == Phase.Scanning -> connection.finishScan()
                    else -> connection.reset()
                }
            }
            screen.note?.let { Text(it, color = colors.onSurfaceVariant) }
            if (denied && preview) TextButton(onClick = settings) { Text("打开应用设置") }
            if (phase in listOf(Phase.Connecting, Phase.Scanning, Phase.Reading)) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            when {
                searching -> Devices(screen, scan, connection::connect)
                preview -> {
                    ModePanel(tuning, { tuning = tuning.copy(mode = it) }, { sheet = Sheet.Tune })
                    DeviceOptions(duration, left, travel, fresh,
                        onSelect = { sheet = it }, onHand = { left = it }, onTravel = { travel = it })
                }
                connected -> {
                    Panel {
                        Label("只读连接")
                        Text("目前只能读取设备公开的标准信息，无法同步清洁模式、旅行模式或其他设置。")
                        Text("固件版本  ${screen.info.firmware ?: "未知"}")
                        TextButton(onClick = copy) { Text("复制型号、固件与蓝牙服务信息") }
                    }
                }
            }
        }
    }

    val open = sheet ?: return
    DetailSheet(open, onClose = { sheet = null }) {
        when (open) {
            Sheet.Tune -> TuningEditor(tuning) { tuning = it }
            Sheet.Duration -> DurationEditor(duration) { duration = it; sheet = null }
            Sheet.Head -> HeadDetail(fresh) { fresh = true; sheet = null }
            Sheet.Report -> ReportDetail()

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
                    Phase.Connected -> screen.info.battery?.let { "已连接  ·  电量 $it%" } ?: "已连接  ·  电量未知"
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
