package io.github.world303.ios27calculator.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import io.github.neoruaa.glasmio.ui.GlasmioMenuSeparator
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.calc.Fmt
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    state: CalculatorState,
    palette: CalcPalette,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickerFrom by remember { mutableStateOf(false) }
    var pickerTo by remember { mutableStateOf(false) }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var modeAnchor by remember { mutableStateOf(Rect.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    Currency.revision.let { /* observe rate updates */ }

    BackHandler(enabled = modeMenuOpen) { modeMenuOpen = false }

    BoxWithConstraints(
        modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .onGloballyPositioned { rootOrigin = it.boundsInRoot().topLeft },
    ) {
        val landscape = maxWidth > maxHeight * 1.05f
        val dense = maxHeight < 300.dp
        val modeToggle: () -> Unit = { modeMenuOpen = !modeMenuOpen }
        val modeBounds: (Rect) -> Unit = { modeAnchor = it }
        if (landscape) {
            LandscapeContent(
                state, palette,
                onOpenHistory = onOpenHistory,
                onOpenNotes = onOpenNotes,
                onPickFrom = { pickerFrom = true },
                onPickTo = { pickerTo = true },
                onModeToggle = modeToggle,
                onModeBounds = modeBounds,
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                CalculatorTopBar(
                    state = state,
                    palette = palette,
                    compact = dense,
                    onOpenHistory = onOpenHistory,
                    onOpenNotes = onOpenNotes,
                    onModeToggle = modeToggle,
                    onModeBounds = modeBounds,
                )
                PortraitContent(state, palette, onPickFrom = { pickerFrom = true }, onPickTo = { pickerTo = true })
            }
        }

        // Fast mode menu overlay, drawn in the same window as the calculator so that a
        // choice takes effect at once and the round button stays tappable immediately
        // (no popup window or exit animation to wait for).
        if (modeMenuOpen) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    detectTapGestures { modeMenuOpen = false }
                }
            )
            val d = LocalDensity.current
            val panelWidth = 236.dp
            val dx = with(d) { ((modeAnchor.right - rootOrigin.x) - panelWidth.toPx()).roundToInt() }
            val dy = with(d) { ((modeAnchor.bottom - rootOrigin.y) + 8.dp.toPx()).roundToInt() }
            FastModeMenu(
                state = state,
                onOpenNotes = {
                    modeMenuOpen = false
                    onOpenNotes()
                },
                onClose = { modeMenuOpen = false },
                modifier = Modifier
                    .offset { IntOffset(dx.coerceAtLeast(0), dy.coerceAtLeast(0)) }
                    .width(panelWidth),
            )
        }
    }

    if (pickerFrom) {
        UnitPickerSheet(
            initial = state.convertFrom,
            onPick = { state.chooseConvertFrom(it); pickerFrom = false },
            onDismiss = { pickerFrom = false },
        )
    }
    if (pickerTo) {
        UnitPickerSheet(
            initial = state.convertTo,
            onPick = { state.chooseConvertTo(it); pickerTo = false },
            onDismiss = { pickerTo = false },
        )
    }
}

@Composable
private fun HistoryButton(palette: CalcPalette, size: Dp, onClick: () -> Unit) {
    GlassIconCircle(onClick = onClick, size = size) {
        SfIcon("clock", stringResource(R.string.history_title), size = size * 0.48f, tint = palette.primaryText)
    }
}

/** iOS 18+ "Basic" menu glyph: + − / × ÷ in a 2x2 grid. */
@Composable
private fun BasicOpsIcon(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.minDimension / 20f
        val stroke = Stroke(width = 1.7f * u, cap = StrokeCap.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(tint, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), strokeWidth = 1.7f * u, cap = StrokeCap.Round)
        // +
        line(2.6f, 5.4f, 8.2f, 5.4f); line(5.4f, 2.6f, 5.4f, 8.2f)
        // −
        line(11.8f, 5.4f, 17.4f, 5.4f)
        // ×
        line(3.0f, 12.2f, 7.8f, 17.0f); line(7.8f, 12.2f, 3.0f, 17.0f)
        // ÷
        line(11.8f, 14.6f, 17.4f, 14.6f)
        drawCircle(tint, radius = 0.95f * u, center = Offset(14.6f * u, 12.0f * u))
        drawCircle(tint, radius = 0.95f * u, center = Offset(14.6f * u, 17.2f * u))
    }
}

