package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.world303.ios27calculator.calc.CalculatorState
import kotlin.math.min

private data class PadKey(
    val text: String,
    val active: Boolean = false,
    val icon: String? = null,
    val action: (CalculatorState) -> Unit,
)

/**
 * Key labels are centred by line box; without an explicit lineHeight the Material default
 * (24sp) is kept when the font shrinks in a short pill, pushing the glyph below centre.
 */
private fun keyTextStyle(size: TextUnit): TextStyle = TextStyle(
    fontFamily = CalcFontFamily,
    lineHeight = size * 1.1f,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/**
 * One keypad row. Puts the pressed key (and its whole row) above neighbouring keys so the
 * press/lift animation is never clipped by the buttons next to it.
 */
@Composable
private fun KeyRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    val host = remember { KeyPressHost() }
    CompositionLocalProvider(LocalKeyPressHost provides host) {
        Box(Modifier.zIndex(if (host.pressed != null) 2f else 0f)) {
            Row(modifier, horizontalArrangement = horizontalArrangement, content = content)
        }
    }
}

@Composable
fun BasicKeypad(
    state: CalculatorState,
    palette: CalcPalette,
    modifier: Modifier = Modifier,
    pill: Boolean = false,
    gap: Dp = 7.dp,
) {
    val keyShape: Shape = if (pill) CapsuleShape else CircleShape
    val digitFont = if (pill) 34.sp else 36.sp
    val funcFont = 30.sp
    val opFont = if (pill) 36.sp else 38.sp
    val ratio = if (pill) 1.45f else 1f

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                onClick = { state.pressBackspace() },
                onLongClick = { state.pressClear(longPress = true) },
                tint = palette.functionKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.functionText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                content = {
                    SfIcon("delete.left", null, size = if (pill) 25.dp else 27.dp, tint = palette.functionText)
                },
            )
            CalcKey(
                onClick = { state.pressClear() },
                onLongClick = { state.pressClear(longPress = true) },
                tint = palette.functionKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.functionText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                fontSize = funcFont,
                label = state.clearLabel,
            )
            CalcKey(
                onClick = { state.pressPercent() },
                tint = palette.functionKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.functionText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                fontSize = funcFont,
                label = "%",
            )
            CalcKey(
                onClick = { state.pressOperator('÷') },
                tint = palette.operatorKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.operatorText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                fontSize = opFont,
                label = "÷",
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey(state, palette, keyShape, ratio, digitFont, "7")
            DigitKey(state, palette, keyShape, ratio, digitFont, "8")
            DigitKey(state, palette, keyShape, ratio, digitFont, "9")
            OperatorKey(state, palette, keyShape, ratio, opFont, "×", '×')
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey(state, palette, keyShape, ratio, digitFont, "4")
            DigitKey(state, palette, keyShape, ratio, digitFont, "5")
            DigitKey(state, palette, keyShape, ratio, digitFont, "6")
            OperatorKey(state, palette, keyShape, ratio, opFont, "−", '−')
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey(state, palette, keyShape, ratio, digitFont, "1")
            DigitKey(state, palette, keyShape, ratio, digitFont, "2")
            DigitKey(state, palette, keyShape, ratio, digitFont, "3")
            OperatorKey(state, palette, keyShape, ratio, opFont, "+", '+')
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                onClick = { state.pressToggleSign() },
                tint = palette.digitKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.digitText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                fontSize = if (pill) 26.sp else 28.sp,
                label = "+/−",
            )
            DigitKey(state, palette, keyShape, ratio, digitFont, "0")
            CalcKey(
                onClick = { state.pressDot() },
                tint = palette.digitKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.digitText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                fontSize = digitFont,
                label = ".",
            )
            CalcKey(
                onClick = { state.pressEquals() },
                tint = palette.operatorKey,
                isDark = palette.dark,
                shape = keyShape,
                textColor = palette.operatorText,
                modifier = Modifier.weight(1f).aspectRatio(ratio),
                fontSize = opFont,
                label = "=",
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.DigitKey(
    state: CalculatorState,
    palette: CalcPalette,
    shape: Shape,
    ratio: Float,
    fontSize: TextUnit,
    digit: String,
) {
    CalcKey(
        onClick = { state.pressDigit(digit[0]) },
        tint = palette.digitKey,
        isDark = palette.dark,
        shape = shape,
        textColor = palette.digitText,
        modifier = Modifier.weight(1f).aspectRatio(ratio),
        fontSize = fontSize,
        label = digit,
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.OperatorKey(
    state: CalculatorState,
    palette: CalcPalette,
    shape: Shape,
    ratio: Float,
    fontSize: TextUnit,
    label: String,
    op: Char,
) {
    CalcKey(
        onClick = { state.pressOperator(op) },
        tint = palette.operatorKey,
        isDark = palette.dark,
        shape = shape,
        textColor = palette.operatorText,
        modifier = Modifier.weight(1f).aspectRatio(ratio),
        fontSize = fontSize,
        label = label,
    )
}

@Composable
fun ScientificKeypad(
    state: CalculatorState,
    palette: CalcPalette,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val W = maxWidth
        val H = maxHeight
        val hp = 12.dp
        val bg = 6.dp
        val gridW = W - hp * 2
        // Apple's scientific keys are not circles: they are slightly wide capsules
        // (measured from the official iOS screenshot: 58 x 54 px, gap ~ 12 px — ratio w/h ~ 1.074,
        // gap ~ 0.21 x key width). Keep that proportion and let the 6 columns span the full width.
        val sg = gridW * 0.031f
        val sciKeyW = (gridW - sg * 5) / 6
        val sciKeyH0 = sciKeyW / 1.074f
        val pillW = (gridW - bg * 3) / 4
        val pillH = pillW / 1.55f
        // Gaps/spacers are fixed in dp and do not scale, so subtract them before dividing.
        val gaps = sg * 4 + 8.dp + bg * 4
        val naturalRows = (sciKeyH0 + pillH) * 5
        val scale = if (naturalRows <= 0.dp) 1f
        else ((H - gaps) * 0.95f / naturalRows).coerceIn(0.15f, 1f)
        // In a short / small window only the key HEIGHT shrinks: the columns keep their full
        // width, so the keys become wide capsules (like the basic pills below) instead of
        // shrinking into small circles with empty space between them.
        val sciKeyH = sciKeyH0 * scale
        val pillHeight = pillH * scale

        val rows: List<List<PadKey>> = buildScientificRows(state)

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
            rows.forEachIndexed { rowIndex, row ->
                KeyRow(
                    modifier = Modifier.width(gridW),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    row.forEach { key ->
                        CalcKey(
                            onClick = { key.action(state) },
                            tint = palette.sciKey,
                            isDark = palette.dark,
                            shape = CapsuleShape,
                            textColor = if (key.active) Color.White else palette.primaryText,
                            modifier = Modifier.width(sciKeyW).height(sciKeyH),
                            content = {
                                if (key.icon != null) {
                                    SfIcon(key.icon, null, size = sciKeyH * 0.42f, tint = palette.primaryText)
                                } else {
                                    val keyFont = sciFontSize(key.text, sciKeyH)
                                    androidx.compose.material3.Text(
                                        text = mathLabel(key.text),
                                        color = if (key.active) Color.White else palette.primaryText,
                                        fontSize = keyFont,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        style = keyTextStyle(keyFont),
                                    )
                                }
                            },
                        )
                    }
                }
                if (rowIndex < rows.lastIndex) Spacer(Modifier.height(sg))
            }
            Spacer(Modifier.height(8.dp))
            BasicGridSized(state, palette, keyWidth = pillW, keyHeight = pillHeight, gap = bg)
        }
    }
}

private fun sciFontSize(text: String, size: Dp): TextUnit {
    val plain = text.replace(Regex("\\^\\{[^}]*\\}|_\\{[^}]*\\}"), "")
    // Scale glyphs with the key so shrunken (short-window / landscape) keypads never wrap.
    val base = (size.value * 0.36f).coerceIn(9.0f, 17.5f)
    return when {
        plain.length >= 6 -> (base - 1.5f).coerceAtLeast(8.0f).sp
        plain.length >= 4 -> (base - 0.5f).sp
        else -> base.sp
    }
}

@Composable
fun BasicGridSized(
    state: CalculatorState,
    palette: CalcPalette,
    keyWidth: Dp,
    keyHeight: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    val shape: Shape = CapsuleShape
    fun key(): Modifier = Modifier.width(keyWidth).height(keyHeight)
    // Everything scales with the key height so shrunken (convert / short-window) keypads keep text inside.
    val kh = keyHeight.value
    val funcFont = (kh * 0.46f).coerceIn(10f, 30f).sp
    val opFont = (kh * 0.50f).coerceIn(11f, 33f).sp
    val digitFont = (kh * 0.48f).coerceIn(11f, 32f).sp
    val signIcon = (kh * 0.42f).coerceIn(10f, 34f).dp
    val delIcon = (kh * 0.55f).coerceIn(12f, 38f).dp

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        KeyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                onClick = { state.pressBackspace() },
                onLongClick = { state.pressClear(longPress = true) },
                tint = palette.functionKey, isDark = palette.dark, shape = shape, textColor = palette.functionText,
                modifier = key(), content = {
                    SfIcon("delete.left", null, size = delIcon, tint = palette.functionText)
                },
            )
            CalcKey(
                onClick = { state.pressClear() }, onLongClick = { state.pressClear(longPress = true) },
                tint = palette.functionKey, isDark = palette.dark, shape = shape, textColor = palette.functionText,
                modifier = key(), fontSize = funcFont, label = state.clearLabel,
            )
            CalcKey(
                onClick = { state.pressPercent() },
                tint = palette.functionKey, isDark = palette.dark, shape = shape, textColor = palette.functionText,
                modifier = key(), fontSize = funcFont, label = "%",
            )
            CalcKey(
                onClick = { state.pressOperator('÷') },
                tint = palette.operatorKey, isDark = palette.dark, shape = shape, textColor = palette.operatorText,
                modifier = key(), fontSize = opFont, label = "÷",
            )
        }
        listOf(
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
        ).forEach { row ->
            KeyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.take(3).forEach { d ->
                    CalcKey(
                        onClick = { state.pressDigit(d[0]) },
                        tint = palette.digitKey, isDark = palette.dark, shape = shape, textColor = palette.digitText,
                        modifier = key(), fontSize = digitFont, label = d,
                    )
                }
                val op = row[3][0]
                CalcKey(
                    onClick = { state.pressOperator(op) },
                    tint = palette.operatorKey, isDark = palette.dark, shape = shape, textColor = palette.operatorText,
                    modifier = key(), fontSize = opFont, label = row[3],
                )
            }
        }
        KeyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                onClick = { state.pressToggleSign() },
                onHold = LocalEasterEggGate.current,
                tint = palette.digitKey, isDark = palette.dark, shape = shape, textColor = palette.digitText,
                modifier = key(),
                content = { PlusMinusGlyph(tint = palette.digitText, size = signIcon) },
            )
            CalcKey(
                onClick = { state.pressDigit('0') },
                tint = palette.digitKey, isDark = palette.dark, shape = shape, textColor = palette.digitText,
                modifier = key(), fontSize = digitFont, label = "0",
            )
            CalcKey(
                onClick = { state.pressDot() },
                tint = palette.digitKey, isDark = palette.dark, shape = shape, textColor = palette.digitText,
                modifier = key(), fontSize = digitFont, label = ".",
            )
            CalcKey(
                onClick = { state.pressEquals() },
                tint = palette.operatorKey, isDark = palette.dark, shape = shape, textColor = palette.operatorText,
                modifier = key(), fontSize = opFont, label = "=",
            )
        }
    }
}

