package io.github.world303.ios27calculator.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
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
    var query by remember { mutableStateOf("") }
    val notes = store.notes.sortedByDescending { it.updated }
    val filtered = remember(store.notes, query) {
        val all = store.notes.sortedByDescending { it.updated }
        if (query.isBlank()) all else all.filter { n ->
            n.title.contains(query, true) || n.lines.any { it.text.contains(query, true) }
        }
    }
    val sections = remember(filtered) { groupNotesByDay(filtered) }
    fun newNote() {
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
    }

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            // iOS 26 Math Notes list: top-right glass calculator button, big title, count.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                GlasmioIconButton(onClick = onBack, size = 44.dp) {
                    CalculatorGlyph(Modifier.size(22.dp), tint = palette.primaryText)
                }
            }
            Text(
                text = stringResource(R.string.notes_title),
                color = palette.primaryText,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, top = 2.dp),
            )
            Text(
                text = stringResource(R.string.notes_count, notes.size),
                color = palette.secondaryText,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 20.dp, top = 2.dp, bottom = 4.dp),
            )
            if (notes.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().padding(bottom = 140.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SfIcon("square.and.pencil", null, size = 40.dp, tint = palette.secondaryText)
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.notes_empty), color = palette.primaryText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    sections.forEach { (labelRes, group) ->
                        item(key = "h$labelRes") {
                            Text(
                                text = stringResource(labelRes),
                                color = palette.secondaryText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp),
                            )
                        }
                        items(group, key = { it.id }) { note ->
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
                    }
                    item { Spacer(Modifier.height(120.dp)) }
                }
            }
        }

        // Bottom: search capsule + round new-note button (iOS 26).
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (palette.dark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SfIcon("magnifyingglass", null, size = 18.dp, tint = palette.secondaryText)
                    Spacer(Modifier.width(6.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(fontFamily = CalcFontFamily, color = palette.primaryText, fontSize = 17.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (query.isEmpty()) {
                                    Text(stringResource(R.string.notes_search), color = palette.secondaryText, fontSize = 17.sp)
                                }
                                inner()
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            GlasmioIconButton(onClick = { newNote() }, size = 50.dp) {
                SfIcon("square.and.pencil", stringResource(R.string.notes_new), size = 22.dp, tint = palette.primaryText)
            }
        }
    }
}

/** 今天 / 昨天 / 过去 7 天 / 更早 */
private fun groupNotesByDay(notes: List<NoteData>): List<Pair<Int, List<NoteData>>> {
    fun startOfDay(time: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = time
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }
    val today0 = startOfDay(System.currentTimeMillis())
    val yesterday0 = Calendar.getInstance().apply {
        timeInMillis = today0
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis
    val week0 = Calendar.getInstance().apply {
        timeInMillis = today0
        add(Calendar.DAY_OF_YEAR, -7)
    }.timeInMillis
    val today = ArrayList<NoteData>()
    val yesterday = ArrayList<NoteData>()
    val week = ArrayList<NoteData>()
    val older = ArrayList<NoteData>()
    for (n in notes) {
        val s = startOfDay(n.updated)
        when {
            s >= today0 -> today.add(n)
            s >= yesterday0 -> yesterday.add(n)
            s >= week0 -> week.add(n)
            else -> older.add(n)
        }
    }
    return listOf(
        R.string.notes_group_today to today,
        R.string.notes_group_yesterday to yesterday,
        R.string.notes_group_week to week,
        R.string.notes_group_older to older,
    ).filter { it.second.isNotEmpty() }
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
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
        ) {
            NoteRowContent(note, palette)
        }
    }
}

@Composable
private fun NoteRowContent(note: NoteData, palette: CalcPalette) {
    val title = note.title.ifBlank {
        note.lines.firstOrNull { it.text.isNotBlank() }?.text?.take(40) ?: stringResource(R.string.notes_new)
    }
    val time = remember(note.updated) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(note.updated)) }
    val kind = stringResource(if (note.strokes.isNotEmpty()) R.string.note_kind_handwritten else R.string.note_kind_typed)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.primaryText,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$time $kind",
                color = palette.secondaryText,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(10.dp))
        NoteThumbnail(note, palette)
    }
}

/** Rounded mini preview: handwriting strokes when present, otherwise faint text lines. */
@Composable
private fun NoteThumbnail(note: NoteData, palette: CalcPalette) {
    val bg = if (palette.dark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    Box(Modifier.size(width = 46.dp, height = 60.dp).clip(RoundedCornerShape(8.dp)).background(bg)) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            if (note.strokes.isNotEmpty()) {
                var minX = Float.MAX_VALUE
                var minY = Float.MAX_VALUE
                var maxX = -Float.MAX_VALUE
                var maxY = -Float.MAX_VALUE
                note.strokes.forEach { s ->
                    var i = 0
                    while (i + 1 < s.pts.size) {
                        minX = minOf(minX, s.pts[i])
                        maxX = maxOf(maxX, s.pts[i])
                        minY = minOf(minY, s.pts[i + 1])
                        maxY = maxOf(maxY, s.pts[i + 1])
                        i += 2
                    }
                }
                if (maxX > minX && maxY > minY) {
                    val w = maxX - minX
                    val h = maxY - minY
                    val scale = minOf(size.width / w, size.height / h)
                    val offX = (size.width - w * scale) / 2f
                    val offY = (size.height - h * scale) / 2f
                    note.strokes.forEach { s ->
                        if (s.pts.size >= 4) {
                            val path = Path()
                            path.moveTo((s.pts[0] - minX) * scale + offX, (s.pts[1] - minY) * scale + offY)
                            var i = 2
                            while (i + 1 < s.pts.size) {
                                path.lineTo((s.pts[i] - minX) * scale + offX, (s.pts[i + 1] - minY) * scale + offY)
                                i += 2
                            }
                            drawPath(
                                path,
                                palette.primaryText.copy(alpha = 0.85f),
                                style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }
                }
            } else {
                var y = 3.dp.toPx()
                note.lines.filter { it.text.isNotBlank() }.take(4).forEach { line ->
                    val frac = line.text.length.coerceIn(4, 16) / 16f
                    drawLine(
                        palette.primaryText.copy(alpha = 0.7f),
                        Offset(0f, y),
                        Offset(size.width * frac, y),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    y += 9.dp.toPx()
                }
            }
        }
    }
}
