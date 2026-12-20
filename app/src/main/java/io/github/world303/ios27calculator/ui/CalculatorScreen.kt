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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.min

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
        val landscape = maxWidth > maxHeight
        Column(Modifier.fillMaxSize()) {
            CalculatorTopBar(
                state = state,
                palette = palette,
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
    onOpenHistory: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    var modeMenu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconCircle(onClick = onOpenHistory) {
            SfIcon("clock", stringResource(R.string.history_title), size = 22.dp, tint = palette.primaryText)
        }
        Spacer(Modifier.weight(1f))
        GlasmioMenu(
            expanded = modeMenu,
            onExpandedChange = { modeMenu = it },
            itemCount = 4,
            reserveCheckmarkSpace = true,
            expandFromAnchor = Alignment.End,
            anchor = { open ->
                GlassIconCircle(onClick = open) {
                    CalculatorGlyph(Modifier.size(23.dp), tint = palette.primaryText)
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
                BasicKeypad(
                    state, palette,
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 10.dp),
                )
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
                Box(
                    Modifier.fillMaxWidth().weight(1f).padding(top = 6.dp),
                    contentAlignment = Alignment.Center,
                ) { ConvertDisplay(state, palette, onPickFrom, onPickTo) }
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
        CalcMode.Basic -> {
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomEnd) {
                    NumberDisplay(state, palette, base = 48f)
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(3.2f), contentAlignment = Alignment.BottomCenter) {
                    val gap = 6.dp
                    val key = minOf((maxWidth - gap * 3) / 4, (maxHeight - gap * 4) / 5)
                    BasicKeypad(
                        state, palette,
                        Modifier.width(key * 4f + gap * 3).padding(bottom = 4.dp),
                        gap = gap,
                    )
                }
            }
        }
        CalcMode.Scientific, CalcMode.Convert -> {
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                if (state.mode == CalcMode.Convert) {
                    Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                        ConvertDisplay(state, palette, onPickFrom, onPickTo)
                    }
                } else {
                    Box(Modifier.fillMaxWidth().height(66.dp), contentAlignment = Alignment.BottomEnd) {
                        NumberDisplay(state, palette, base = 40f)
                    }
                }
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    BoxWithConstraints(Modifier.weight(1.35f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        val gap = 5.dp
                        val key = minOf((maxWidth - 16.dp - gap * 5) / 6, (maxHeight - gap * 4) / 5)
                        SciGridSized(state, palette, key, gap, Modifier.padding(bottom = 6.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.BottomCenter) {
                        val gap = 6.dp
                        val kw = (maxWidth - gap * 3) / 4
                        val kh = minOf(kw / 1.55f, (maxHeight - gap * 4) / 5)
                        BasicGridSized(state, palette, kw, kh, gap, Modifier.padding(bottom = 6.dp))
                    }
                }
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
                fontSize = (base * 0.34f).coerceIn(16f, 24f).sp,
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
            style = TextStyle(fontFeatureSettings = "tnum"),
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
) {
    val haptics = LocalHapticFeedback.current
    val from = state.currentValue()?.number ?: 0.0
    val converted = state.convertResult()?.number
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                state.swapConvertUnits()
            },
            contentAlignment = Alignment.Center,
        ) {
            SfIcon("arrow.up.arrow.down", "Swap units", size = 22.dp, tint = palette.accent)
        }
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth().clickable { onPickFrom() }.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = Fmt.formatPlain(from, 10, true),
                    color = palette.primaryText,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                Spacer(Modifier.width(8.dp))
                Text(state.convertFrom.unit.id, color = palette.primaryText, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(2.dp))
                SfIcon("chevron.up.chevron.down", null, size = 11.dp, tint = palette.primaryText)
            }
            HorizontalDivider(color = palette.primaryText.copy(alpha = 0.16f))
            Row(
                Modifier.fillMaxWidth().clickable { onPickTo() }.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (converted != null) Fmt.formatPlain(converted, 10, true) else "—",
                    color = palette.secondaryText,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
                Spacer(Modifier.width(8.dp))
                Text(state.convertTo.unit.id, color = palette.secondaryText, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(2.dp))
                SfIcon("chevron.up.chevron.down", null, size = 11.dp, tint = palette.secondaryText)
            }
        }
    }
}