private fun buildScientificRows(state: CalculatorState): List<List<PadKey>> {
    val second = state.second
    val row1 = listOf(
        PadKey("(") { it.pressOpenParen() },
        PadKey(")") { it.pressCloseParen() },
        PadKey("mc") { it.pressMemory("mc") },
        PadKey("m+") { it.pressMemory("m+") },
        PadKey("m−") { it.pressMemory("m-") },
        PadKey("mr") { it.pressMemory("mr") },
    )
    val row2 = listOf(
        PadKey("2^{nd}", active = second) { it.toggleSecond() },
        PadKey("x^{2}") { it.pressPostfix("square") },
        PadKey("x^{3}") { it.pressPostfix("cube") },
        PadKey("x^{y}") { it.pressPowY() },
        if (second) PadKey("2^{x}") { it.pressPostfix("exp2") }
        else PadKey("e^{x}") { it.pressPostfix("expE") },
        PadKey("10^{x}") { it.pressPostfix("exp10") },
    )
    val row3 = listOf(
        PadKey("1/_{x}") { it.pressPostfix("reciprocal") },
        PadKey("^{2}√x") { it.pressPostfix("sqrt") },
        PadKey("^{3}√x") { it.pressPostfix("cbrt") },
        PadKey("^{y}√x") { it.pressPostfix("yroot") },
        if (second) PadKey("log_{2}") { it.pressFunction("log2") }
        else PadKey("ln") { it.pressFunction("ln") },
        PadKey("log_{10}") { it.pressFunction("log10") },
    )
    val row4 = listOf(
        PadKey("x!") { it.pressPostfix("factorial") },
        if (second) PadKey("sin^{-1}") { it.pressFunction("asin") } else PadKey("sin") { it.pressFunction("sin") },
        if (second) PadKey("cos^{-1}") { it.pressFunction("acos") } else PadKey("cos") { it.pressFunction("cos") },
        if (second) PadKey("tan^{-1}") { it.pressFunction("atan") } else PadKey("tan") { it.pressFunction("tan") },
        PadKey("e") { it.pressConstant("e") },
        PadKey("EE") { it.pressEE() },
    )
    val row5 = listOf(
        PadKey("Rand") { it.pressRand() },
        if (second) PadKey("sinh^{-1}") { it.pressFunction("asinh") } else PadKey("sinh") { it.pressFunction("sinh") },
        if (second) PadKey("cosh^{-1}") { it.pressFunction("acosh") } else PadKey("cosh") { it.pressFunction("cosh") },
        if (second) PadKey("tanh^{-1}") { it.pressFunction("atanh") } else PadKey("tanh") { it.pressFunction("tanh") },
        PadKey("π") { it.pressConstant("π") },
        PadKey(if (state.radians) "Deg" else "Rad") { it.toggleAngle() },
    )
    return listOf(row1, row2, row3, row4, row5)
}


