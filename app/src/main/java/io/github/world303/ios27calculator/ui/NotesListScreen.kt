package io.github.world303.ios27calculator.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.data.AppStore
import io.github.world303.ios27calculator.data.NoteData
import io.github.world303.ios27calculator.data.NoteLine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun NotesListScreen(
    store: AppStore,
    palette: CalcPalette,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val notes = store.notes.sortedByDescending { it.updated }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlasmioIconButton(onClick = onBack, size = 44.dp) {
                    SfIcon("chevron.left", stringResource(R.string.note_back), size = 22.dp, tint = palette.primaryText)
                }
            }
            Text(
                text = stringResource(R.string.notes_title),
                color = palette.primaryText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 22.dp, top = 4.dp, bottom = 10.dp),
            )
            if (notes.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SfIcon("square.and.pencil", null, size = 46.dp, tint = palette.secondaryText)
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.notes_empty), color = palette.primaryText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.math_notes_welcome_body),
                        color = palette.secondaryText,
                        fontSize = 15.sp,
                    )
                    Spacer(Modifier.height(90.dp))
                }
            } else {
                // Notes-app list: plain rows with hairline separators, swipe left to delete.
                LazyColumn(Modifier.fillMaxSize()) {
                    items(notes, key = { it.id }) { note ->
                        Column(Modifier.animateItem()) {
                            SwipeableNoteRow(
                                note = note,
                                palette = palette,
                                onClick = { onOpenNote(note.id) },
                                onDelete = { store.deleteNote(note.id) },
                            )
                            HorizontalDivider(
                                Modifier.padding(start = 20.dp),
                                color = palette.primaryText.copy(alpha = 0.08f),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(120.dp)) }
                }
            }
        }

        // Floating compose button (new note)
        GlasmioIconButton(
            onClick = {
                val id = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                store.upsertNote(
                    NoteData(
                        id = id,
                        title = "",
                        created = now,
                        updated = now,
                        lines = listOf(NoteLine(id = UUID.randomUUID().toString(), text = "")),
                    )
                )
                onOpenNote(id)
            },
            modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 22.dp, bottom = 22.dp),
            size = 52.dp,
        ) {
            SfIcon("square.and.pencil", stringResource(R.string.notes_new), size = 24.dp, tint = palette.primaryText)
        }
    }
}

@Composable
private fun SwipeableNoteRow(
    note: NoteData,
    palette: CalcPalette,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    val revealPx = with(LocalDensity.current) { 76.dp.toPx() }
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier.matchParentSize().background(
                if (offsetX.value < -1f) Color(0xFFFF453A) else Color.Transparent
            ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                Modifier.width(76.dp).fillMaxHeight().pointerInput(note.id) {
                    detectTapGestures(onTap = { onDelete() })
                },
                contentAlignment = Alignment.Center,
            ) {
                SfIcon("trash", stringResource(R.string.history_delete), size = 22.dp, tint = Color.White)
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(palette.background)
                .pointerInput(note.id) {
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
                        onDragCancel = { scope.launch { offsetX.animateTo(0f, tween(160)) } },
                    )
                }
                .pointerInput(note.id) {
                    detectTapGestures(onTap = {
                        if (offsetX.value < -1f) scope.launch { offsetX.animateTo(0f, tween(160)) } else onClick()
                    })
                }
                .padding(horizontal = 20.dp, vertical = 10.dp),
        ) {
            NoteRowContent(note, palette)
        }
    }
}

@Composable
private fun NoteRowContent(note: NoteData, palette: CalcPalette) {
    val title = note.title.ifBlank { note.lines.firstOrNull { it.text.isNotBlank() }?.text?.take(40) ?: stringResource(R.string.notes_new) }
    val snippet = note.lines.mapNotNull { line ->
        when {
            line.graph != null -> null
            line.text.isNotBlank() -> line.text.trim()
            else -> null
        }
    }.joinToString(" ").take(140)
    val titleSize = 17.sp
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = titleSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (snippet.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = snippet,
                    color = palette.secondaryText,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = remember(note.updated) { noteDateLabel(note.updated) },
            color = palette.secondaryText,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

private fun noteDateLabel(time: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = time }
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val sameDay = sameYear && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val yesterday = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -1)
    }
    val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameDay -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(time))
        isYesterday -> if (Locale.getDefault().language == "zh") "昨天" else "Yesterday"
        sameYear -> SimpleDateFormat("M月d日", Locale.getDefault()).format(Date(time)).let {
            if (Locale.getDefault().language == "zh") it
            else SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(time))
        }
        else -> SimpleDateFormat("yyyy/M/d", Locale.getDefault()).format(Date(time))
    }
}
