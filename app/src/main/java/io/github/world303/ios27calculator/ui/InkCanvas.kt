package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.world303.ios27calculator.data.InkStroke

/**
 * Apple Math Notes handwriting canvas: freehand strokes drawn with the finger, with the
 * orange result shown beside the last stroke once recognition produced an answer.
 */
@Composable
fun InkCanvas(
    strokes: List<InkStroke>,
    inkColor: Color,
    inkWidthDp: Float,
    palette: CalcPalette,
    result: String?,
    onAddStroke: (InkStroke) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    var current by remember { mutableStateOf(listOf<Offset>()) }
    val latestAdd by rememberUpdatedState(onAddStroke)
    val latestColor by rememberUpdatedState(inkColor)
    val latestWidth by rememberUpdatedState(inkWidthDp)

    Box(
        modifier.then(if (!interactive) Modifier else Modifier.pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { offset -> current = listOf(offset) },
                onDrag = { change, _ ->
                    change.consume()
                    current = current + change.position
                },
                onDragEnd = {
                    val pts = current
                    if (pts.isNotEmpty()) {
                        latestAdd(
                            InkStroke(
                                pts = pts.flatMap { listOf(it.x, it.y) },
                                color = (latestColor.toArgb().toLong() and 0xFFFFFFFFL),
                                width = latestWidth,
                            )
                        )
                    }
                    current = emptyList()
                },
                onDragCancel = { current = emptyList() },
            )
        })
    ) {
        Canvas(Modifier.fillMaxSize()) {
            fun drawStroke(pts: List<Float>, color: Color, widthDp: Float) {
                if (pts.size < 2) return
                val w = widthDp.dp.toPx()
                val c = color
                if (pts.size == 2) {
                    drawCircle(c, radius = w / 2f, center = Offset(pts[0], pts[1]))
                    return
                }
                val path = Path()
                path.moveTo(pts[0], pts[1])
                var i = 2
                while (i + 1 < pts.size) {
                    path.lineTo(pts[i], pts[i + 1])
                    i += 2
                }
                drawPath(path, c, style = Stroke(width = w, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            strokes.forEach { drawStroke(it.pts, Color(it.color.toInt()), it.width) }
            if (current.isNotEmpty()) {
                drawStroke(current.flatMap { listOf(it.x, it.y) }, latestColor, latestWidth)
            }
            if (!result.isNullOrEmpty() && strokes.isNotEmpty()) {
                val last = strokes.last().pts
                var maxX = 0f
                var minY = Float.MAX_VALUE
                var maxY = 0f
                var j = 0
                while (j + 1 < last.size) {
                    maxX = maxOf(maxX, last[j])
                    minY = minOf(minY, last[j + 1])
                    maxY = maxOf(maxY, last[j + 1])
                    j += 2
                }
                val style = TextStyle(
                    fontFamily = CalcFontFamily,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFFF9F0A),
                )
                val laid = measurer.measure(text = result, style = style, maxLines = 1, softWrap = false)
                var x = maxX + 10.dp.toPx()
                if (x + laid.size.width > size.width - 8.dp.toPx()) {
                    x = size.width - laid.size.width - 8.dp.toPx()
                }
                var y = (minY + maxY) / 2f - laid.size.height / 2f
                if (y < 0f) y = 0f
                if (y + laid.size.height > size.height) y = size.height - laid.size.height
                drawText(laid, topLeft = Offset(x.coerceAtLeast(0f), y))
            }
        }
    }
}
