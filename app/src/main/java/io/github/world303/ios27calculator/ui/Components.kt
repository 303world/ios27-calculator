package io.github.world303.ios27calculator.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.ui.GlasmioIconButton

/** Calculator color palette. Dark is the iOS default; light mirrors iOS light mode. */
data class CalcPalette(
    val dark: Boolean,
    val background: Color,
    val digitKey: Color,
    val functionKey: Color,
    val operatorKey: Color,
    val sciKey: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val digitText: Color,
    val functionText: Color,
    val operatorText: Color,
    val accent: Color,
    val destructive: Color,
)

fun calcPalette(dark: Boolean): CalcPalette = if (dark) {
    CalcPalette(
        dark = true,
        background = Color(0xFF000000),
        digitKey = Color(0xFF3A3A3C),
        functionKey = Color(0xFF5E5E62),
        operatorKey = Color(0xFFFF9F0A),
        sciKey = Color(0xFF3A3A3C),
        primaryText = Color.White,
        secondaryText = Color(0xFF9A9A9E),
        digitText = Color.White,
        functionText = Color.White,
        operatorText = Color.White,
        accent = Color(0xFFFF9F0A),
        destructive = Color(0xFFFF453A),
    )
} else {
    CalcPalette(
        dark = false,
        background = Color(0xFFF2F2F7),
        digitKey = Color(0xFFD4D4D2),
        functionKey = Color(0xFFA5A5A5),
        operatorKey = Color(0xFFFF9F0A),
        sciKey = Color(0xFFD4D4D2),
        primaryText = Color.Black,
        secondaryText = Color(0xFF6C6C70),
        digitText = Color.Black,
        functionText = Color.White,
        operatorText = Color.White,
        accent = Color(0xFFFF9F0A),
        destructive = Color(0xFFFF3B30),
    )
}

/** Parses a tiny rich-label markup: `x^{2}`, `e^{x}`, `log_{10}`, `^{2}√x`. */
fun mathLabel(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        val c = text[i]
        if ((c == '^' || c == '_') && i + 1 < text.length && text[i + 1] == '{') {
            val close = text.indexOf('}', i + 2)
            if (close > 0) {
                val inner = text.substring(i + 2, close)
                pushStyle(
                    SpanStyle(
                        fontSize = 0.62.em,
                        baselineShift = if (c == '^') BaselineShift.Superscript else BaselineShift.Subscript,
                    )
                )
                append(inner)
                pop()
                i = close + 1
                continue
            }
        }
        if (c == '−') {
            // The font draws U+2212 a bit below the optical centre (measured ~0.06 em low on
            // device); lift it so the minus key looks centred like on iOS.
            pushStyle(SpanStyle(baselineShift = BaselineShift(0.06f)))
            append(c)
            pop()
            i++
            continue
        }
        append(c)
        i++
    }
}

/** A circular glass button matching the top-left history / top-right mode controls. */
@Composable
fun GlassIconCircle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    GlasmioIconButton(
        onClick = onClick,
        modifier = modifier,
        size = size,
        content = content,
    )
}

/** The white calculator glyph used in the top-right mode button and the app icon. */
@Composable
fun CalculatorGlyph(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    stroke: Dp = 1.7.dp,
) {
    // iOS 26 top-right button: a mostly white *filled* calculator, with the display and a
    // 3x3 key grid punched out. Geometry measured from the实机 screenshot (62 x 89 pt):
    // corner r = 0.17 w, display 0.705 w wide at y 0.101..0.337, dots at 0.232/0.49/0.749 x
    // and 0.473/0.651/0.828 y, dot radius 0.097 w.
    Canvas(modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val bx = 5.1f * sx
        val by = 2.1f * sy
        val bw = 13.8f * sx
        val bh = 19.8f * sy
        drawRoundRect(
            color = tint,
            topLeft = Offset(bx, by),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(0.17f * bw, 0.17f * bw),
        )
        // display cut-out
        drawRoundRect(
            color = Color.Black,
            topLeft = Offset(bx + 0.1475f * bw, by + 0.101f * bh),
            size = Size(0.705f * bw, 0.236f * bh),
            cornerRadius = CornerRadius(0.09f * bw, 0.09f * bw),
            blendMode = BlendMode.Clear,
        )
        // 3 x 3 key dots
        val r = 0.097f * bw
        val xs = listOf(0.232f, 0.490f, 0.749f)
        val ys = listOf(0.473f, 0.651f, 0.828f)
        for (fy in ys) for (fx in xs) {
            drawCircle(
                color = Color.Black,
                radius = r,
                center = Offset(bx + fx * bw, by + fy * bh),
                blendMode = BlendMode.Clear,
            )
        }
    }
}

