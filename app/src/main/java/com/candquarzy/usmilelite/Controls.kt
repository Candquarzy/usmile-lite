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

private val outsideColor = Color(0xff435acb)
private val biteColor = Color(0xffc44e28)

@Composable
fun ModePanel(tuning: Tuning, select: (Mode) -> Unit) {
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
                    val p = tuning[side]
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).background(if (side == Side.Outside) outsideColor else biteColor, CircleShape))
                        Spacer(Modifier.width(6.dp))
                        Text("${side.label}   ${p.sweep} / ${p.vibration}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            PowerMap(tuning, Modifier.fillMaxWidth(.39f).aspectRatio(1.18f))
        }
    }
}

@Composable
private fun ModeChoices(mode: Mode, select: (Mode) -> Unit) {
    Choices(Mode.entries.map { it.label }, mode.ordinal) { select(Mode.entries[it]) }
}

@Composable
private fun PowerMap(tuning: Tuning, modifier: Modifier) {
    val outer = tuning[Side.Outside]
    val bite = tuning[Side.Bite]
    val x by animateFloatAsState(outer.vibration / 100f)
    val y by animateFloatAsState(outer.sweep / 100f)
    val u by animateFloatAsState(bite.vibration / 100f)
    val v by animateFloatAsState(bite.sweep / 100f)
    val ink = MaterialTheme.colorScheme.primary
    Canvas(modifier.background(ink.copy(.08f), RoundedCornerShape(20.dp)).padding(10.dp)) {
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
        fun marker(point: Offset, color: Color, radius: Float) {
            drawCircle(color.copy(.14f), radius * 1.8f, point)
            drawCircle(Color.White, radius + 1.5.dp.toPx(), point)
            drawCircle(color, radius, point)
        }
        marker(a, outsideColor, if ((a - b).getDistance() < 10.dp.toPx()) 9.dp.toPx() else 5.dp.toPx())
        marker(b, biteColor, 5.dp.toPx())
    }
}
