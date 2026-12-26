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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.core.LocalGlassAppearance
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.glass.scrollEdgeContentFade
import io.github.neoruaa.glasmio.glass.render.backdrops.conditionalLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCombinedBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.calc.Fmt
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun CalculatorScreen(
    state: CalculatorState,
    palette: CalcPalette,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenEasterEgg: () -> Unit = {},
) {
    var pickerFrom by remember { mutableStateOf(false) }
    var pickerTo by remember { mutableStateOf(false) }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var pickerFromMounted by remember { mutableStateOf(false) }
    var pickerToMounted by remember { mutableStateOf(false) }
    LaunchedEffect(pickerFrom) {
        if (pickerFrom) pickerFromMounted = true else { delay(520); pickerFromMounted = false }
    }
    LaunchedEffect(pickerTo) {
        if (pickerTo) pickerToMounted = true else { delay(520); pickerToMounted = false }
    }
    Currency.revision.let { /* observe rate updates */ }

    CompositionLocalProvider(LocalEasterEggGate provides onOpenEasterEgg) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight * 1.05f
        val dense = maxHeight < 300.dp
        val insetsDensity = LocalDensity.current
        val usesBackdrop = LocalGlassAppearance.current.usesBackdrop
        if (landscape) {
            // Landscape: the content itself is the glass source, so the mode menu and the
            // round buttons sample (and blur) what is behind them, same as portrait.
            val bodyBackdrop = if (usesBackdrop) rememberLayerBackdrop() else null
            val chromeBackdrop = if (bodyBackdrop != null) {
                rememberCombinedBackdrop(rememberCanvasBackdrop(palette.background), bodyBackdrop)
            } else null
            // Only the modal (menu) samples the captured content: the in-content glass buttons
            // must keep the host's backdrop, otherwise they would sample the layer that is
            // recording them (recursive render tree -> crash).
            val sources = if (chromeBackdrop != null) arrayOf(
                LocalBlurBackdrop provides chromeBackdrop,
            ) else emptyArray()
            CompositionLocalProvider(*sources) {
                Box(
                    Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).then(
                        if (bodyBackdrop != null) {
                            Modifier.layerBackdrop(bodyBackdrop, reuseContent = true)
                                .trackBackdropPosition(bodyBackdrop)
                        } else Modifier
                    )
                ) {
                    LandscapeContent(
                        state, palette,
                        onOpenHistory = onOpenHistory,
                        onOpenNotes = onOpenNotes,
                        onPickFrom = { pickerFrom = true },
                        onPickTo = { pickerTo = true },
                    )
                }
            }
        } else {
            // Portrait is full-bleed: the display scrolls behind the status bar and the round
            // buttons too, and the whole top strip gets the progressive blur.
            val statusTop: Dp = with(insetsDensity) { WindowInsets.statusBars.getTop(this).toDp() }
            val navBottom: Dp = with(insetsDensity) { WindowInsets.navigationBars.getBottom(this).toDp() }
            val topBarRowH: Dp = if (dense) 38.dp else 52.dp
            val topBarH: Dp = statusTop + topBarRowH
            val displayScroll = rememberScrollState()
            val bodyBackdrop = if (usesBackdrop) rememberLayerBackdrop() else null
            val chromeBackdrop = if (bodyBackdrop != null) {
                rememberCombinedBackdrop(rememberCanvasBackdrop(palette.background), bodyBackdrop)
            } else null
            // Only while the display actually has content scrolled under the bar.
            val edgeActive by remember {
                derivedStateOf { state.mode != CalcMode.Convert && displayScroll.value > 0 }
            }
            // The backdrop is only needed for the scroll-edge blur (while scrolled) and for the
            // mode menu's glass (while open); otherwise skip capturing entirely so keypad
            // animations and typing never pay for a full-screen layer.
            val captureEnabled = edgeActive || modeMenuOpen
            val blurZone: Dp = topBarH + 34.dp
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize().then(
                        if (bodyBackdrop != null) {
                            Modifier.conditionalLayerBackdrop(
                                backdrop = bodyBackdrop,
                                captureEnabled = captureEnabled,
                                maxCaptureHeight = if (modeMenuOpen) Dp.Unspecified else blurZone + 12.dp,
                                reuseContent = true,
                            ).trackBackdropPosition(bodyBackdrop)
                        } else Modifier
                    )
                ) {
                    PortraitContent(
                        state, palette,
                        onPickFrom = { pickerFrom = true },
                        onPickTo = { pickerTo = true },
                        topInset = topBarH,
                        bottomInset = navBottom,
                        displayScroll = displayScroll,
                    )
                }
                // iOS-style scroll edge: instead of a hard cut, the digits passing under the
                // top bar (status bar + history + mode buttons) get a progressive blur
                // (Glasmio progressiveBlurBackdrop) plus a scroll-edge fade, like Salt Player.
                // Glasmio's bar-edge recipe: default 10dp radius; 8dp with a longer fade tail
                // reads closer to Apple's subtle scroll-edge.
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
                    if (chromeBackdrop != null) {
                        Box(
                            Modifier.fillMaxWidth().height(blurZone)
                                .progressiveBlurBackdrop(
                                    backdrop = chromeBackdrop,
                                    active = edgeActive,
                                    alpha = { 1f },
                                )
                        )
                    }
                    // Glasmio's own bar-edge recipe: default blur radius (10dp) with the bar
                    // sampling the captured content. Only the modal menu samples the content —
                    // the in-content glass buttons keep the host's cheap backdrop.
                    val sources = if (chromeBackdrop != null) arrayOf(
                        LocalBlurBackdrop provides chromeBackdrop,
                    ) else emptyArray()
                    CompositionLocalProvider(*sources) {
                        CalculatorTopBar(
                            state = state,
                            palette = palette,
                            compact = dense,
                            topExtra = statusTop,
                            onOpenHistory = onOpenHistory,
                            onOpenNotes = onOpenNotes,
                            onMenuExpanded = { modeMenuOpen = it },
                        )
                    }
                }
            }
        }
    }

    if (pickerFromMounted) {
        UnitPickerSheet(
            initial = state.convertFrom,
            onPick = { state.chooseConvertFrom(it); pickerFrom = false },
            onDismiss = { pickerFrom = false },
            visible = pickerFrom,
        )
    }
    if (pickerToMounted) {
        UnitPickerSheet(
            initial = state.convertTo,
            onPick = { state.chooseConvertTo(it); pickerTo = false },
            onDismiss = { pickerTo = false },
            visible = pickerTo,
        )
    }
    }
}

