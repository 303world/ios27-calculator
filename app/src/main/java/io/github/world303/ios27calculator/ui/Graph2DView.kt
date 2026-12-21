package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.world303.ios27calculator.calc.EvalValue
import io.github.world303.ios27calculator.notes.NotesEngine
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

@Composable
fun Graph2DView(
    rhs: String,
    env: Map<String, EvalValue>,
    xVar: String,
    yVar: String,
    showGrid: Boolean,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggleGrid: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    palette: CalcPalette,
    onDeselect: () -> Unit = {},
) {
    var centerX by remember { mutableFloatStateOf(0f) }
    var centerY by remember { mutableFloatStateOf(0f) }
    var unitDp by remember { mutableFloatStateOf(28f) } // dp per math unit
    // iOS: touch and hold the graphed function, then slide to see each point's x/y.
    var probeX by remember { mutableStateOf<Float?>(null) }
    var settingsMenu by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current.density
    val axisColor = if (palette.dark) Color(0xFF8E8E93) else Color(0xFF8E8E93)
    val gridColor = if (palette.dark) Color(0xFF2C2C2E) else Color(0xFFD1D1D6)
    val labelColor = if (palette.dark) Color(0xFF9A9A9E) else Color(0xFF6C6C70)
    val bgColor = if (palette.dark) Color(0xFF0A0A0B) else Color(0xFFFFFFFF)
    val curveColor = Color(0xFF0A84FF)

    Column(modifier) {
        if (selected) {
            Row(
                Modifier
                    .padding(start = 16.dp, bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (palette.dark) Color(0xFF1F1F21) else Color(0xFFE5E5EA))
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlasmioMenu(
                    expanded = settingsMenu,
                    onExpandedChange = { settingsMenu = it },
                    itemCount = 3,
                    anchor = { open ->
                        GraphToolbarIcon("slider.horizontal.3", open, palette)
                    },
                ) { backdrop, close ->
                    GlasmioMenuItem(androidx.compose.ui.res.stringResource(io.github.world303.ios27calculator.R.string.graph_recenter), {
                        centerX = 0f; centerY = 0f; unitDp = 28f; close()
                    }, backdrop = backdrop)
                    GlasmioMenuItem(androidx.compose.ui.res.stringResource(io.github.world303.ios27calculator.R.string.graph_center_origin), {
                        centerX = 0f; centerY = 0f; close()
                    }, backdrop = backdrop)
                    GlasmioMenuItem(androidx.compose.ui.res.stringResource(io.github.world303.ios27calculator.R.string.graph_equalize), {
                        unitDp = 28f; close()
                    }, backdrop = backdrop)
                }
                GraphToolbarIcon("square.grid.2x2", { onToggleGrid() }, palette, active = showGrid)
                GraphToolbarIcon("plus.square.on.square", { onDuplicate() }, palette)
                GraphToolbarIcon("trash", { onDelete() }, palette, tint = Color(0xFFFF453A))
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(horizontal = 4.dp),
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(xVar) {
                        detectTapGestures(onTap = {
                            if (!selected) onSelect() else onDeselect()
                        })
                    }
                    .pointerInput(xVar) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val px = unitDp * density
                            centerX -= pan.x / px
                            centerY += pan.y / px
                            unitDp = (unitDp * zoom).coerceIn(2f, 800f)
                        }
                    }
                    .pointerInput(xVar, unitDp) {
                        fun mathX(posX: Float): Float =
                            centerX + (posX - size.width / 2f) / (unitDp * density)
                        detectDragGesturesAfterLongPress(
                            onDragStart = { pos -> probeX = mathX(pos.x) },
                            onDrag = { change, _ ->
                                change.consume()
                                probeX = mathX(change.position.x)
                            },
                            onDragEnd = { probeX = null },
                            onDragCancel = { probeX = null },
                        )
                    },
            ) {
                val w = size.width
                val h = size.height
                val px = unitDp * density
                drawRect(color = bgColor)
                val xMin = centerX - (w / 2f) / px
                val xMax = centerX + (w / 2f) / px
                val yMin = centerY - (h / 2f) / px
                val yMax = centerY + (h / 2f) / px

                fun sx(x: Double): Float = (w / 2f + (x - centerX) * px).toFloat()
                fun sy(y: Double): Float = (h / 2f - (y - centerY) * px).toFloat()

                val step = niceStep(px)
                var guard = 0

                if (showGrid) {
                    var gx = floor(xMin / step) * step
                    guard = 0
                    while (gx <= xMax && guard < 400) {
                        if (abs(gx) > step * 0.001) {
                            val x = sx(gx)
                            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                        }
                        gx += step; guard++
                    }
                    var gy = floor(yMin / step) * step
                    guard = 0
                    while (gy <= yMax && guard < 400) {
                        if (abs(gy) > step * 0.001) {
                            val y = sy(gy)
                            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                        }
                        gy += step; guard++
                    }
                }

                // Axes
                val axisY = if (yMin <= 0.0 && yMax >= 0.0) sy(0.0) else if (yMin > 0) h else 0f
                val axisX = if (xMin <= 0.0 && xMax >= 0.0) sx(0.0) else if (xMin > 0) 0f else w
                drawLine(axisColor, Offset(0f, axisY), Offset(w, axisY), strokeWidth = 1.5f * density)
                drawLine(axisColor, Offset(axisX, 0f), Offset(axisX, h), strokeWidth = 1.5f * density)

                // Tick labels
                val labelStyle = TextStyle(fontFamily = CalcFontFamily, color = labelColor, fontSize = 11.sp)
                var tx = floor(xMin / step) * step
                guard = 0
                var labelIndex = 0
                while (tx <= xMax && guard < 400) {
                    if (abs(tx) > step * 0.001) {
                        val label = formatTick(tx, step)
                        val layout = textMeasurer.measure(AnnotatedString(label), labelStyle)
                        val px0 = sx(tx) - layout.size.width / 2f
                        val py0 = (axisY + 3f * density).coerceIn(0f, h - layout.size.height)
                        drawText(layout, topLeft = Offset(px0, py0))
                    }
                    tx += step; guard++
                }
                var ty = floor(yMin / step) * step
                guard = 0
                while (ty <= yMax && guard < 400) {
                    if (abs(ty) > step * 0.001) {
                        val label = formatTick(ty, step)
                        val layout = textMeasurer.measure(AnnotatedString(label), labelStyle)
                        val px0 = (axisX - layout.size.width - 3f * density).coerceAtLeast(0f)
                        val py0 = sy(ty) - layout.size.height / 2f
                        if (py0 > -layout.size.height && py0 < h) {
                            drawText(layout, topLeft = Offset(px0, py0))
                        }
                    }
                    ty += step; guard++
                }

                // Curve
                val path = Path()
                var penDown = false
                var lastPy = 0f
                val stepPx = 1.5f
                var pxPos = 0f
                while (pxPos <= w) {
                    val x = centerX + (pxPos - w / 2f) / px
                    val y = NotesEngine.evalGraph2D(rhs, env, xVar, x.toDouble())
                    if (y != null && y.isFinite()) {
                        val yf = y.toFloat()
                        val yPix = (h / 2f - (yf - centerY) * px).toFloat()
                        if (yPix > -h * 3 && yPix < h * 4 && abs(yPix - lastPy) < h * 2) {
                            if (!penDown) {
                                path.moveTo(pxPos, yPix)
                                penDown = true
                            } else {
                                path.lineTo(pxPos, yPix)
                            }
                            lastPy = yPix
                        } else {
                            penDown = false
                        }
                    } else {
                        penDown = false
                    }
                    pxPos += stepPx
                }
                drawPath(
                    path = path,
                    color = curveColor,
                    style = Stroke(width = 2.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // Coordinate probe bubble (long-press + slide on the curve).
                val probe = probeX
                if (probe != null) {
                    val py = NotesEngine.evalGraph2D(rhs, env, xVar, probe.toDouble())
                    if (py != null && py.isFinite()) {
                        val cx = sx(probe.toDouble())
                        val cy = sy(py)
                        drawLine(curveColor.copy(alpha = 0.35f), Offset(cx, 0f), Offset(cx, h), strokeWidth = 1f)
                        drawLine(curveColor.copy(alpha = 0.35f), Offset(0f, cy), Offset(w, cy), strokeWidth = 1f)
                        drawCircle(Color.White, radius = 5.5f * density, center = Offset(cx, cy))
                        drawCircle(curveColor, radius = 5.5f * density, center = Offset(cx, cy), style = Stroke(width = 2f * density))
                        val label = "x: ${formatProbe(probe.toDouble())}   y: ${formatProbe(py)}"
                        val layout = textMeasurer.measure(
                            AnnotatedString(label),
                            TextStyle(fontFamily = CalcFontFamily, color = Color.White, fontSize = 12.sp),
                        )
                        val pad = 6f * density
                        val bw = layout.size.width + pad * 2
                        val bh = layout.size.height + pad
                        var bx = cx + 12f * density
                        if (bx + bw > w) bx = cx - 12f * density - bw
                        bx = bx.coerceIn(0f, (w - bw).coerceAtLeast(0f))
                        var by = cy - bh - 12f * density
                        if (by < 0f) by = cy + 12f * density
                        by = by.coerceIn(0f, (h - bh).coerceAtLeast(0f))
                        drawRoundRect(
                            color = Color(0xE6000000),
                            topLeft = Offset(bx, by),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(8f * density, 8f * density),
                        )
                        drawText(layout, topLeft = Offset(bx + pad, by + pad / 2f))
                    }
                }

                if (selected) {
                    val accent = palette.accent
                    val border = 2.5f * density
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(border / 2f, border / 2f),
                        size = Size(w - border, h - border),
                        cornerRadius = CornerRadius(2f * density, 2f * density),
                        style = Stroke(width = border),
                    )
                    val r = 5.5f * density
                    val pts = listOf(
                        Offset(border, border), Offset(w / 2f, border), Offset(w - border, border),
                        Offset(border, h / 2f), Offset(w - border, h / 2f),
                        Offset(border, h - border), Offset(w / 2f, h - border), Offset(w - border, h - border),
                    )
                    for (p in pts) {
                        drawCircle(Color.White, radius = r, center = p)
                        drawCircle(accent, radius = r, center = p, style = Stroke(width = 2.2f * density))
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphToolbarIcon(
    icon: String,
    onClick: () -> Unit,
    palette: CalcPalette,
    active: Boolean = false,
    tint: Color? = null,
    invisible: Boolean = false,
) {
    if (invisible) {
        Box(Modifier.size(40.dp))
        return
    }
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SfIcon(
            icon,
            null,
            size = 17.dp,
            tint = tint ?: if (active) palette.primaryText else palette.secondaryText,
        )
    }
}

private fun niceStep(unitPx: Float): Double {
    val target = (72f / unitPx).coerceAtLeast(1e-9f).toDouble()
    val exp = floor(log10(target))
    val base = 10.0.pow(exp)
    val f = target / base
    val m = when {
        f < 1.5 -> 1.0
        f < 3.5 -> 2.0
        f < 7.5 -> 5.0
        else -> 10.0
    }
    return m * base
}

private fun formatTick(v: Double, step: Double): String {
    val decimals = if (step >= 1.0) 0 else {
        val d = -floor(log10(step)).toInt()
        d.coerceIn(0, 6)
    }
    val s = "%.${decimals}f".format(java.util.Locale.US, v)
    return if (s == "-0") "0" else s
}


private fun formatProbe(v: Double): String {
    if (v == 0.0) return "0"
    val a = kotlin.math.abs(v)
    return if (a >= 1e6 || a < 1e-4) String.format(java.util.Locale.US, "%.4g", v)
    else java.math.BigDecimal(v).setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
}
