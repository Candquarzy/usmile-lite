package com.candquarzy.usmilelite

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

// Draw the handle in a 160 x 176 viewport. Its lower end bleeds into the card edge.
@Composable
fun BrushArt(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val unit = minOf(size.width / 160f, size.height / 176f)
        withTransform({
            translate(size.width - unit * 160f, (size.height - 176f * unit) / 2)
            scale(unit, unit, Offset.Zero)
        }) {
            val ice = Color(0xffe4fff1)
            val teal = Color(0xff52b7a1)
            drawCircle(colors.primary.copy(.16f), 83f, Offset(101f, 113f))
            drawCircle(colors.onPrimaryContainer.copy(.24f), 69f, Offset(101f, 113f), style = Stroke(1.3f))
            drawCircle(colors.onPrimaryContainer.copy(.16f), 98f, Offset(101f, 113f), style = Stroke(1.3f))
            fun spark(x: Float, y: Float, r: Float) {
                drawPath(Path().apply {
                    moveTo(x, y - r)
                    quadraticTo(x, y, x + r, y)
                    quadraticTo(x, y, x, y + r)
                    quadraticTo(x, y, x - r, y)
                    quadraticTo(x, y, x, y - r)
                }, colors.onPrimaryContainer.copy(.8f))
            }
            spark(43f, 43f, 10f)
            spark(31f, 57f, 4f)
            spark(130f, 118f, 7f)
            withTransform({ rotate(19f, Offset(83f, 105f)) }) {
                val rose = Color(0xffefb7ab)
                val shell = Brush.horizontalGradient(
                    listOf(Color(0xffcb9289), Color(0xffffdcd1), Color(0xffffeee9), rose, Color(0xffbf8279)),
                    56f, 110f,
                )
                val neck = Path().apply {
                    moveTo(76f, 18f)
                    cubicTo(76f, 7f, 91f, 7f, 91f, 18f)
                    lineTo(91f, 52f)
                    quadraticTo(91f, 74f, 97f, 91f)
                    lineTo(69f, 91f)
                    quadraticTo(76f, 74f, 76f, 51f)
                    close()
                }
                drawPath(neck, Brush.horizontalGradient(listOf(rose, Color(0xffffede9), rose), 73f, 93f))
                repeat(8) { i ->
                    val start = if (i in 2..5) 59f else 56f
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(if (i % 3 == 0) teal else ice, Color.White, rose), start, 79f),
                        Offset(start, 13f + i * 4.35f), Size(79f - start, 4f), CornerRadius(1.5f),
                    )
                }
                val body = Path().apply {
                    moveTo(69f, 90f)
                    cubicTo(57f, 101f, 56f, 109f, 56f, 137f)
                    lineTo(56f, 245f)
                    lineTo(110f, 245f)
                    lineTo(110f, 137f)
                    cubicTo(110f, 109f, 109f, 101f, 97f, 90f)
                    close()
                }
                withTransform({ translate(4f, 5f) }) { drawPath(body, colors.scrim.copy(.13f)) }
                drawPath(body, shell)
                drawLine(Color(0xff9e6963), Offset(69f, 90f), Offset(97f, 90f), 1.8f)
                drawRoundRect(Color(0xff403336), Offset(67f, 109f), Size(32f, 82f), CornerRadius(16f))
                drawRoundRect(
                    Brush.horizontalGradient(listOf(Color(0xff494349), Color(0xff141c1e)), 68f, 98f),
                    Offset(68.5f, 110.5f), Size(29f, 79f), CornerRadius(15f),
                )
                repeat(4) { i ->
                    drawArc(ice, i * 90f + 6f, 77f, false, Offset(72f, 115f), Size(22f, 22f),
                        style = Stroke(1.8f, cap = StrokeCap.Round))
                }
                repeat(3) { i -> drawCircle(ice, 1.2f, Offset(77f + i * 6f, 146f)) }
                drawCircle(rose, 13f, Offset(83f, 168f))
                drawCircle(Color(0xff302a2c), 11.6f, Offset(83f, 168f))
                drawCircle(Color(0xff5a5052), 9f, Offset(83f, 168f))
            }
        }
    }
}
