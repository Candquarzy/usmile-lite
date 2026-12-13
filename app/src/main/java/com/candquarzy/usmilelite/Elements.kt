package com.candquarzy.usmilelite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class Symbol(val path: String) {
    Palette("M12 2 A10 10 0 1 0 12 22 Q15 22 14 19 C12 16 14 14 17 14 H19 C25 14 22 2 12 2Z M6 12 V12.5 M9 7 V7.5 M14 6 V6.5 M18 9 V9.5"),
    Swatches("M3 3 H10 V18 A3.5 3.5 0 1 1 3 18 Z M3 9 H10 M3 14 H10 M6.5 18 V18.2 M10 10 L16 4 L21 9 L10 20 M15 15 H21 V21 H8"),
    Ruler("M2 15 L15 2 L22 9 L9 22Z M6 11 L9 14 M9 8 L11 10 M12 5 L15 8"),
    Dropper("M13 5 L19 11 M15 7 L19 3 Q22 2 21 5 L17 9 M14 6 L4 16 L3 21 L8 20 L18 10 M7 13 H14"),
    Sun("M12 7 A5 5 0 1 0 12.01 7 M12 1 V3 M12 21 V23 M1 12 H3 M21 12 H23 M4 4 L6 6 M18 18 L20 20 M4 20 L6 18 M18 6 L20 4"),
    Moon("M21 14 A9.5 9.5 0 0 1 10 3 A9.5 9.5 0 1 0 21 14Z"),
    Bluetooth("M5 6 L17 18 L12 22 V2 L17 6 L5 18"),
    Arrow("M9 6 L15 12 L9 18"),
    Timer("M9 2 H15 M12 6 A8 8 0 1 0 12.01 6 M12 10 V14 L15 16 M18 8 L20 6"),
    Plane("M12 2 Q14 2 14 9 L22 14 V16 L14 14 L13 19 L16 21 V22 L12 21 L8 22 V21 L11 19 L10 14 L2 16 V14 L10 9 Q10 2 12 2Z"),
    Tune("M3 7 H7 M11 7 H21 M3 17 H13 M17 17 H21 M9 5 A2 2 0 1 0 9.01 5 M15 15 A2 2 0 1 0 15.01 15"),
    Chart("M4 4 V20 H21 M9 15 V10 M14 15 V5 M19 15 V8"),
    Brush("M13 3 H16 V13 L17 15 V22 H12 V15 L13 13 Z M8 4 H13 M7 7 H13 M8 10 H13"),
    Info("M12 2 A10 10 0 1 0 12.01 2 M12 11 V17 M12 7 V7.3"),
    Book("M12 6 Q8 3 2 5 V19 Q8 17 12 20 Q16 17 22 19 V5 Q16 3 12 6 V20"),
    Reset("M4 10 A8.5 8.5 0 1 1 5 17 M4 4 V10 H10"),
    Close("M6 6 L18 18 M18 6 L6 18"),
    Check("M4 12 L10 18 L20 6"),
    Hand("M5 14 L3 11 Q2 8 5 9 L8 12 V5 A1.5 1.5 0 0 1 11 5 V11 V3 A1.5 1.5 0 0 1 14 3 V11 V5 A1.5 1.5 0 0 1 17 5 V12 V8 A1.5 1.5 0 0 1 20 8 V15 A7 7 0 0 1 7 18Z"),
}

@Composable
fun Glyph(symbol: Symbol, tint: Color = LocalContentColor.current, modifier: Modifier = Modifier.size(21.dp)) {
    val path = remember(symbol) { PathParser().parsePathString(symbol.path).toPath() }
    Canvas(modifier) {
        scale(size.minDimension / 24f, Offset.Zero) {
            drawPath(path, tint, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content)
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

@Composable
internal fun IconTile(icon: Symbol) {
    Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { Glyph(icon) }
    }
}

@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
}

@Composable
internal fun ConnectedChoices(
    count: Int, active: Int, select: (Int) -> Unit, enabled: Boolean = true,
    content: @Composable RowScope.(Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        repeat(count) { index ->
            ToggleButton(
                checked = index == active, enabled = enabled, onCheckedChange = { select(index) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                    role = Role.RadioButton
                    selected = index == active
                },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(
                    containerColor = colors.surface, contentColor = colors.onSurface,
                    checkedContainerColor = colors.primary, checkedContentColor = colors.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
            ) { content(index) }
        }
    }
}

@Composable
fun Choices(labels: List<String>, selected: Int, enabled: Boolean = true, select: (Int) -> Unit) {
    ConnectedChoices(labels.size, selected, select, enabled) { index ->
        Text(labels[index], fontWeight = FontWeight.SemiBold)
    }
}
