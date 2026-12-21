package io.github.world303.ios27calculator.ui

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun HistorySheet(
    state: CalculatorState,
    store: AppStore,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    var editing by remember { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }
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
        visible = visible,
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
                            modifier = Modifier.clickable {
                                editing = !editing
                                selected.clear()
                            }.padding(6.dp),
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
                    Modifier.fillMaxSize().weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(entries, key = { it.id }) { entry ->
                        val isSel = selected.contains(entry.id)
                        Column(Modifier.animateItem()) {
                        HistoryRow(
                            entry = entry,
                            editing = editing,
                            selected = isSel,
                            onTap = {
                                if (editing) {
                                    if (isSel) selected.remove(entry.id) else selected.add(entry.id)
                                } else {
                                    state.loadHistoryEntry(entry)
                                    onDismiss()
                                }
                            },
                            onLongPress = { if (!editing) copyTarget = entry },
                            onDelete = { store.deleteHistory(entry.id) },
                        )
                        HorizontalDivider(
                            Modifier.padding(start = 20.dp),
                            color = Color.White.copy(alpha = 0.08f),
                        )
                        }
                    }
                }
                if (editing) {
                    // iOS: Edit -> tap calculations -> Delete.
                    Box(
                        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = sheetPadding.calculateBottomPadding() + 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.history_delete),
                            color = if (selected.isEmpty()) Color.White.copy(alpha = 0.3f) else Color(0xFFFF453A),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                .clickable(enabled = selected.isNotEmpty()) {
                                    selected.toList().forEach { store.deleteHistory(it) }
                                    selected.clear()
                                    editing = false
                                }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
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
                    selected.clear()
                }),
            ),
        )
    }
}

/**
 * One history listing. Normal mode: swipe left to reveal Delete, tap to reload, long-press
 * for Copy. Edit mode: a selection circle + tap to (de)select (iOS behavior).
 */
@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    editing: Boolean,
    selected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val revealPx = with(LocalDensity.current) { 76.dp.toPx() }
    // Entering Edit mode closes any revealed Delete button so the selection circle is visible.
    LaunchedEffect(editing) {
        if (editing) offsetX.snapTo(0f)
    }
    Box(Modifier.fillMaxWidth()) {
        if (!editing) {
            Box(
                Modifier.matchParentSize().background(
                    if (offsetX.value < -1f) Color(0xFFFF453A) else Color.Transparent
                ),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Box(
                    Modifier.width(76.dp).fillMaxHeight().clickable { onDelete() },
                    contentAlignment = Alignment.Center,
                ) {
                    SfIcon("trash", stringResource(R.string.history_delete), size = 22.dp, tint = Color.White)
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(Color(0xFF131314))
                .pointerInput(entry.id, editing) {
                    if (!editing) {
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                scope.launch {
                                    offsetX.snapTo((offsetX.value + dragAmount).coerceIn(-revealPx, 0f))
                                }
                            },
                            onDragEnd = {
                                scope.launch {
                                    val target = if (offsetX.value < -revealPx * 0.5f) -revealPx else 0f
                                    offsetX.animateTo(target, tween(160))
                                }
                            },
                            onDragCancel = {
                                scope.launch { offsetX.animateTo(0f, tween(160)) }
                            },
                        )
                    } else {
                        detectTapGestures(
                            onTap = { onTap() },
                            onLongPress = { onLongPress() },
                        )
                    }
                }
                .pointerInput(entry.id, editing) {
                    if (!editing) {
                        detectTapGestures(
                            onTap = {
                                if (offsetX.value < -1f) scope.launch { offsetX.animateTo(0f, tween(160)) }
                                else onTap()
                            },
                            onLongPress = { onLongPress() },
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editing) {
                    SelectionCircle(selected)
                    Spacer(Modifier.width(10.dp))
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
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionCircle(selected: Boolean) {
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) Color(0xFFFF9F0A) else Color.Transparent)
            .border(1.5.dp, if (selected) Color(0xFFFF9F0A) else Color.White.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            SfIcon("checkmark", null, size = 14.dp, tint = Color.Black)
        }
    }
}
