package io.github.world303.ios27calculator.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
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
    Currency.revision.let { /* observe rate updates */ }

    BoxWithConstraints(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        val landscape = maxWidth > maxHeight * 1.05f
        val dense = maxHeight < 300.dp
        Column(Modifier.fillMaxSize()) {
            CalculatorTopBar(
                state = state,
                palette = palette,
                compact = landscape || dense,
                onOpenHistory = onOpenHistory,
                onOpenNotes = onOpenNotes,
            )
            if (landscape) {
                LandscapeContent(state, palette, onPickFrom = { pickerFrom = true }, onPickTo = { pickerTo = true })
            } else {
                PortraitContent(state, palette, onPickFrom = { pickerFrom = true }, onPickTo = { pickerTo = true })
            }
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
private fun CalculatorTopBar(
    state: CalculatorState,
    palette: CalcPalette,
    compact: Boolean,
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    var modeMenu by remember { mutableStateOf(false) }
    val button = if (compact) 38.dp else 44.dp
    val icon = if (compact) 19.dp else 22.dp
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 2.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconCircle(onClick = onOpenHistory, size = button) {
            SfIcon("clock", stringResource(R.string.history_title), size = icon, tint = palette.primaryText)
        }
        Spacer(Modifier.weight(1f))
        GlasmioMenu(
            expanded = modeMenu,
            onExpandedChange = { modeMenu = it },
            itemCount = 4,
            reserveCheckmarkSpace = true,
            expandFromAnchor = Alignment.End,
            anchor = { open ->
                GlassIconCircle(onClick = open, size = button) {
                    CalculatorGlyph(Modifier.size(if (compact) 20.dp else 23.dp), tint = palette.primaryText)
                }
            },
        ) { backdrop, close ->
            GlasmioMenuItem(
                title = stringResource(R.string.mode_basic),
                onClick = { state.selectMode(CalcMode.Basic); close() },
                checked = state.mode == CalcMode.Basic,
                backdrop = backdrop,
            )
            GlasmioMenuItem(
                title = stringResource(R.string.mode_scientific),
                onClick = { state.selectMode(CalcMode.Scientific); close() },
                checked = state.mode == CalcMode.Scientific,
                backdrop = backdrop,
            )
            GlasmioMenuItem(
                title = stringResource(R.string.mode_convert),
                onClick = { state.selectMode(CalcMode.Convert); close() },
                checked = state.mode == CalcMode.Convert,
                backdrop = backdrop,
            )
            GlasmioMenuItem(
                title = stringResource(R.string.mode_math_notes),
                onClick = { close(); onOpenNotes() },
                checked = false,
                backdrop = backdrop,
            )
        }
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
                Box(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) { NumberDisplay(state, palette, base = 72f) }
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(4.4f).padding(bottom = 10.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    val gap = 7.dp
                    val keyW = (maxWidth - 28.dp - gap * 3) / 4
                    val keyH = (maxHeight - gap * 4 - 8.dp) / 5
                    val key = minOf(keyW, keyH)
                    BasicGridSized(
                        state, palette, keyWidth = key, keyHeight = key, gap = gap,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
            CalcMode.Scientific -> {
                Box(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp),
                    contentAlignment = Alignment.BottomEnd,
                ) { NumberDisplay(state, palette, base = 58f) }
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
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
) {
    when (state.mode) {
        CalcMode.Basic -> LandscapeBasic(state, palette)
        CalcMode.Scientific -> LandscapeWide(state, palette, convert = false, onPickFrom, onPickTo)
        CalcMode.Convert -> LandscapeWide(state, palette, convert = true, onPickFrom, onPickTo)
    }
}

/**
 * Landscape basic: the display sits on the left, the 4-column keypad on the right.
 * Mirrors iPhone's landscape habit of using the horizontal space instead of stacking.
 */
@Composable
private fun LandscapeBasic(state: CalculatorState, palette: CalcPalette) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        val gap = 7.dp
        val kh0 = (maxHeight - gap * 4 - 8.dp) / 5
        val keyW = minOf(kh0 * 1.5f, (maxWidth * 0.56f - gap * 3) / 4)
        val keyH = minOf(kh0, keyW / 1.25f)
        val blockW = keyW * 4 + gap * 3
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).fillMaxHeight().padding(end = 10.dp, bottom = 8.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                NumberDisplay(state, palette, base = 60f)
            }
            BasicGridSized(
                state, palette, keyWidth = keyW, keyHeight = keyH, gap = gap,
                modifier = Modifier.width(blockW),
            )
        }
    }
}

/**
 * Landscape scientific/convert: the classic iPhone landscape 10-column grid —
 * 6 columns of scientific keys, then the 4-column basic keypad on the right.
 */
@Composable
private fun LandscapeWide(
    state: CalculatorState,
    palette: CalcPalette,
    convert: Boolean,
    onPickFrom: () -> Unit,
    onPickTo: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        if (convert) {
            Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.Center) {
                ConvertDisplay(state, palette, onPickFrom, onPickTo, compact = true)
            }
        } else {
            Box(Modifier.fillMaxWidth().height(52.dp), contentAlignment = Alignment.CenterEnd) {
                NumberDisplay(state, palette, base = 44f)
            }
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).padding(bottom = 4.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val gap = 5.dp
            val hCap = (maxHeight - gap * 4) / 5
            val hW = (maxWidth - gap * 5 - 14.dp - gap * 3) / 12.2f
            val key = minOf(hCap, hW)
            val pillW = key * 1.55f
            Row(horizontalArrangement = Arrangement.Center) {
                SciGridSized(state, palette, keySize = key, gap = gap)
                Spacer(Modifier.width(14.dp))
                BasicGridSized(state, palette, keyWidth = pillW, keyHeight = key, gap = gap)
            }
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
    val from = state.currentValue()?.number ?: 0.0
    val converted = state.convertResult()?.number
    val fromText = if (from == 0.0) "0" else Fmt.formatPlain(from, 6, true)
    val toText = converted?.let { Fmt.formatConvert(it) } ?: "—"
    // Long values shrink a little so both rows always fit the width.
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
            Row(
                (if (rowHeight != null) Modifier.fillMaxWidth().height(rowHeight) else Modifier.fillMaxWidth())
                    .clickable { onPickFrom() }.padding(vertical = vPad),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = fromText,
                    color = palette.primaryText,
                    fontSize = valueSize,
                    lineHeight = (valueSize.value * 1.08f).sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum", platformStyle = PlatformTextStyle(includeFontPadding = false)),
                )
                Spacer(Modifier.width(8.dp))
                Text(state.convertFrom.unit.id, color = palette.primaryText, fontSize = unitSize, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(2.dp))
                SfIcon("chevron.up.chevron.down", null, size = chevron, tint = palette.primaryText)
            }
            HorizontalDivider(color = palette.primaryText.copy(alpha = 0.16f))
            Row(
                (if (rowHeight != null) Modifier.fillMaxWidth().height(rowHeight) else Modifier.fillMaxWidth())
                    .clickable { onPickTo() }.padding(vertical = vPad),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = toText,
                    color = palette.secondaryText,
                    fontSize = valueSize,
                    lineHeight = (valueSize.value * 1.08f).sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum", platformStyle = PlatformTextStyle(includeFontPadding = false)),
                )
                Spacer(Modifier.width(8.dp))
                Text(state.convertTo.unit.id, color = palette.secondaryText, fontSize = unitSize, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(2.dp))
                SfIcon("chevron.up.chevron.down", null, size = chevron, tint = palette.secondaryText)
            }
        }
    }
}