@Composable
private fun HistoryButton(palette: CalcPalette, size: Dp, onClick: () -> Unit) {
    GlassIconCircle(onClick = onClick, size = size) {
        ClockGlyph(Modifier.size(size * 0.645f), tint = palette.primaryText)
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

/** iOS 26 "Math Notes" menu glyph, traced from the official screenshot (scribbled math note). */
@Composable
private fun MathNotesIcon(tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val sw = w * 0.075f
        fun p(u: Float, v: Float) = Offset(u / 100f * w, v / 100f * h)
        fun line(u1: Float, v1: Float, u2: Float, v2: Float) =
            drawLine(tint, p(u1, v1), p(u2, v2), strokeWidth = sw, cap = StrokeCap.Round)
        // small "y" (top-left)
        line(10f, 5f, 18f, 29f)
        line(37f, 4f, 28f, 29f)
        line(28f, 29f, 20f, 40f)
        // vertical stroke
        line(52f, 0f, 52f, 99f)
        // horizontal bar
        line(0f, 52f, 98f, 52f)
        // sweeping curve from top-right down to bottom-left
        val arc = Path()
        arc.moveTo(0.97f * w, 0.16f * h)
        arc.cubicTo(0.78f * w, 0.20f * h, 0.62f * w, 0.36f * h, 0.45f * w, 0.58f * h)
        arc.cubicTo(0.35f * w, 0.71f * h, 0.20f * w, 0.82f * h, 0.05f * w, 0.86f * h)
        drawPath(arc, tint, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // small "x" (bottom-right)
        line(62f, 71f, 91f, 97f)
        line(91f, 71f, 62f, 97f)
    }
}

@Composable
private fun ModeMenuButton(
    state: CalculatorState,
    palette: CalcPalette,
    size: Dp,
    onOpenNotes: () -> Unit,
    onExpandedChange: (Boolean) -> Unit = {},
) {
    var modeMenu by remember { mutableStateOf(false) }
    var menuGeneration by remember { mutableIntStateOf(0) }
    // Restarting the menu instance on every dismiss removes its popup at once, so the round
    // button is tappable again immediately after a choice (no exit animation to wait out).
    key(menuGeneration) {
        GlasmioMenu(
            expanded = modeMenu,
            onExpandedChange = { want ->
                if (want) {
                    modeMenu = true
                    onExpandedChange(true)
                } else if (modeMenu) {
                    modeMenu = false
                    onExpandedChange(false)
                    menuGeneration++
                }
            },
            itemCount = 4,
            separatorCount = 1,
            reserveCheckmarkSpace = true,
            expandFromAnchor = Alignment.End,
            anchor = { open ->
                GlassIconCircle(onClick = open, size = size) {
                    CalculatorGlyph(Modifier.size(size * 0.84f), tint = palette.primaryText)
                }
            },
        ) { backdrop, close ->
            GlasmioMenuItem(
                title = stringResource(R.string.mode_basic),
                onClick = { state.selectMode(CalcMode.Basic); close() },
                checked = state.mode == CalcMode.Basic,
                icon = { BasicOpsIcon(palette.primaryText) },
                backdrop = backdrop,
            )
            GlasmioMenuItem(
                title = stringResource(R.string.mode_scientific),
                onClick = { state.selectMode(CalcMode.Scientific); close() },
                checked = state.mode == CalcMode.Scientific,
                icon = { FunctionIcon(palette.primaryText) },
                backdrop = backdrop,
            )
            GlasmioMenuItem(
                title = stringResource(R.string.mode_math_notes),
                onClick = { close(); onOpenNotes() },
                checked = false,
                icon = { MathNotesIcon(palette.primaryText) },
                backdrop = backdrop,
            )
            GlasmioMenuSeparator()
            GlasmioMenuItem(
                title = stringResource(R.string.mode_convert),
                onClick = { state.selectMode(CalcMode.Convert); close() },
                checked = state.mode == CalcMode.Convert,
                systemName = "arrow.left.arrow.right",
                backdrop = backdrop,
            )
        }
    }
}

/** Apple's Scientific menu glyph: an italic "ƒ(x)" (SF Symbol "function"). */
@Composable
private fun FunctionIcon(tint: Color) {
    // The menu gives icons a 20dp slot; let this wider glyph centre over it unclipped.
    Text(
        text = "ƒ(x)",
        color = tint,
        fontSize = 17.sp,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Normal,
        maxLines = 1,
        softWrap = false,
        style = TextStyle(fontFamily = androidx.compose.ui.text.font.FontFamily.Serif, letterSpacing = (-0.2).sp),
        modifier = Modifier.wrapContentWidth(unbounded = true, align = Alignment.CenterHorizontally),
    )
}

@Composable
private fun CalculatorTopBar(
    state: CalculatorState,
    palette: CalcPalette,
    compact: Boolean,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
    topExtra: Dp = 0.dp,
    onMenuExpanded: (Boolean) -> Unit = {},
) {
    val button = if (compact) 34.dp else 40.dp
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 2.dp else 6.dp)
            .padding(top = topExtra),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HistoryButton(palette, button, onOpenHistory)
        Spacer(Modifier.weight(1f))
        ModeMenuButton(state, palette, button, onOpenNotes, onExpandedChange = onMenuExpanded)
    }
}