/** iOS 18+ "Math Notes" menu glyph: axes with a hyperbola and x/y labels. */
@Composable
private fun MathNotesIcon(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.minDimension / 20f
        // axes
        drawLine(tint, Offset(10.2f * u, 3.2f * u), Offset(10.2f * u, 16.8f * u), strokeWidth = 1.25f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(3.6f * u, 10.6f * u), Offset(16.8f * u, 10.6f * u), strokeWidth = 1.25f * u, cap = StrokeCap.Round)
        // hyperbola branches (quadrant I and III)
        val path = Path()
        path.moveTo(11.6f * u, 3.4f * u)
        path.cubicTo(13.2f * u, 6.2f * u, 13.6f * u, 6.4f * u, 16.4f * u, 7.6f * u)
        path.moveTo(8.8f * u, 16.6f * u)
        path.cubicTo(7.2f * u, 13.8f * u, 6.8f * u, 13.6f * u, 4.0f * u, 12.4f * u)
        drawPath(path, tint, style = Stroke(width = 1.45f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // tiny "y" top-left
        drawLine(tint, Offset(3.0f * u, 3.6f * u), Offset(4.2f * u, 5.8f * u), strokeWidth = 1.05f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(5.4f * u, 3.6f * u), Offset(3.8f * u, 7.8f * u), strokeWidth = 1.05f * u, cap = StrokeCap.Round)
        // tiny "x" bottom-right
        drawLine(tint, Offset(14.4f * u, 14.4f * u), Offset(16.8f * u, 16.8f * u), strokeWidth = 1.05f * u, cap = StrokeCap.Round)
        drawLine(tint, Offset(16.8f * u, 14.4f * u), Offset(14.4f * u, 16.8f * u), strokeWidth = 1.05f * u, cap = StrokeCap.Round)
    }
}

@Composable
private fun ModeMenuButton(
    palette: CalcPalette,
    size: Dp,
    onToggle: () -> Unit,
    onBounds: (Rect) -> Unit,
) {
    GlassIconCircle(
        onClick = onToggle,
        size = size,
        modifier = Modifier.onGloballyPositioned { onBounds(it.boundsInRoot()) },
    ) {
        CalculatorGlyph(Modifier.size(size * 0.50f), tint = palette.primaryText)
    }
}

/** iOS 18+ Calculator mode menu, rendered inline with an instant, springy pop. */
@Composable
private fun FastModeMenu(
    state: CalculatorState,
    onOpenNotes: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
    }
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .graphicsLayer {
                alpha = progress.value.coerceIn(0f, 1f)
                val sc = 0.90f + 0.10f * progress.value
                scaleX = sc
                scaleY = sc
                transformOrigin = TransformOrigin(1f, 0f)
            }
            .shadow(22.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF22E2E31), Color(0xF019191B))))
            .border(0.8.dp, Color.White.copy(alpha = 0.14f), shape)
            .padding(vertical = 6.dp),
    ) {
        FastMenuRow(
            title = stringResource(R.string.mode_basic),
            checked = state.mode == CalcMode.Basic,
            onClick = { state.selectMode(CalcMode.Basic); onClose() },
            icon = { BasicOpsIcon(Color.White) },
        )
        FastMenuRow(
            title = stringResource(R.string.mode_scientific),
            checked = state.mode == CalcMode.Scientific,
            onClick = { state.selectMode(CalcMode.Scientific); onClose() },
            icon = { FunctionIcon(Color.White) },
        )
        FastMenuRow(
            title = stringResource(R.string.mode_math_notes),
            checked = false,
            onClick = onOpenNotes,
            icon = { MathNotesIcon(Color.White) },
        )
        Box(
            Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                .fillMaxWidth().height(0.7.dp)
                .background(Color.White.copy(alpha = 0.16f))
        )
        FastMenuRow(
            title = stringResource(R.string.mode_convert),
            checked = state.mode == CalcMode.Convert,
            onClick = { state.selectMode(CalcMode.Convert); onClose() },
            icon = { SfIcon("arrow.left.arrow.right", null, size = 19.dp, tint = Color.White) },
        )
    }
}

