package io.github.world303.ios27calculator.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.data.AppStore
import io.github.world303.ios27calculator.data.HistoryEntry

@Composable
fun HistorySheet(
    state: CalculatorState,
    store: AppStore,
    onDismiss: () -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    var copyTarget by remember { mutableStateOf<HistoryEntry?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    val sheetPadding = LocalGlasmioSheetContentPadding.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val entries = remember(store.history.toList(), state.mode) {
        val list = store.history.toList()
        if (state.mode == CalcMode.Convert) list else list.filter { it.mode == state.mode.ordinal }
    }

    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.history_title),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = sheetPadding.calculateTopPadding()).weight(1f)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(92.dp)) {
                    if (entries.isNotEmpty()) {
                        Text(
                            text = stringResource(if (editing) R.string.history_done else R.string.history_edit),
                            color = Color(0xFFFF9F0A),
                            fontSize = 16.sp,
                            modifier = Modifier.clickable { editing = !editing }.padding(6.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.history_title),
                    color = LocalContentColor.current,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.width(92.dp), contentAlignment = Alignment.CenterEnd) {
                    if (editing) {
                        Text(
                            text = stringResource(R.string.history_clear_all),
                            color = Color(0xFFFF453A),
                            fontSize = 16.sp,
                            modifier = Modifier.clickable { confirmClear = true }.padding(6.dp),
                        )
                    }
                }
            }
            if (entries.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.history_empty),
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 17.sp,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = sheetPadding.calculateBottomPadding() + 16.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .pointerInput(entry.id, editing) {
                                    detectTapGestures(
                                        onTap = {
                                            if (editing) store.deleteHistory(entry.id) else {
                                                state.loadHistoryEntry(entry)
                                                onDismiss()
                                            }
                                        },
                                        onLongPress = {
                                            if (!editing) copyTarget = entry
                                        },
                                    )
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (editing) {
                                    Box(
                                        Modifier
                                            .size(22.dp)
                                            .clickable { store.deleteHistory(entry.id) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SfIcon("minus.circle.fill", null, size = 20.dp, tint = Color(0xFFFF453A))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = entry.expr,
                                        color = Color.White.copy(alpha = 0.55f),
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.End,
                                    )
                                    Text(
                                        text = entry.result,
                                        color = Color.White,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Light,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.End,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(
                            Modifier.padding(start = 20.dp),
                            color = Color.White.copy(alpha = 0.08f),
                        )
                    }
                }
            }
        }
    }

    copyTarget?.let { entry ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { copyTarget = null },
            title = entry.expr,
            message = entry.result,
            buttons = listOf(
                GlasmioAlertButtonSpec(stringResource(R.string.history_copy_expression), {
                    clipboard.setText(AnnotatedString(entry.expr))
                    Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                    copyTarget = null
                }),
                GlasmioAlertButtonSpec(stringResource(R.string.history_copy_result), {
                    clipboard.setText(AnnotatedString(entry.result.replace(",", "")))
                    Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                    copyTarget = null
                }),
                GlasmioAlertButtonSpec(stringResource(R.string.cancel), { copyTarget = null }, GlasmioAlertButtonRole.Cancel),
            ),
        )
    }

    if (confirmClear) {
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { confirmClear = false },
            title = stringResource(R.string.history_clear_confirm),
            buttons = listOf(
                GlasmioAlertButtonSpec(stringResource(R.string.cancel), { confirmClear = false }, GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(stringResource(R.string.history_clear_all), {
                    store.clearHistory()
                    confirmClear = false
                    editing = false
                }),
            ),
        )
    }
}