@Composable
private fun PortraitContent(
    state: CalculatorState,
    palette: CalcPalette,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    displayScroll: ScrollState = rememberScrollState(),
) {
    AnimatedContent(
        targetState = state.mode,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(220)) },
        label = "portraitMode",
        modifier = Modifier.fillMaxSize(),
    ) { mode ->
    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp).padding(bottom = bottomInset)) {
        when (mode) {
            CalcMode.Basic -> {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val gap = 7.dp
                    val keyW = (maxWidth - 28.dp - gap * 3) / 4
                    // The top bar is an overlay now; keep the keypad/display metrics identical
                    // to the old layout by excluding its height.
                    val availH = maxHeight - topInset
                    // iOS anchors the keypad to the bottom edge and the digits sit right on top of
                    // it, so the spare height belongs to the display slot (never to a gap under the
                    // number). Keys only shrink when the window is too short for a minimum display.
                    val minDisplay = (availH.value * 0.22f).coerceIn(48f, 110f).dp
                    val keyByHeight = (availH - minDisplay - gap * 4 - 14.dp) / 5
                    // In a short window (freeform / small window) MIUI-style: the 4 columns keep
                    // spanning the full width and the keys become shorter pills, instead of the
                    // whole grid shrinking sideways and leaving empty margins along the edges.
                    val keyHeight = minOf(keyW, keyByHeight).coerceAtLeast(20.dp)
                    val keyWidth = if (keyByHeight < keyW) keyW else keyHeight
                    val keypadH = keyHeight * 5 + gap * 4 + 14.dp
                    Column(Modifier.fillMaxSize()) {
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            // Short windows must never clip the result: size the digits from the slot height.
                            val base = ((maxHeight - topInset - 6.dp).value * 0.60f).coerceIn(16f, 58f)
                            NumberDisplay(
                                state, palette, base = base,
                                topInset = topInset + 6.dp,
                                fadeHeight = topInset,
                                scroll = displayScroll,
                            )
                        }
                        Box(
                            Modifier.fillMaxWidth().height(keypadH).padding(bottom = 10.dp),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            BasicGridSized(
                                state, palette, keyWidth = keyWidth, keyHeight = keyHeight, gap = gap,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                }
            }
            CalcMode.Scientific -> {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    // Keep the old 1 : 3.35 split of the space below the bar so the keypad
                    // and the digits stay exactly where they were.
                    val keypadH = (maxHeight - topInset) * (3.35f / 4.35f)
                    Column(Modifier.fillMaxSize()) {
                        BoxWithConstraints(
                            Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.BottomEnd,
                        ) {
                            val base = ((maxHeight - topInset - 6.dp).value * 0.56f).coerceIn(15f, 44f)
                            NumberDisplay(
                                state, palette, base = base,
                                topInset = topInset + 6.dp,
                                fadeHeight = topInset,
                                scroll = displayScroll,
                            )
                        }
                        ScientificKeypad(
                            state, palette,
                            Modifier.fillMaxWidth().height(keypadH).padding(bottom = 6.dp),
                        )
                    }
                }
            }
            CalcMode.Convert -> {
                if (state.convertFromBasic) {
                    // iPhone: Convert entered from Basic keeps the basic 4-column keypad.
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                        val gap = 7.dp
                        val widthDp = maxWidth.value
                        val keyW = (maxWidth - 28.dp - gap * 3) / 4
                        val availH = maxHeight - topInset
                        val minDisplay = (availH.value * 0.30f).coerceIn(56f, 150f).dp
                        val keyByHeight = (availH - minDisplay - gap * 4 - 14.dp) / 5
                        val keyHeight = minOf(keyW, keyByHeight).coerceAtLeast(20.dp)
                        val keyWidth = if (keyByHeight < keyW) keyW else keyHeight
                        val keypadH = keyHeight * 5 + gap * 4 + 14.dp
                        Column(Modifier.fillMaxSize()) {
                            Spacer(Modifier.weight(1f))
                            // iOS 26: two big value rows (same size class as the main display)
                            // stacked tightly right above the keypad.
                            ConvertDisplay(
                                state, palette, onPickFrom, onPickTo,
                                valueSp = (widthDp * 0.148f).coerceIn(20f, 58f),
                                rowHeight = null,
                            )
                            Spacer(Modifier.height(12.dp))
                            Box(
                                Modifier.fillMaxWidth().height(keypadH).padding(bottom = 10.dp),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                BasicGridSized(
                                    state, palette, keyWidth = keyWidth, keyHeight = keyHeight, gap = gap,
                                    modifier = Modifier.padding(bottom = 4.dp),
                                )
                            }
                        }
                    }
                } else {
                    // Scientific-convert: same compact two-row block, bottom-aligned right above
                    // the keypad (matches the basic-convert layout / official screenshot).
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        val keypadH = (maxHeight - topInset) * (3.35f / 4.35f)
                        val widthDp = maxWidth.value
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxWidth().weight(1f)) {
                                Column(Modifier.fillMaxSize()) {
                                    Spacer(Modifier.weight(1f))
                                    ConvertDisplay(
                                        state, palette, onPickFrom, onPickTo,
                                        valueSp = (widthDp * 0.148f).coerceIn(20f, 58f),
                                        rowHeight = null,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }
                            }
                            ScientificKeypad(
                                state, palette,
                                Modifier.fillMaxWidth().height(keypadH).padding(bottom = 6.dp),
                            )
                        }
                    }
                }
            }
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
) {
    AnimatedContent(
        targetState = state.mode,
        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(220)) },
        label = "landscapeMode",
        modifier = Modifier.fillMaxSize(),
    ) { mode ->
        when (mode) {
            CalcMode.Basic -> LandscapeBasic(state, palette, onOpenHistory, onOpenNotes)
            CalcMode.Scientific -> LandscapeWide(state, palette, convert = false, onOpenHistory = onOpenHistory, onOpenNotes = onOpenNotes, onPickFrom = onPickFrom, onPickTo = onPickTo)
            CalcMode.Convert -> LandscapeWide(state, palette, convert = true, onOpenHistory = onOpenHistory, onOpenNotes = onOpenNotes, onPickFrom = onPickFrom, onPickTo = onPickTo)
        }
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
) {
    // Measured from a real iPhone iOS 18 landscape-basic photo: five wide pills per row
    // spanning ~83% of the screen width (8.3% side margins), pill width:height ~3.1:1,
    // keypad pinned to the bottom; the display sits right above it, and the two round
    // glass buttons stay in the top corners.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val gap = 6.dp
        val side = maxWidth * 0.083f
        val keyW = (maxWidth - side * 2 - gap * 4) / 5
        val headerMin = 76.dp
        val keyH = minOf((maxHeight - headerMin - gap * 3) / 4, keyW / 3.05f)
        Column(Modifier.fillMaxSize().padding(bottom = 8.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Box(Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 4.dp)) {
                    HistoryButton(palette, 40.dp, onOpenHistory)
                }
                Box(Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 4.dp)) {
                    ModeMenuButton(state, palette, 40.dp, onOpenNotes)
                }
                BoxWithConstraints(
                    Modifier.align(Alignment.BottomEnd).fillMaxWidth().padding(horizontal = 18.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    val base = (maxHeight.value * 0.62f).coerceIn(24f, 45f)
                    NumberDisplay(state, palette, base = base)
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = side)) {
                LandscapeBasicGrid(state, palette, keyW, keyH, gap)
            }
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
                    ConvertDisplay(state, palette, onPickFrom, onPickTo, compact = true, valueSp = 22f)
                }
            } else {
                BoxWithConstraints(
                    Modifier.weight(1f).fillMaxHeight().padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    val base = (maxHeight.value * 0.60f).coerceIn(16f, 42f)
                    NumberDisplay(state, palette, base = base, centerVertically = true)
                }
            }
            ModeMenuButton(state, palette, 40.dp, onOpenNotes)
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
    topInset: Dp = 0.dp,
    fadeHeight: Dp = 0.dp,
    scroll: ScrollState = rememberScrollState(),
    centerVertically: Boolean = false,
) {
    val main = state.mainDisplay
    val sub = state.subDisplay
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val measurer = rememberTextMeasurer()
    val shownMain = when (main) {
        "Error" -> stringResource(R.string.error)
        "Indeterminate" -> stringResource(R.string.result_indeterminate)
        else -> main
    }
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        val availPx = constraints.maxWidth
        val mainStyle = TextStyle(
            fontFamily = CalcFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        )
        val subStyle = TextStyle(
            fontFamily = CalcFontFamily,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        )
        // Measured with the same weight the text is drawn with, otherwise the fit
        // under-estimates the width and long numbers overflow the screen.
        val cjkMain = shownMain.any { it.code >= 0x2E80 }
        val mainStart = if (cjkMain) base * 1.04f else base
        val mainLayout = layoutDisplay(
            shownMain, measurer, mainStyle, mainStart,
            minSp = (base * 0.5f).coerceAtLeast(18f),
            floorSp = 12f,
            availPx = availPx,
        )
        val subStart = (base * 0.45f).coerceIn(15f, 26f)
        val subLayout = layoutDisplay(
            sub, measurer, subStyle, subStart,
            minSp = (subStart * 0.6f).coerceAtLeast(12f),
            floorSp = 10f,
            availPx = availPx,
        )
        // New lines appear below: keep the newest part visible when content grows.
        LaunchedEffect(shownMain, sub) {
            delay(60)
            scroll.scrollTo(scroll.maxValue)
        }
        val fadePx = with(LocalDensity.current) { fadeHeight.toPx() }.coerceAtLeast(1f)
        val fadeModifier = if (fadeHeight > 0.dp) {
            Modifier.scrollEdgeContentFade(
                progress = { (scroll.value / fadePx).coerceIn(0f, 1f) },
                headerHeight = fadeHeight,
                solidBackgroundColor = palette.background,
            )
        } else Modifier
        Box(
            Modifier.fillMaxSize().then(fadeModifier),
            contentAlignment = if (centerVertically) Alignment.CenterEnd else Alignment.BottomEnd,
        ) {
            Box(Modifier.fillMaxWidth().verticalScroll(scroll)) {
                Column(
                    Modifier.fillMaxWidth().padding(top = topInset),
                    horizontalAlignment = Alignment.End,
                ) {
                    if (sub.isNotEmpty()) {
                        Text(
                            text = subLayout.text,
                            color = if (palette.dark) Color(0xFF83838A) else palette.secondaryText,
                            fontSize = subLayout.fontSizeSp.sp,
                            lineHeight = (subLayout.fontSizeSp * 1.14f).sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = if (subLayout.wrapped) Int.MAX_VALUE else 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            textAlign = TextAlign.End,
                            style = subStyle,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    Text(
                        text = mainLayout.text,
                        color = palette.primaryText,
                        fontSize = mainLayout.fontSizeSp.sp,
                        lineHeight = (mainLayout.fontSizeSp * 1.12f).sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (mainLayout.wrapped) Int.MAX_VALUE else 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.End,
                        style = mainStyle,
                        modifier = Modifier.fillMaxWidth().pointerInput(main) {
                            detectTapGestures(onLongPress = {
                                clipboard.setText(AnnotatedString(main))
                                Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                            })
                        },
                    )
                }
            }
        }
    }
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
    val vPad: Dp = if (compact) 1.dp else 3.dp
    val chevron: Dp = if (compact) 9.dp else 11.dp
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Fit both value strings (drawn SemiBold) inside the width left after the swap glyph
        // and the unit label, measured with the same style — long values never spill.
        val swapPx = with(density) { ((valueSp * 1.05f).coerceIn(24f, 40f).dp + 24.dp).toPx() }
        val unitFont = (valueSp * 0.40f).coerceAtLeast(10f).sp
        val unitStyle = TextStyle(fontFamily = CalcFontFamily, fontWeight = FontWeight.Medium, fontSize = unitFont)
        val unitPx = maxOf(
            measurer.measure(AnnotatedString(state.convertFrom.unit.id), unitStyle, maxLines = 1).size.width,
            measurer.measure(AnnotatedString(state.convertTo.unit.id), unitStyle, maxLines = 1).size.width,
        )
        val availPx = with(density) { maxWidth.toPx() } - swapPx - unitPx
        fun fitValue(text: String): Float {
            if (text.isEmpty()) return valueSp
            val w = measurer.measure(
                AnnotatedString(text),
                TextStyle(
                    fontFamily = CalcFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                    fontSize = valueSp.sp,
                ),
                maxLines = 1,
                softWrap = false,
            ).size.width
            return if (w > availPx && w > 0) (valueSp * availPx / w).coerceAtLeast(12f) else valueSp
        }
        val fitted = minOf(fitValue(fromText), fitValue(toText))
        val valueSize: TextUnit = fitted.sp
        val unitSize: TextUnit = (fitted * 0.40f).coerceAtLeast(10f).sp
        val swapSize: Dp = (fitted * 1.05f).coerceIn(24f, 40f).dp
        val swapIcon: Dp = (fitted * 0.58f).coerceIn(14f, 22f).dp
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
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            style = TextStyle(fontFamily = CalcFontFamily, 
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
            val unitColor = if (active) palette.primaryText.copy(alpha = 0.85f) else palette.secondaryText
            Text(unit, color = unitColor, fontSize = unitSize, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(2.dp))
            SfIcon("chevron.up.chevron.down", null, size = chevron, tint = unitColor)
        }
    }
}