/** iOS 26 top-left history glyph: thick ring clock with 9:00 hands (measured from实机截图). */
@Composable
fun ClockGlyph(modifier: Modifier = Modifier, tint: Color = Color.White) {
    Canvas(modifier) {
        val s = size.minDimension
        val cx = size.width / 2f
        val cy = size.height / 2f
        val ring = s * 0.153f
        drawCircle(
            color = tint,
            radius = (s - ring) / 2f,
            center = Offset(cx, cy),
            style = Stroke(width = ring),
        )
        // Hands float inside the ring (official: 86px icon, inner radius 30, hand stroke 9,
        // vertical tip 24.5 above centre, horizontal tip 20.5 left of centre).
        val hand = s * 0.1047f
        val path = Path()
        path.moveTo(cx - s * 0.186f, cy)
        path.lineTo(cx, cy)
        path.lineTo(cx, cy - s * 0.2326f)
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = hand, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/** Drawn "plus over forwardslash minus" glyph (Apple's SF Symbol plus.forwardslash.minus). */
@Composable
fun PlusMinusGlyph(modifier: Modifier = Modifier, tint: Color = Color.White, size: Dp = 28.dp) {
    Canvas(modifier.size(width = size * 1.03f, height = size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.095f
        fun p(x: Float, y: Float) = Offset(x * w, y * h)
        // long diagonal slash: bottom-left to top-right
        drawLine(tint, p(0.155f, 0.99f), p(0.845f, 0.01f), strokeWidth = sw, cap = StrokeCap.Round)
        // plus (top-left)
        drawLine(tint, p(0.02f, 0.255f), p(0.36f, 0.255f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, p(0.19f, 0.08f), p(0.19f, 0.43f), strokeWidth = sw, cap = StrokeCap.Round)
        // minus (bottom-right)
        drawLine(tint, p(0.64f, 0.76f), p(0.98f, 0.76f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Gate provided by the calculator so the hidden 10-second +/- gesture can open the egg page. */
val LocalEasterEggGate = staticCompositionLocalOf<(() -> Unit)?> { null }

/** A round/capsule glass calculator key. */
/**
 * Tracks which key is currently pressed inside one keypad row, so the pressed key can be
 * raised above its neighbours while Glasmio's press/lift ("jelly") animation plays.
 * Apple's HIG doesn't document a z-order rule for pressed keys, but on iOS the pressed
 * key's highlight/lift is never clipped by the keys around it.
 */
class KeyPressHost {
    var pressed by mutableStateOf<Any?>(null)
    /** Timestamp of the press that set [pressed]; guards delayed clears against a re-press. */
    var since: Long = 0L
}

val LocalKeyPressHost = staticCompositionLocalOf<KeyPressHost?> { null }

@Composable
fun CalcKey(
    onClick: () -> Unit,
    tint: Color,
    isDark: Boolean,
    shape: Shape,
    textColor: Color,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    /** Fired after holding the key down for [holdMillis] (used by the hidden +/− egg gesture). */
    onHold: (() -> Unit)? = null,
    holdMillis: Long = 10_000L,
    fontSize: TextUnit = 34.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    label: String? = null,
    richLabel: AnnotatedString? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val pressHost = LocalKeyPressHost.current
    val pressToken = remember { Any() }
    val scope = rememberCoroutineScope()
    var holdFired by remember { mutableStateOf(false) }
    val isPressed = pressHost != null && pressHost.pressed === pressToken
    val pressModifier = if (pressHost != null) {
        Modifier
            .zIndex(if (isPressed) 1f else 0f)
            .pointerInput(pressHost, pressToken, onHold) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    val started = SystemClock.uptimeMillis()
                    pressHost.since = started
                    pressHost.pressed = pressToken
                    val holdJob = onHold?.let { action ->
                        scope.launch {
                            delay(holdMillis)
                            holdFired = true
                            action()
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.none { it.pressed }) break
                        }
                    } finally {
                        holdJob?.cancel()
                        // Keep the key on top until the release spring has settled (the jelly
                        // shrink would otherwise snap under its neighbours the moment you lift).
                        scope.launch {
                            delay(450)
                            if (pressHost.pressed === pressToken && pressHost.since == started) {
                                pressHost.pressed = null
                            }
                        }
                    }
                }
            }
    } else Modifier
    DisposableEffect(pressHost, pressToken) {
        onDispose { if (pressHost?.pressed === pressToken) pressHost?.pressed = null }
    }
    GlassSurface(
        modifier = modifier.then(pressModifier),
        shape = shape,
        material = NavigationGlassMaterial.RegularSmall,
        emphasis = GlassEmphasis.Regular,
        navigationSurfaceColor = tint,
        navigationSurfaceAlphaMultiplier = 1.0f,
        onClick = { if (holdFired) holdFired = false else onClick() },
        onLongClick = onLongClick,
        contentAlignment = Alignment.Center,
    ) {
        when {
            content != null -> content()
            richLabel != null -> Text(
                text = richLabel,
                color = textColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = TextStyle(fontFamily = CalcFontFamily, lineHeight = fontSize * 1.12f),
            )
            label != null -> if (label == "−") MinusBar(textColor, fontSize) else Text(
                text = mathLabel(label),
                color = textColor,
                fontSize = fontSize,
                fontWeight = fontWeight,
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = TextStyle(fontFamily = CalcFontFamily, lineHeight = fontSize * 1.12f),
            )
        }
    }
}

val CapsuleShape: Shape = RoundedCornerShape(percent = 50)

/** Full-size tap target that never swallows taps when it isn't needed. */
@Composable
fun TapCatcher(modifier: Modifier, onTap: () -> Unit) {
    Box(
        modifier
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
    )
}


/**
 * The font draws U+2212 a little below the optical centre, and a baseline shift inside a
 * vertically centred Text gets half cancelled by the re-centred line box. For the standalone
 * minus operator we draw the bar ourselves so it is exactly centred in the key, like iOS.
 */
@Composable
fun MinusBar(color: Color, fontSize: TextUnit) {
    val fdp = with(LocalDensity.current) { fontSize.toDp() }
    Canvas(Modifier.size(width = fdp * 0.54f, height = fdp * 0.105f)) {
        drawRoundRect(color = color, cornerRadius = CornerRadius(size.height / 2f, size.height / 2f))
    }
}
