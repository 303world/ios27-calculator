package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
        val sg = 5.dp
        val bg = 6.dp
        val sciW = (W - hp * 2 - sg * 5) / 6
        val pillW = (W - hp * 2 - bg * 3) / 4
        val pillH = pillW / 1.55f
        // Gaps/spacers are fixed in dp and do not scale, so subtract them before dividing.
        val gaps = sg * 4 + 8.dp + bg * 4
        val naturalRows = (sciW + pillH) * 5
        val scale = if (naturalRows <= 0.dp) 1f
        else ((H - gaps) * 0.95f / naturalRows).coerceIn(0.15f, 1f)
        val sciSize = sciW * scale
        val pillHeight = pillH * scale

        val rows: List<List<PadKey>> = buildScientificRows(state)

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
            rows.forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(sg)) {
                    row.forEach { key ->
                        CalcKey(
                            onClick = { key.action(state) },
                            tint = palette.sciKey,
                            isDark = palette.dark,
                            shape = CircleShape,
                            textColor = if (key.active) Color.White else palette.primaryText,
                            modifier = Modifier.size(sciSize),
                            content = {
                                if (key.icon != null) {
                                    SfIcon(key.icon, null, size = sciSize * 0.42f, tint = palette.primaryText)
                                } else {
                                    androidx.compose.material3.Text(
                                        text = mathLabel(key.text),
                                        color = if (key.active) Color.White else palette.primaryText,
                                        fontSize = sciFontSize(key.text, sciSize),
                                        fontWeight = if (key.active) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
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
    val opFont = (kh * 0.52f).coerceIn(11f, 34f).sp
    val digitFont = (kh * 0.50f).coerceIn(11f, 33f).sp
    val signFont = (kh * 0.38f).coerceIn(9f, 25f).sp
    val delIcon = (kh * 0.38f).coerceIn(10f, 25f).dp

    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                onClick = { state.pressBackspace() },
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
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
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
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            CalcKey(
                onClick = { state.pressToggleSign() },
                tint = palette.digitKey, isDark = palette.dark, shape = shape, textColor = palette.digitText,
                modifier = key(), fontSize = signFont, label = "+/−",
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
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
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