@Composable
fun SciGridSized(
    state: CalculatorState,
    palette: CalcPalette,
    keySize: Dp,
    gap: Dp,
    modifier: Modifier = Modifier,
) {
    val rows = buildScientificRows(state)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            KeyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { key ->
                    CalcKey(
                        onClick = { key.action(state) },
                        tint = palette.sciKey,
                        isDark = palette.dark,
                        shape = CircleShape,
                        textColor = if (key.active) Color.White else palette.primaryText,
                        modifier = Modifier.size(keySize),
                        content = {
                            if (key.icon != null) {
                                SfIcon(key.icon, null, size = keySize * 0.42f, tint = palette.primaryText)
                            } else {
                                androidx.compose.material3.Text(
                                    text = mathLabel(key.text),
                                    color = if (key.active) Color.White else palette.primaryText,
                                    fontSize = sciFontSize(key.text, keySize),
                                    fontWeight = if (key.active) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                )
                            }
                        },
                    )
                }
            }
        }
    }
}


/* ------------------------------------------------------------------ *
 * iOS 18/26 landscape keypads: wide pill keys.
 * Basic: 5 columns x 4 rows; Scientific/Convert: 10 columns x 5 rows.
 * Matches Apple's landscape screenshots (display top-right, wide pills).
 * ------------------------------------------------------------------ */

