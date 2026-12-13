package com.candquarzy.usmilelite

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

@Composable
internal fun SideMarker(side: Side) {
    val colors = MaterialTheme.colorScheme
    val outside = side == Side.Outside
    Box(Modifier.size(9.dp).background(
        if (outside) colors.primary else colors.tertiary,
        if (outside) CircleShape else RoundedCornerShape(2.dp),
    ))
}

@Composable
internal fun ModePanel(tuning: Tuning, select: (Mode) -> Unit, open: () -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Label("清洁模式", Modifier.weight(1f))
            Glyph(Symbol.Tune, MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(5.dp))
            Text("极客模式", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
        }
        ModeChoices(tuning.mode, select)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${tuning.mode.label}清洁", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("扫动 / 振动  ·  预览值", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                for (side in Side.entries) {
                    val p = tuning[side].power
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SideMarker(side)
                        Spacer(Modifier.width(6.dp))
                        Text("${side.label}   ${p.sweep} / ${p.vibration}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            PowerMap(tuning[Side.Outside].power, tuning[Side.Bite].power, Modifier.fillMaxWidth(.39f).aspectRatio(1.18f))
        }
        FilledTonalButton(onClick = open, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )) {
            Text("自定义调节", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(5.dp))
            Glyph(Symbol.Arrow, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun ModeChoices(mode: Mode, select: (Mode) -> Unit) {
    Choices(Mode.entries.map { it.label }, mode.ordinal) { select(Mode.entries[it]) }
}

@Composable
internal fun PowerMap(outer: DevicePower, bite: DevicePower, modifier: Modifier) {
    val x by animateFloatAsState(outer.vibration.coerceIn(0f, 14.4f) / 14.4f)
    val y by animateFloatAsState(outer.sweep.coerceIn(0f, 22f) / 22f)
    val u by animateFloatAsState(bite.vibration.coerceIn(0f, 14.4f) / 14.4f)
    val v by animateFloatAsState(bite.sweep.coerceIn(0f, 22f) / 22f)
    val colors = MaterialTheme.colorScheme
    val ink = colors.primary
    Canvas(modifier.background(colors.surface, RoundedCornerShape(20.dp)).padding(10.dp)) {
        val w = size.width
        val h = size.height
        val gridWidth = 1.dp.toPx()
        for (i in 1..3) {
            val t = i / 4f
            drawLine(ink.copy(.12f), Offset(w * t, 0f), Offset(w * t, h), gridWidth)
            drawLine(ink.copy(.12f), Offset(0f, h * t), Offset(w, h * t), gridWidth)
        }
        val a = Offset(x * w, h * (1 - y))
        val b = Offset(u * w, h * (1 - v))
        drawLine(ink.copy(.35f), a, b, 2.dp.toPx())
        val near = (a - b).getDistance() < 12.dp.toPx()
        val outerRadius = if (near) 10.dp.toPx() else 5.dp.toPx()
        drawCircle(ink.copy(.14f), outerRadius + 4.dp.toPx(), a)
        drawCircle(colors.surface, outerRadius + 1.dp.toPx(), a)
        drawCircle(ink, outerRadius, a)
        fun square(color: Color, radius: Float) {
            drawRoundRect(color, b - Offset(radius, radius), Size(radius * 2, radius * 2),
                cornerRadius = CornerRadius(radius * .4f))
        }
        square(colors.tertiary.copy(.14f), 9.dp.toPx())
        square(colors.surface, 6.dp.toPx())
        square(colors.tertiary, 4.5.dp.toPx())
    }
}

@Composable
internal fun TuningEditor(tuning: Tuning, change: (Tuning) -> Unit) {
    var side by rememberSaveable { mutableStateOf(Side.Bite) }
    ModeChoices(tuning.mode) { change(tuning.copy(mode = it)) }
    SurfaceChoices(side) { side = it }
    PowerPicker(tuning[side]) { change(tuning.change(side, it)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { change(tuning.resetMode()) }) { Text("重置本模式两种牙面") }
        Spacer(Modifier.weight(1f))
        Text("仅预览", color = MaterialTheme.colorScheme.primary)
    }
}

internal fun dialValue(arc: Boolean, x: Float, y: Float, width: Float, height: Float, inset: Float): Int {
    val value = if (arc) {
        val radius = min(width / 2 - inset, height * .74f)
        val originY = (height + radius) / 2
        val angle = atan2(abs(x - width / 2), originY - y)
        (angle * 180 / PI.toFloat() - 6) / 64
    } else 1 - (y - inset) / (height - 2 * inset)
    return (value.coerceIn(0f, 1f) * 100).roundToInt()
}

@Composable
internal fun SurfaceChoices(side: Side, enabled: Boolean = true, select: (Side) -> Unit) {
    val faces = listOf(Side.Bite, Side.Outside)
    Choices(faces.map { it.label }, faces.indexOf(side), enabled) { select(faces[it]) }
}

@Composable
internal fun PowerPicker(dials: PowerDials, change: (PowerDials) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PowerControl(Modifier.weight(1.5f), "扫动力度", dials.sweepIndex,
            arc = true, display = dials.power.sweep.toString(), maxValue = Calibration.rows.lastIndex,
            warningAfter = dials.sweepLimit) { change(dials.sweep(it)) }
        PowerControl(Modifier.weight(1f), "振动力度", dials.vibrationIndex,
            arc = false, display = dials.power.vibration.toString(), maxValue = dials.maxVibration,
            warningAfter = dials.maxVibration) { change(dials.vibrate(it)) }
    }
    Text(when {
        dials.maxVibration < 9 -> "当前振动上限为第 ${dials.maxVibration + 1} 档。\n想要更强的振动，请先减小扫动。"
        dials.sweepLimit < 9 -> "扫动超过第 ${dials.sweepLimit + 1} 档时，振动会自动调低。\n拖回原位可恢复之前的振动档位。"
        else -> "左右拖动弧线调扫动，上下滑动调振动。\n点加减号可逐档微调。"
    }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

internal fun sliderStep(percent: Int, scale: Int, limit: Int) =
    (percent * scale / 100f).roundToInt().coerceIn(0, limit)

@Composable
private fun PowerControl(
    modifier: Modifier, label: String, value: Int, arc: Boolean,
    display: String, maxValue: Int, warningAfter: Int, onChange: (Int) -> Unit,
) {
    val scale = Calibration.rows.lastIndex
    val fraction = value.toFloat() / scale
    val warning = MaterialTheme.colorScheme.error
    val active = MaterialTheme.colorScheme.primary
    val onActive = MaterialTheme.colorScheme.onPrimary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val latest by rememberUpdatedState(onChange)
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(24.dp)).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Label(label)
        Text(display, fontWeight = FontWeight.Bold, color = active, fontSize = 28.sp, lineHeight = 36.sp)
        Text("第 ${value + 1} 档", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Canvas(Modifier.fillMaxWidth().height(142.dp).semantics {
            contentDescription = label
            stateDescription = "第 ${value + 1} 档，数值 $display"
            progressBarRangeInfo = ProgressBarRangeInfo((value + 1).toFloat(),
                1f..(maxValue + 1).toFloat(), maxValue - 1)
            setProgress { latest((it.roundToInt() - 1).coerceIn(0, maxValue)); true }
        }.pointerInput(arc, scale, maxValue) {
            val inset = 18.dp.toPx()
            fun update(point: Offset, bounds: IntSize) {
                val percent = dialValue(arc, point.x, point.y, bounds.width.toFloat(), bounds.height.toFloat(), inset)
                latest(sliderStep(percent, scale, maxValue))
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                update(down.position, size)
                drag(down.id) { it.consume(); update(it.position, size) }
            }
        }) {
            val inset = 18.dp.toPx()
            val h = size.height
            val w = size.width
            fun tickColor(index: Int) = when {
                index > warningAfter -> warning
                index <= value -> onActive
                else -> active.copy(.55f)
            }
            fun handle(p: Offset) {
                drawCircle(active, 13.dp.toPx(), p)
                drawCircle(onActive, 8.dp.toPx(), p)
            }
            if (arc) {
                val r = min(w / 2 - inset, h * .74f).coerceAtLeast(1f)
                val origin = Offset(w / 2, (h + r) / 2)
                fun segment(degrees: Float, color: Color) {
                    drawArc(color, 270f - degrees, 2f * degrees, false,
                        origin - Offset(r, r), Size(2 * r, 2 * r),
                        style = Stroke(13.dp.toPx(), cap = StrokeCap.Round))
                }
                val degrees = 6f + fraction * 64f
                if (warningAfter < scale) {
                    segment(70f, warning.copy(.35f))
                    segment(6f + (warningAfter + .5f) / scale * 64f, track)
                } else segment(70f, track)
                segment(degrees, active)
                for (i in 0..scale) {
                    val theta = (6f + i * 64f / scale) * PI.toFloat() / 180
                    for (sign in listOf(-1, 1)) {
                        drawCircle(tickColor(i), 2.dp.toPx(), origin + Offset(sign * r * sin(theta), -r * cos(theta)))
                    }
                }
                val angle = degrees * PI.toFloat() / 180
                for (sign in listOf(-1, 1)) {
                    handle(origin + Offset(sign * r * sin(angle), -r * cos(angle)))
                }
                repeat(5) { index ->
                    val bar = (6 + (2 - abs(index - 2)) * 4).dp.toPx()
                    val mid = origin + Offset((index - 2) * 7.dp.toPx(), -6.dp.toPx())
                    drawLine(active, mid - Offset(0f, bar / 2), mid + Offset(0f, bar / 2), 3.dp.toPx(), StrokeCap.Round)
                }
            } else {
                val bottom = Offset(w / 2, h - inset)
                val thumb = Offset(w / 2, h - inset - (h - 2 * inset) * fraction)
                fun point(i: Int) = Offset(w / 2, h - inset - (h - 2 * inset) * i / scale)
                if (maxValue < scale) {
                    drawLine(warning.copy(.35f), point(maxValue), point(scale), 16.dp.toPx(), StrokeCap.Round)
                }
                drawLine(track, bottom, point(maxValue), 16.dp.toPx(), StrokeCap.Round)
                drawLine(active, bottom, thumb, 16.dp.toPx(), StrokeCap.Round)
                for (i in 0..scale) {
                    drawCircle(tickColor(i), 2.dp.toPx(), point(i))
                }
                handle(thumb)
            }
        }
        Row {
            TextButton(onClick = { onChange(value - 1) }, enabled = value > 0,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "减小$label" },
                contentPadding = PaddingValues(0.dp)) { Text("−", fontSize = 24.sp) }
            TextButton(onClick = { onChange(value + 1) }, enabled = value < maxValue,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "增大$label" },
                contentPadding = PaddingValues(0.dp)) { Text("+", fontSize = 24.sp) }
        }
    }
}
