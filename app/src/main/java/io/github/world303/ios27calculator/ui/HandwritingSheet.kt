package io.github.world303.ios27calculator.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.notes.Handwriting

@Composable
fun HandwritingSheet(
    palette: CalcPalette,
    onDismiss: () -> Unit,
    onText: (String) -> Unit,
    visible: Boolean = true,
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val density = LocalDensity.current.density
    val sheetPadding = LocalGlasmioSheetContentPadding.current
    val context = LocalContext.current
    val ink = if (palette.dark) Color.White else Color.Black
    val canvasBg = if (palette.dark) Color(0xFF0A0A0B) else Color.White

    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.note_handwriting),
        fitContent = true,
        visible = visible,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cancel),
                    color = palette.secondaryText,
                    fontSize = 16.sp,
                    modifier = Modifier.clickable { onDismiss() }.padding(6.dp),
                )
                Text(
                    text = stringResource(R.string.note_handwriting),
                    color = palette.primaryText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(52.dp))
            }
            Text(
                text = stringResource(R.string.math_notes_welcome_body),
                color = palette.secondaryText,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(canvasBg)
                    .pointerInput(busy) {
                        if (busy) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            current = listOf(down.position)
                            drag(down.id) { change ->
                                current = current + change.position
                                change.consume()
                            }
                            if (current.isNotEmpty()) {
                                strokes.add(current)
                                current = emptyList()
                            }
                        }
                    },
            ) {
                Canvas(Modifier.fillMaxWidth().height(250.dp)) {
                    val all = ArrayList<List<Offset>>()
                    all.addAll(strokes)
                    if (current.isNotEmpty()) all.add(current)
                    val widthPx = 3.dp.toPx()
                    for (stroke in all) {
                        if (stroke.size == 1) {
                            drawCircle(ink, radius = widthPx / 2f, center = stroke[0])
                        }
                        for (i in 1 until stroke.size) {
                            drawLine(
                                color = ink,
                                start = stroke[i - 1],
                                end = stroke[i],
                                strokeWidth = widthPx,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                if (strokes.isEmpty() && current.isEmpty()) {
                    Text(
                        text = "3 + 4 × 2 =",
                        color = ink.copy(alpha = 0.2f),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            message?.let {
                Text(
                    text = it,
                    color = Color(0xFFFF9F0A),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlasmioButton(
                    onClick = {
                        strokes.clear()
                        current = emptyList()
                        message = null
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.handwriting_clear)) }
                GlasmioButton(
                    onClick = {
                        if (busy || strokes.isEmpty()) return@GlasmioButton
                        busy = true
                        message = null
                        val snapshot = strokes.map { s -> s.map { it.x to it.y } }
                        Handwriting.recognize(snapshot, density) { text, error ->
                            busy = false
                            if (text != null) {
                                onText(text)
                            } else {
                                message = context.getString(R.string.handwriting_no_google) +
                                    (error?.let { " ($it)" } ?: "")
                            }
                        }
                    },
                    modifier = Modifier.weight(1.4f),
                ) {
                    Text(if (busy) stringResource(R.string.note_recognize) + "…" else stringResource(R.string.note_recognize))
                }
            }
        }
    }
}