private sealed interface PillStyle { data object Sci : PillStyle; data object Digit : PillStyle; data object Func : PillStyle; data object Op : PillStyle }

private data class PillKey(
    val text: String,
    val style: PillStyle,
    val active: Boolean = false,
    val icon: String? = null,
    val longAction: ((CalculatorState) -> Unit)? = null,
    val action: (CalculatorState) -> Unit,
)

@Composable
private fun PillCalcKey(
    key: PillKey,
    state: CalculatorState,
    palette: CalcPalette,
    keyW: Dp,
    keyH: Dp,
    shape: Shape,
) {
    val tint = when (key.style) {
        PillStyle.Sci, PillStyle.Digit -> palette.digitKey
        PillStyle.Func -> palette.functionKey
        PillStyle.Op -> palette.operatorKey
    }
    val textColor = when (key.style) {
        PillStyle.Func -> palette.functionText
        PillStyle.Op -> palette.operatorText
        else -> palette.primaryText
    }
    val kh = keyH.value
    CalcKey(
        onClick = { key.action(state) },
        onLongClick = key.longAction?.let { { it(state) } },
        tint = tint, isDark = palette.dark, shape = shape, textColor = textColor,
        modifier = Modifier.width(keyW).height(keyH),
        content = {
            when {
                key.icon != null -> SfIcon(key.icon, null, size = (kh * 0.46f).coerceIn(12f, 30f).dp, tint = textColor)
                key.text == "+/−" -> PlusMinusGlyph(tint = textColor, size = (kh * 0.52f).coerceIn(12f, 32f).dp)
                key.style == PillStyle.Sci -> {
                    val fs = sciFontSize(key.text, keyH).let { (it.value * 1.12f).sp }
                    androidx.compose.material3.Text(
                        text = mathLabel(key.text),
                        color = if (key.active) Color.White else textColor,
                        fontSize = fs,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        style = keyTextStyle(fs),
                    )
                }
                key.style == PillStyle.Func -> {
                    val fs = (kh * 0.44f).coerceIn(10f, 30f).sp
                    androidx.compose.material3.Text(
                        text = mathLabel(key.text), color = textColor,
                        fontSize = fs, maxLines = 1, fontWeight = FontWeight.SemiBold, style = keyTextStyle(fs),
                    )
                }
                key.style == PillStyle.Op -> if (key.text == "−") {
                    MinusBar(textColor, (kh * 0.52f).coerceIn(11f, 36f).sp)
                } else {
                    val fs = (kh * 0.52f).coerceIn(11f, 36f).sp
                    androidx.compose.material3.Text(
                        text = mathLabel(key.text), color = textColor,
                        fontSize = fs, maxLines = 1, fontWeight = FontWeight.SemiBold, style = keyTextStyle(fs),
                    )
                }
                else -> {
                    val fs = (kh * 0.50f).coerceIn(11f, 34f).sp
                    androidx.compose.material3.Text(
                        text = mathLabel(key.text), color = textColor,
                        fontSize = fs, maxLines = 1, fontWeight = FontWeight.SemiBold, style = keyTextStyle(fs),
                    )
                }
            }
        },
    )
}

