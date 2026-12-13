package com.candquarzy.usmilelite

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
internal fun CustomAccent(appearance: Appearance, apply: (Color) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val selected = appearance.accent == Accent.Custom
    Surface(onClick = { editing = true }, shape = RoundedCornerShape(5.dp), color = colors.surfaceContainer,
        modifier = Modifier.semantics { this.selected = selected }) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(Symbol.Palette)
            Column(Modifier.weight(1f)) {
                Text("自定义强调色", style = MaterialTheme.typography.titleMedium)
                Text(if (selected) "#${appearance.custom.hexRgb()}" else "色相与 RGB 色值",
                    color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            if (selected) Glyph(Symbol.Check, colors.primary)
            Glyph(Symbol.Arrow, colors.onSurfaceVariant)
        }
    }
    if (editing) AccentDialog(appearance, dismiss = { editing = false }) {
        apply(it)
        editing = false
    }
}

private fun Color.hue(): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[0]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccentDialog(appearance: Appearance, dismiss: () -> Unit, apply: (Color) -> Unit) {
    var hex by rememberSaveable { mutableStateOf(appearance.custom.hexRgb()) }
    val hue = remember { SliderState((parseAccent(hex) ?: appearance.custom).hue(), trackRange = 0f..360f) }
    val seed = parseAccent(hex)
    val dark = appearance.mode.isDark(isSystemInDarkTheme())
    val preview = remember(seed, appearance, dark) { appearance.scheme(seed ?: appearance.custom, dark) }
    val spectrum = remember { Brush.horizontalGradient((0..6).map { Color.hsv(it * 60f, .68f, .9f) }) }
    AlertDialog(
        onDismissRequest = dismiss, title = { Text("自定义强调色") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(22.dp), color = preview.primaryContainer,
                    contentColor = preview.onPrimaryContainer) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("配色预览", Modifier.weight(1f))
                        for (color in listOf(preview.primary, preview.secondary, preview.tertiary)) {
                            Box(Modifier.size(24.dp).background(color, CircleShape))
                        }
                    }
                }
                Slider(
                    state = hue,
                    onValueChange = {
                        hue.value = it
                        hex = Color.hsv(it, .68f, .9f).hexRgb()
                    },
                    modifier = Modifier.semantics { contentDescription = "色相" },
                    track = { Box(Modifier.fillMaxWidth().height(16.dp).background(spectrum, CircleShape)) },
                    thumb = {
                        Box(Modifier.size(26.dp).background(seed ?: appearance.custom, CircleShape)
                            .border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape))
                    },
                )
                OutlinedTextField(
                    value = hex, onValueChange = { text ->
                        hex = text.trim().removePrefix("#")
                        parseAccent(hex)?.let { hue.value = it.hue() }
                    },
                    modifier = Modifier.fillMaxWidth(), singleLine = true, isError = seed == null,
                    prefix = { Text("#") }, label = { Text("六位色值") }, placeholder = { Text("009B85") },
                )
            }
        },
        confirmButton = {
            Button(enabled = seed != null, onClick = { seed?.let(apply) }) { Text("应用") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("取消") } },
    )
}