@Composable
private fun FastMenuRow(
    title: String,
    checked: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(52.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(20.dp), contentAlignment = Alignment.CenterStart) {
            if (checked) {
                SfIcon("checkmark", null, size = 16.dp, tint = Color.White, weight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Apple's Scientific menu glyph: an italic "ƒ(x)" (SF Symbol "function"). */
@Composable
private fun FunctionIcon(tint: Color) {
    Text(
        text = "ƒ(x)",
        color = tint,
        fontSize = 17.sp,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        style = TextStyle(letterSpacing = (-0.3).sp),
    )
}

@Composable
private fun CalculatorTopBar(
    state: CalculatorState,
    palette: CalcPalette,
    compact: Boolean,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    onModeToggle: () -> Unit,
    onModeBounds: (Rect) -> Unit,
) {
    val button = if (compact) 38.dp else 44.dp
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HistoryButton(palette, button, onOpenHistory)
        Spacer(Modifier.weight(1f))
        ModeMenuButton(palette, button, onModeToggle, onModeBounds)
    }
}

@Composable
private fun PortraitContent(
    state: CalculatorState,
    palette: CalcPalette,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
        when (state.mode) {
            CalcMode.Basic -> {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val gap = 7.dp
                    val keyW = (maxWidth - 28.dp - gap * 3) / 4
                    // iOS anchors the keypad to the bottom edge and the digits sit right on top of
                    // it, so the spare height belongs to the display slot (never to a gap under the
                    // number). Keys only shrink when the window is too short for a minimum display.
                    val minDisplay = (maxHeight.value * 0.22f).coerceIn(48f, 110f).dp
                    val keyByHeight = (maxHeight - minDisplay - gap * 4 - 14.dp) / 5
                    val key = minOf(keyW, keyByHeight).coerceAtLeast(20.dp)
                    val keypadH = key * 5 + gap * 4 + 14.dp
                    Column(Modifier.fillMaxSize()) {
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            // Short windows must never clip the result: size the digits from the slot height.
                            val base = (maxHeight.value * 0.60f).coerceIn(16f, 72f)
                            NumberDisplay(state, palette, base = base)
                        }
                        Box(
                            Modifier.fillMaxWidth().height(keypadH).padding(bottom = 10.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            BasicGridSized(
                                state, palette, keyWidth = key, keyHeight = key, gap = gap,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                }
            }
            CalcMode.Scientific -> {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    val base = (maxHeight.value * 0.56f).coerceIn(15f, 58f)
                    NumberDisplay(state, palette, base = base)
                }
                ScientificKeypad(
                    state, palette,
                    Modifier.fillMaxWidth().weight(3.35f).padding(bottom = 6.dp),
                )
            }
            CalcMode.Convert -> {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Two value rows share this slot: give each row an explicit height and pick
                    // the font from it, so the display can never spill into the keypad.
                    val rowH = ((maxHeight.value - 10f) / 2f).coerceAtLeast(18f)
                    val valueSp = ((rowH - 7f) / 1.45f).coerceIn(13f, 38f)
                    ConvertDisplay(state, palette, onPickFrom, onPickTo, valueSp = valueSp, rowHeight = rowH.dp)
                }
                ScientificKeypad(
                    state, palette,
                    Modifier.fillMaxWidth().weight(3.35f).padding(bottom = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun LandscapeContent(
    state: CalculatorState,
    palette: CalcPalette,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onModeToggle: () -> Unit,
    onModeBounds: (Rect) -> Unit,
) {
    when (state.mode) {
        CalcMode.Basic -> LandscapeBasic(state, palette, onOpenHistory, onOpenNotes, onModeToggle, onModeBounds)
        CalcMode.Scientific -> LandscapeWide(state, palette, convert = false, onOpenHistory = onOpenHistory, onOpenNotes = onOpenNotes, onPickFrom = onPickFrom, onPickTo = onPickTo, onModeToggle = onModeToggle, onModeBounds = onModeBounds)
        CalcMode.Convert -> LandscapeWide(state, palette, convert = true, onOpenHistory = onOpenHistory, onOpenNotes = onOpenNotes, onPickFrom = onPickFrom, onPickTo = onPickTo, onModeToggle = onModeToggle, onModeBounds = onModeBounds)
    }
}

/**
 * iOS 18/26 landscape Basic: history + display + mode in the header, then Apple's
 * landscape 5-column x 4-row wide-pill keypad underneath (keys all at the bottom).
 */
@Composable
private fun LandscapeBasic(
    state: CalculatorState,
    palette: CalcPalette,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    onModeToggle: () -> Unit,
    onModeBounds: (Rect) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 2.dp)) {
        Row(
            Modifier.fillMaxWidth().height(64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HistoryButton(palette, 40.dp, onOpenHistory)
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxHeight().padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                val base = (maxHeight.value * 0.60f).coerceIn(16f, 50f)
                NumberDisplay(state, palette, base = base)
            }
            ModeMenuButton(palette, 40.dp, onModeToggle, onModeBounds)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).padding(top = 2.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            val gap = 6.dp
            val wCap = (maxWidth - gap * 4) / 5
            val hCap = (maxHeight - gap * 3) / 4
            val keyH = minOf(hCap, wCap / 1.85f)
            val keyW = minOf(wCap, keyH * 1.95f)
            LandscapeBasicGrid(state, palette, keyW, keyH, gap)
        }
    }
}

/**
 * Landscape Scientific / Convert: header row with history, display (or the two convert
 * fields) and the mode button, then Apple's landscape 10-column x 5-row wide-pill grid.
 */
@Composable
private fun LandscapeWide(
    state: CalculatorState,
    palette: CalcPalette,
    convert: Boolean,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    onModeToggle: () -> Unit,
    onModeBounds: (Rect) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 2.dp)) {
        Row(
            Modifier.fillMaxWidth().height(if (convert) 80.dp else 58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HistoryButton(palette, 40.dp, onOpenHistory)
            if (convert) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    ConvertDisplay(state, palette, onPickFrom, onPickTo, compact = true, valueSp = 24f)
                }
            } else {
                BoxWithConstraints(
                    Modifier.weight(1f).fillMaxHeight().padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    val base = (maxHeight.value * 0.60f).coerceIn(16f, 52f)
                    NumberDisplay(state, palette, base = base)
                }
            }
            ModeMenuButton(palette, 40.dp, onModeToggle, onModeBounds)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).padding(top = 2.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            val gap = 6.dp
            val wCap = (maxWidth - gap * 9) / 10
            val hCap = (maxHeight - gap * 4) / 5
            val keyH = minOf(hCap, wCap / 1.56f)
            val keyW = minOf(wCap, keyH * 1.62f)
            LandscapeSciGrid(state, palette, keyW, keyH, gap)
        }
    }
}

@Composable
private fun NumberDisplay(
    state: CalculatorState,
    palette: CalcPalette,
    base: Float,
) {
    val main = state.mainDisplay
    val sub = state.subDisplay
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (sub.isNotEmpty()) {
            Text(
                text = sub,
                color = palette.secondaryText,
                fontSize = (base * 0.34f).coerceIn(15f, 24f).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(2.dp))
        }
        Text(
            text = main,
            color = palette.primaryText,
            fontSize = displayFontSize(main, base),
            lineHeight = (displayFontSize(main, base).value * 1.08f).sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            style = TextStyle(fontFeatureSettings = "tnum", platformStyle = PlatformTextStyle(includeFontPadding = false)),
            modifier = Modifier.fillMaxWidth().pointerInput(main) {
                detectTapGestures(onLongPress = {
                    clipboard.setText(AnnotatedString(main))
                    Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                })
            },
        )
    }
}

private fun displayFontSize(text: String, base: Float): TextUnit {
    val visible = text.length
    val factor = when {
        visible <= 8 -> 1f
        visible <= 11 -> 0.9f
        visible <= 14 -> 0.78f
        visible <= 17 -> 0.66f
        visible <= 20 -> 0.56f
        visible <= 24 -> 0.48f
        else -> 0.40f
    }
    return (base * factor).coerceAtLeast(18f).sp
}

@Composable
private fun ConvertDisplay(
    state: CalculatorState,
    palette: CalcPalette,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    compact: Boolean = false,
    valueSp: Float = if (compact) 26f else 38f,
    rowHeight: Dp? = null,
) {
    val haptics = LocalHapticFeedback.current
    val typed = state.currentValue()?.number ?: 0.0
    val converted = state.convertResult()?.number
    val typedText = if (typed == 0.0) "0" else Fmt.formatPlain(typed, 6, true)
    val convertedText = converted?.let { Fmt.formatConvert(it) } ?: "—"
    // iOS lets you enter a value in either field ("在任一栏中输入一个值").
    val fromActive = state.convertFocus == 0
    val fromText = if (fromActive) typedText else convertedText
    val toText = if (fromActive) convertedText else typedText
    val longest = maxOf(fromText.length, toText.length)
    val fitted = if (longest > 10) valueSp * (10f / longest).coerceIn(0.55f, 1f) else valueSp
    val valueSize: TextUnit = fitted.sp
    val unitSize: TextUnit = (fitted * 0.45f).coerceAtLeast(11f).sp
    val swapSize: Dp = (fitted * 1.05f).coerceIn(24f, 40f).dp
    val swapIcon: Dp = (fitted * 0.58f).coerceIn(14f, 22f).dp
    val vPad: Dp = if (compact) 1.dp else 3.dp
    val chevron: Dp = if (compact) 9.dp else 11.dp
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(swapSize).clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                state.swapConvertUnits()
            },
            contentAlignment = Alignment.Center,
        ) {
            SfIcon("arrow.up.arrow.down", stringResource(R.string.convert_swap), size = swapIcon, tint = palette.accent)
        }
        Column(Modifier.weight(1f)) {
            ConvertRow(
                value = fromText,
                unit = state.convertFrom.unit.id,
                active = fromActive,
                valueSize = valueSize,
                unitSize = unitSize,
                chevron = chevron,
                vPad = vPad,
                rowHeight = rowHeight,
                palette = palette,
                onSelect = { state.focusConvertField(0) },
                onUnitClick = onPickFrom,
            )
            HorizontalDivider(color = palette.primaryText.copy(alpha = 0.16f))
            ConvertRow(
                value = toText,
                unit = state.convertTo.unit.id,
                active = !fromActive,
                valueSize = valueSize,
                unitSize = unitSize,
                chevron = chevron,
                vPad = vPad,
                rowHeight = rowHeight,
                palette = palette,
                onSelect = { state.focusConvertField(1) },
                onUnitClick = onPickTo,
            )
        }
    }
}

@Composable
private fun ConvertRow(
    value: String,
    unit: String,
    active: Boolean,
    valueSize: TextUnit,
    unitSize: TextUnit,
    chevron: Dp,
    vPad: Dp,
    rowHeight: Dp?,
    palette: CalcPalette,
    onSelect: () -> Unit,
    onUnitClick: () -> Unit,
) {
    Row(
        (if (rowHeight != null) Modifier.fillMaxWidth().height(rowHeight) else Modifier.fillMaxWidth())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelect,
            )
            .padding(vertical = vPad),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = value,
            color = if (active) palette.primaryText else palette.secondaryText,
            fontSize = valueSize,
            lineHeight = (valueSize.value * 1.08f).sp,
            fontWeight = FontWeight.Light,
            maxLines = 1,
            style = TextStyle(
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onUnitClick,
                )
                .padding(horizontal = 3.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(unit, color = palette.secondaryText, fontSize = unitSize, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(2.dp))
            SfIcon("chevron.up.chevron.down", null, size = chevron, tint = palette.secondaryText)
        }
    }
}