@Composable
private fun PillGrid(rows: List<List<PillKey>>, state: CalculatorState, palette: CalcPalette, keyW: Dp, keyH: Dp, gap: Dp, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            KeyRow(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEach { key -> PillCalcKey(key, state, palette, keyW, keyH, CapsuleShape) }
            }
        }
    }
}

/** iOS 18+ landscape Basic: 5 pill columns x 4 rows. */
@Composable
fun LandscapeBasicGrid(state: CalculatorState, palette: CalcPalette, keyW: Dp, keyH: Dp, gap: Dp, modifier: Modifier = Modifier) {
    fun d(t: String) = PillKey(t, PillStyle.Digit) { s -> s.pressDigit(t[0]) }
    fun op(t: String, c: Char) = PillKey(t, PillStyle.Op) { s -> s.pressOperator(c) }
    val rows = listOf(
        listOf(d("7"), d("8"), d("9"),
            PillKey(state.clearLabel, PillStyle.Func) { s -> s.pressClear() },
            op("÷", '÷')),
        listOf(d("4"), d("5"), d("6"),
            PillKey("+/−", PillStyle.Func) { s -> s.pressToggleSign() },
            op("×", '×')),
        listOf(d("1"), d("2"), d("3"),
            PillKey("%", PillStyle.Func) { s -> s.pressPercent() },
            op("−", '−')),
        listOf(
            PillKey("", PillStyle.Func, icon = "delete.left", longAction = { s -> s.pressClear(longPress = true) }) { s -> s.pressBackspace() },
            d("0"),
            PillKey(".", PillStyle.Digit) { s -> s.pressDot() },
            PillKey("=", PillStyle.Op) { s -> s.pressEquals() },
            op("+", '+'),
        ),
    )
    PillGrid(rows, state, palette, keyW, keyH, gap, modifier)
}

