package com.candquarzy.usmilelite

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
internal fun PaletteButton(expanded: Boolean, onClick: () -> Unit) {
    FilledTonalIconToggleButton(
        checked = expanded, onCheckedChange = { onClick() },
        modifier = Modifier.semantics {
            contentDescription = "颜色设置"
            stateDescription = if (expanded) "已展开" else "已收起"
        },
    ) { Glyph(Symbol.Palette, modifier = Modifier.size(24.dp)) }
}

@Composable
internal fun ColorPanel(
    expanded: Boolean, appearance: Appearance, change: (Appearance) -> Unit, close: () -> Unit,
) {
    AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        val colors = MaterialTheme.colorScheme
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Surface(onClick = close, color = colors.surfaceContainer, shape = RoundedCornerShape(5.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconTile(Symbol.Dropper)
                    Column(Modifier.weight(1f)) {
                        Label("颜色")
                        val mode = if (appearance.mode == ThemeMode.Auto) "跟随系统" else appearance.mode.label
                        Text("$mode · ${appearance.accent.label}", color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Glyph(Symbol.Arrow, colors.onSurfaceVariant,
                        Modifier.size(20.dp).rotate(-90f).semantics { contentDescription = "收起颜色设置" })
                }
            }
            Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(5.dp)) {
                ThemeModes(appearance.mode) { change(appearance.copy(mode = it)) }
            }
            Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(5.dp)) {
                AccentStrip(appearance) { change(appearance.copy(accent = it)) }
            }
        }
    }
}

@Composable
internal fun IconTile(icon: Symbol) {
    Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { Glyph(icon) }
    }
}

@Composable
private fun ThemeModes(selected: ThemeMode, select: (ThemeMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
        val labelsFit = maxWidth >= 288.dp * LocalDensity.current.fontScale
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            ThemeMode.entries.forEach { mode ->
                val active = mode == selected
                val start = if (active || mode == ThemeMode.Auto) 28.dp else 7.dp
                val end = if (active || mode == ThemeMode.Black) 28.dp else 7.dp
                Surface(
                    selected = active, onClick = { select(mode) },
                    color = if (active) colors.primary else colors.surface,
                    contentColor = if (active) colors.onPrimary else colors.onSurface,
                    shape = RoundedCornerShape(start, end, end, start),
                    modifier = Modifier.weight(1f).semantics {
                        role = Role.RadioButton
                        if (!labelsFit) contentDescription = mode.label
                    },
                ) {
                    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
                        ModeIcon(mode)
                        if (labelsFit) Text(mode.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeIcon(mode: ThemeMode) {
    val ink = LocalContentColor.current
    when (mode) {
        ThemeMode.Light -> Glyph(Symbol.Sun)
        ThemeMode.Dark -> Glyph(Symbol.Moon)
        ThemeMode.Auto, ThemeMode.Black -> Canvas(Modifier.size(21.dp)) {
            if (mode == ThemeMode.Black) drawCircle(ink, size.width * .45f) else {
                val stroke = 1.7.dp.toPx()
                drawCircle(ink, (size.width - stroke) / 2, style = Stroke(stroke))
                drawArc(ink, 90f, 180f, true)
            }
        }
    }
}

@Composable
private fun AccentStrip(appearance: Appearance, select: (Accent) -> Unit) {
    val system = systemSeed()
    val dark = appearance.mode.isDark(isSystemInDarkTheme())
    val options = Accent.entries.filter { it != Accent.System || system != null }
    val scroll = rememberLazyListState((options.indexOf(appearance.accent) - 1).coerceAtLeast(0))
    LazyRow(Modifier.fillMaxWidth().selectableGroup(), state = scroll,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(options, key = { it.name }) { accent ->
            val selected = accent == appearance.accent
            val seed = if (accent == Accent.System) checkNotNull(system) else accent.seed
            val preview = remember(seed, dark) { appearance.scheme(seed, dark) }
            val colors = MaterialTheme.colorScheme
            Surface(
                selected = selected, onClick = { select(accent) }, color = colors.surface,
                shape = RoundedCornerShape(20.dp),
                border = if (selected) BorderStroke(2.dp, colors.primary) else null,
                modifier = Modifier.semantics { role = Role.RadioButton },
            ) {
                Column(Modifier.widthIn(min = 70.dp).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(46.dp)) {
                            drawCircle(preview.primaryContainer)
                            drawArc(preview.tertiaryContainer, 0f, 180f, true)
                            drawCircle(preview.primary, size.width * .24f)
                        }
                        if (selected) Glyph(Symbol.Check, preview.onPrimary, Modifier.size(16.dp))
                    }
                    Text(accent.label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
