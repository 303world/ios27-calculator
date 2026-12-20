package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.data.AppStore
import io.github.world303.ios27calculator.data.NoteData
import io.github.world303.ios27calculator.data.NoteLine
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@Composable
fun NotesListScreen(
    store: AppStore,
    palette: CalcPalette,
    onBack: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    var deleteTarget by remember { mutableStateOf<NoteData?>(null) }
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
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(note, palette, onClick = { onOpenNote(note.id) }, onLongClick = { deleteTarget = note })
                    }
                }
            }
        }

        // Floating compose button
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

    deleteTarget?.let { note ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteTarget = null },
            title = stringResource(R.string.note_delete_confirm),
            message = note.title.ifBlank { note.lines.joinToString(" ") { it.text }.take(80) },
            buttons = listOf(
                GlasmioAlertButtonSpec(stringResource(R.string.cancel), { deleteTarget = null }, GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(stringResource(R.string.delete), {
                    store.deleteNote(note.id)
                    deleteTarget = null
                }, GlasmioAlertButtonRole.Destructive),
            ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(
    note: NoteData,
    palette: CalcPalette,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val title = note.title.ifBlank { note.lines.firstOrNull { it.text.isNotBlank() }?.text?.take(40) ?: stringResource(R.string.notes_new) }
    val snippet = note.lines.mapNotNull { line ->
        when {
            line.kind == 1 -> "[Photo]"
            line.graph != null -> "[Graph]"
            line.text.isNotBlank() -> line.text.trim()
            else -> null
        }
    }.joinToString("  ·  ").take(120)
    val date = remember(note.updated) {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(note.updated))
    }
    val bg = if (palette.dark) Color(0xFF1C1C1E) else Color.White
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(bg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Text(
            text = title,
            color = palette.primaryText,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (snippet.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = snippet,
                color = palette.secondaryText,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SfIcon("chart.xyaxis.line", null, size = 12.dp, tint = palette.secondaryText)
            Spacer(Modifier.width(4.dp))
            Text(text = date, color = palette.secondaryText, fontSize = 12.sp)
        }
    }
}