/** iOS 18+ landscape Scientific: 10 pill columns x 5 rows, exactly as Apple lays it out. */
@Composable
fun LandscapeSciGrid(state: CalculatorState, palette: CalcPalette, keyW: Dp, keyH: Dp, gap: Dp, modifier: Modifier = Modifier) {
    val second = state.second
    fun s(t: String, active: Boolean = false, action: (CalculatorState) -> Unit) = PillKey(t, PillStyle.Sci, active = active, action = action)
    fun d(t: String) = PillKey(t, PillStyle.Digit) { st -> st.pressDigit(t[0]) }
    fun f(t: String, action: (CalculatorState) -> Unit) = PillKey(t, PillStyle.Func, action = action)
    fun o(t: String, c: Char) = PillKey(t, PillStyle.Op) { st -> st.pressOperator(c) }

    val rows = listOf(
        listOf(
            s("(") { it.pressOpenParen() }, s(")") { it.pressCloseParen() },
            s("mc") { it.pressMemory("mc") }, s("m+") { it.pressMemory("m+") },
            s("m−") { it.pressMemory("m-") }, s("mr") { it.pressMemory("mr") },
            f(state.clearLabel) { it.pressClear() }, f("+/−") { it.pressToggleSign() },
            f("%") { it.pressPercent() }, o("÷", '÷'),
        ),
        listOf(
            s("2^{nd}", active = second) { it.toggleSecond() },
            s("x^{2}") { it.pressPostfix("square") }, s("x^{3}") { it.pressPostfix("cube") },
            s("x^{y}") { it.pressPowY() },
            if (second) s("2^{x}") { it.pressPostfix("exp2") } else s("e^{x}") { it.pressPostfix("expE") },
            s("10^{x}") { it.pressPostfix("exp10") },
            d("7"), d("8"), d("9"), o("×", '×'),
        ),
        listOf(
            s("1/_{x}") { it.pressPostfix("reciprocal") },
            s("^{2}√x") { it.pressPostfix("sqrt") }, s("^{3}√x") { it.pressPostfix("cbrt") },
            s("^{y}√x") { it.pressPostfix("yroot") },
            if (second) s("log_{2}") { it.pressFunction("log2") } else s("ln") { it.pressFunction("ln") },
            s("log_{10}") { it.pressFunction("log10") },
            d("4"), d("5"), d("6"), o("−", '−'),
        ),
        listOf(
            s("x!") { it.pressPostfix("factorial") },
            if (second) s("sin^{-1}") { it.pressFunction("asin") } else s("sin") { it.pressFunction("sin") },
            if (second) s("cos^{-1}") { it.pressFunction("acos") } else s("cos") { it.pressFunction("cos") },
            if (second) s("tan^{-1}") { it.pressFunction("atan") } else s("tan") { it.pressFunction("tan") },
            s("e") { it.pressConstant("e") }, s("EE") { it.pressEE() },
            d("1"), d("2"), d("3"), o("+", '+'),
        ),
        listOf(
            PillKey("", PillStyle.Func, icon = "delete.left", longAction = { st -> st.pressClear(longPress = true) }) { st -> st.pressBackspace() },
            if (second) s("sinh^{-1}") { it.pressFunction("asinh") } else s("sinh") { it.pressFunction("sinh") },
            if (second) s("cosh^{-1}") { it.pressFunction("acosh") } else s("cosh") { it.pressFunction("cosh") },
            if (second) s("tanh^{-1}") { it.pressFunction("atanh") } else s("tanh") { it.pressFunction("tanh") },
            s("π") { it.pressConstant("π") },
            s(if (state.radians) "Deg" else "Rad") { it.toggleAngle() },
            PillKey("Rand", PillStyle.Digit) { st -> st.pressRand() },
            d("0"), PillKey(".", PillStyle.Digit) { st -> st.pressDot() },
            PillKey("=", PillStyle.Op) { st -> st.pressEquals() },
        ),
    )
    PillGrid(rows, state, palette, keyW, keyH, gap, modifier)
}
