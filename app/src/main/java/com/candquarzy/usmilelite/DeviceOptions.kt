package com.candquarzy.usmilelite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DeviceOptions(
    duration: Int, left: Boolean, travel: Boolean, fresh: Boolean,
    onSelect: (Sheet) -> Unit, onHand: (Boolean) -> Unit, onTravel: (Boolean) -> Unit,
) {
    DevicePreferences(duration, left, travel, enabled = true,
        onDuration = { onSelect(Sheet.Duration) }, onHand = onHand, onTravel = onTravel)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Metric(Modifier.weight(1f), Symbol.Chart, "刷牙报告", "92 分", "2:50  ·  覆盖 96%", false) {
            onSelect(Sheet.Report)
        }
        Metric(Modifier.weight(1f), Symbol.Brush, "刷头状态", if (fresh) "100%" else "78%",
            if (fresh) "已使用 0 天" else "已使用 20 天", true) { onSelect(Sheet.Head) }
    }
    DeviceLinks(true, onSelect)
    Text("预览仅在本机演示，不会写入牙刷。", Modifier.padding(horizontal = 6.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun DevicePreferences(
    duration: Int, left: Boolean?, travel: Boolean?, enabled: Boolean, onDuration: () -> Unit,
    onHand: (Boolean) -> Unit, onTravel: (Boolean) -> Unit,
) {
    SettingsGroup {
        OptionRow(Symbol.Timer, "刷牙时长", Modifier.clickable(enabled = enabled, onClick = onDuration)) {
            Text(durationLabel(duration), color = MaterialTheme.colorScheme.primary)
            Glyph(Symbol.Arrow)
        }
        if (left != null) {
            OptionRow(Symbol.Hand, "惯用手") {
                Box(Modifier.width(134.dp)) {
                    Choices(listOf("左", "右"), if (left) 0 else 1, enabled) { onHand(it == 0) }
                }
            }
        }
        if (travel != null) {
            OptionRow(Symbol.Plane, "旅行模式",
                Modifier.toggleable(travel, enabled = enabled, role = Role.Switch, onValueChange = onTravel)) {
                Switch(travel, onCheckedChange = null, enabled = enabled)
            }
        }
    }
}

@Composable
private fun OptionRow(
    icon: Symbol, label: String, modifier: Modifier = Modifier, action: @Composable RowScope.() -> Unit,
) {
    Surface(shape = RoundedCornerShape(5.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon)
            Spacer(Modifier.width(12.dp))
            Label(label, Modifier.weight(1f))
            action()
        }
    }
}

@Composable
fun DeviceLinks(preview: Boolean, onSelect: (Sheet) -> Unit) {
    SettingsGroup {
        val items = buildList {
            add(Symbol.Info to Sheet.Device)
            add(Symbol.Book to Sheet.Guide)
            if (preview) add(Symbol.Reset to Sheet.Reset)
        }
        items.forEach { (symbol, sheet) ->
            OptionRow(symbol, sheet.label, Modifier.clickable { onSelect(sheet) }) { Glyph(Symbol.Arrow) }
        }
    }
}

@Composable
private fun Metric(
    modifier: Modifier, icon: Symbol, title: String, value: String, caption: String,
    tertiary: Boolean, onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(26.dp),
        color = if (tertiary) colors.tertiaryContainer else colors.secondaryContainer,
        contentColor = if (tertiary) colors.onTertiaryContainer else colors.onSecondaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(icon)
                Spacer(Modifier.width(5.dp))
                Label(title, Modifier.weight(1f))
                Text("示例", style = MaterialTheme.typography.labelSmall)
            }
            Text(value, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
            Text(caption, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun DurationEditor(seconds: Int, live: Boolean, onSave: (Int) -> Unit) {
    var draft by rememberSaveable { mutableIntStateOf(seconds) }
    Column(Modifier.selectableGroup()) {
        durations.forEach { value ->
            Row(Modifier.fillMaxWidth().selectable(value == draft, role = Role.RadioButton,
                onClick = { draft = value }).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(value == draft, onClick = null)
                Spacer(Modifier.width(12.dp))
                Text(durationLabel(value))
            }
        }
    }
    Button(onClick = { onSave(draft) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Text(if (live) "同步到牙刷" else "确认预览时长")
    }
}

@Composable
fun ReportDetail() {
    Text("示例报告，未读取真实刷牙记录。")
    Label("本次评分　92 分")
    Label("刷牙时长　2 分 50 秒")
    Label("覆盖范围　96%")
    LinearProgressIndicator(progress = { .96f }, modifier = Modifier.fillMaxWidth())
}

@Composable
fun HeadDetail(fresh: Boolean, onReset: () -> Unit) {
    Text("刷头示例数据，未读取真实使用记录。")
    Label(if (fresh) "已使用 0 天　·　清洁力 100%" else "已使用 20 天　·　清洁力 78%")
    LinearProgressIndicator(progress = { if (fresh) 1f else .78f }, modifier = Modifier.fillMaxWidth())
    OutlinedButton(onClick = onReset, enabled = !fresh) { Text("模拟更换刷头") }
}
