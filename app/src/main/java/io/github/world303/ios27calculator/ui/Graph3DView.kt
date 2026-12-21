package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.world303.ios27calculator.calc.EvalValue
import io.github.world303.ios27calculator.notes.NotesEngine
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private data class Face3(
    val p0: Offset,
    val p1: Offset,
    val p2: Offset,
    val p3: Offset,
    val depth: Float,
    val color: Color,
)

@Composable
fun Graph3DView(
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
    var yaw by remember { mutableFloatStateOf(0.62f) }
    var pitch by remember { mutableFloatStateOf(1.02f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var settingsMenu by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current.density
    val bgColor = if (palette.dark) Color(0xFF0A0A0B) else Color.White
    val boxColor = if (palette.dark) Color(0xFF6E6E73) else Color(0xFF8E8E93)
    val labelColor = if (palette.dark) Color(0xFFB0B0B5) else Color(0xFF48484A)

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
                    itemCount = 2,
                    anchor = { open -> Graph3DIcon("slider.horizontal.3", open, palette) },
                ) { backdrop, close ->
                    GlasmioMenuItem(androidx.compose.ui.res.stringResource(io.github.world303.ios27calculator.R.string.graph_recenter), {
                        yaw = 0.62f; pitch = 1.02f; zoom = 1f; close()
                    }, backdrop = backdrop)
                    GlasmioMenuItem(androidx.compose.ui.res.stringResource(io.github.world303.ios27calculator.R.string.graph_reset_rotation), {
                        yaw = 0.62f; pitch = 1.02f; close()
                    }, backdrop = backdrop)
                }
                Graph3DIcon("square.grid.2x2", { onToggleGrid() }, palette, active = showGrid)
                Graph3DIcon("plus.square.on.square", { onDuplicate() }, palette)
                Graph3DIcon("trash", { onDelete() }, palette, tint = Color(0xFFFF453A))
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(340.dp)
                .padding(horizontal = 4.dp),
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(xVar, yVar) {
                        detectTapGestures(onTap = { if (!selected) onSelect() else onDeselect() })
                    }
                    .pointerInput(xVar, yVar) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            yaw += pan.x * 0.012f
                            pitch = (pitch + pan.y * 0.012f).coerceIn(0.12f, 1.5f)
                            zoom = (zoom * zoomChange).coerceIn(0.5f, 2.6f)
                        }
                    },
            ) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f + 8f * density
                val baseScale = min(w, h) * 0.30f * zoom
                val cyaw = cos(yaw)
                val syaw = sin(yaw)
                val cp = cos(pitch)
                val sp = sin(pitch)

                fun project(x: Float, y: Float, z: Float): Offset {
                    val x1 = x * cyaw - y * syaw
                    val y1 = x * syaw + y * cyaw
                    val y2 = y1 * cp - z * sp
                    return Offset(cx + x1 * baseScale, cy + y2 * baseScale)
                }
                fun depthOf(x: Float, y: Float, z: Float): Float {
                    val y1 = x * syaw + y * cyaw
                    return y1 * sp + z * cp
                }

                drawRect(bgColor)

                // --- 3D axes box ---
                val cubeEdges = listOf(
                    Triple(-1f, -1f, -1f) to Triple(1f, -1f, -1f),
                    Triple(-1f, 1f, -1f) to Triple(1f, 1f, -1f),
                    Triple(-1f, -1f, 1f) to Triple(1f, -1f, 1f),
                    Triple(-1f, 1f, 1f) to Triple(1f, 1f, 1f),
                    Triple(-1f, -1f, -1f) to Triple(-1f, 1f, -1f),
                    Triple(1f, -1f, -1f) to Triple(1f, 1f, -1f),
                    Triple(-1f, -1f, 1f) to Triple(-1f, 1f, 1f),
                    Triple(1f, -1f, 1f) to Triple(1f, 1f, 1f),
                    Triple(-1f, -1f, -1f) to Triple(-1f, -1f, 1f),
                    Triple(1f, -1f, -1f) to Triple(1f, -1f, 1f),
                    Triple(-1f, 1f, -1f) to Triple(-1f, 1f, 1f),
                    Triple(1f, 1f, -1f) to Triple(1f, 1f, 1f),
                )
                for ((a, b) in cubeEdges) {
                    drawLine(
                        color = boxColor.copy(alpha = 0.55f),
                        start = project(a.first, a.second, a.third),
                        end = project(b.first, b.second, b.third),
                        strokeWidth = 1.1f * density,
                    )
                }
                if (showGrid) {
                    // Floor grid (z = -1) and two back walls
                    val lines = 10
                    for (k in 0..lines) {
                        val t = -1f + 2f * k / lines
                        drawLine(
                            boxColor.copy(alpha = 0.22f),
                            project(t, -1f, -1f), project(t, 1f, -1f), strokeWidth = 1f,
                        )
                        drawLine(
                            boxColor.copy(alpha = 0.22f),
                            project(-1f, t, -1f), project(1f, t, -1f), strokeWidth = 1f,
                        )
                        drawLine(
                            boxColor.copy(alpha = 0.16f),
                            project(t, 1f, -1f), project(t, 1f, 1f), strokeWidth = 1f,
                        )
                        drawLine(
                            boxColor.copy(alpha = 0.16f),
                            project(1f, t, -1f), project(1f, t, 1f), strokeWidth = 1f,
                        )
                    }
                }

                // --- Surface ---
                val n = 26
                val range = 5.0
                val faces = ArrayList<Face3>(n * n)
                val xs = FloatArray(n + 1) { (-range + 2 * range * it / n).toFloat() }
                val zs = Array(n + 1) { i ->
                    FloatArray(n + 1) { j ->
                        val v = NotesEngine.evalGraph3D(rhs, env, xVar, yVar, xs[i].toDouble(), xs[j].toDouble())
                        if (v == null || !v.isFinite()) Float.NaN else v.toFloat().coerceIn(-8f, 8f)
                    }
                }
                val lowColor = Color(0xFF2563EB)
                val highColor = Color(0xFF7DD3FC)
                val lowColor2 = Color(0xFF22C55E)
                val highColor2 = Color(0xFF86EFAC)
                for (i in 0 until n) {
                    for (j in 0 until n) {
                        val z00 = zs[i][j]
                        val z10 = zs[i + 1][j]
                        val z11 = zs[i + 1][j + 1]
                        val z01 = zs[i][j + 1]
                        if (z00.isNaN() || z10.isNaN() || z11.isNaN() || z01.isNaN()) continue
                        val fr = range.toFloat()
                        val x0 = xs[i] / fr
                        val x1 = xs[i + 1] / fr
                        val y0 = xs[j] / fr
                        val y1 = xs[j + 1] / fr
                        val zn = listOf(z00, z10, z11, z01).map { (it / fr).coerceIn(-1.25f, 1.25f) }
                        val p0 = project(x0, y0, zn[0])
                        val p1 = project(x1, y0, zn[1])
                        val p2 = project(x1, y1, zn[2])
                        val p3 = project(x0, y1, zn[3])
                        val depth = (depthOf(x0, y0, zn[0]) + depthOf(x1, y0, zn[1]) +
                            depthOf(x1, y1, zn[2]) + depthOf(x0, y1, zn[3])) / 4f
                        val zAvg = ((zn[0] + zn[1] + zn[2] + zn[3]) / 4f).coerceIn(-1f, 1f)
                        val t = (zAvg + 1f) / 2f
                        val color = if (yaw >= 0f || xVar.lowercase() == "x") {
                            lerpColor(lowColor, highColor, t)
                        } else {
                            lerpColor(lowColor2, highColor2, t)
                        }
                        faces.add(Face3(p0, p1, p2, p3, depth, color.copy(alpha = 0.9f)))
                    }
                }
                faces.sortByDescending { it.depth }
                for (f in faces) {
                    val path = Path().apply {
                        moveTo(f.p0.x, f.p0.y)
                        lineTo(f.p1.x, f.p1.y)
                        lineTo(f.p2.x, f.p2.y)
                        lineTo(f.p3.x, f.p3.y)
                        close()
                    }
                    drawPath(path, f.color)
                }

                // Axis labels
                val labelStyle = TextStyle(fontFamily = CalcFontFamily, color = labelColor, fontSize = 11.sp)
                fun label(text: String, x: Float, y: Float, z: Float) {
                    val layout = textMeasurer.measure(AnnotatedString(text), labelStyle)
                    val p = project(x, y, z)
                    drawText(layout, topLeft = Offset(p.x - layout.size.width / 2f, p.y - layout.size.height / 2f))
                }
                label("x", 1.16f, -1f, -1f)
                label("y", -1f, 1.16f, -1f)
                label("z", 1f, 1f, 1.16f)
                label("5", 1f, 1.08f, 1.08f)
                label("-5", -1f, 1.08f, -1.08f)
                label("x", 0.76f, 0.98f, -1f)
                label("y", -0.98f, 0.6f, -1f)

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
private fun Graph3DIcon(
    icon: String,
    onClick: () -> Unit,
    palette: CalcPalette,
    active: Boolean = false,
    tint: Color? = null,
) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SfIcon(icon, null, size = 17.dp, tint = tint ?: if (active) palette.primaryText else palette.secondaryText)
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = 1f,
    )
}
