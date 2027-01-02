package io.github.world303.ios27calculator.ui

import android.content.Intent
import android.widget.Toast
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioMenu
import io.github.neoruaa.glasmio.ui.GlasmioMenuItem
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.Fmt
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.calc.EvalValue
import io.github.world303.ios27calculator.data.AppStore
import kotlinx.coroutines.delay
import io.github.world303.ios27calculator.data.InkStroke
import io.github.world303.ios27calculator.data.GraphSpec
import io.github.world303.ios27calculator.data.NoteData
import io.github.world303.ios27calculator.data.NoteLine
import io.github.world303.ios27calculator.notes.Handwriting
import io.github.world303.ios27calculator.notes.LineEval
import io.github.world303.ios27calculator.notes.NotesEngine
import java.util.UUID

private class MathLineTransform(
    private val suffix: String?,
    private val suffixColor: Color,
    private val variables: Set<String>,
    private val variableColor: Color,
    private val baseColor: Color,
    private val compact: Boolean,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val builder = AnnotatedString.Builder()
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c.isLetter()) {
                var j = i + 1
                while (j < raw.length && (raw[j].isLetterOrDigit() || raw[j] == '_')) j++
                val word = raw.substring(i, j)
                val color = if (variables.contains(word)) variableColor else baseColor
                builder.pushStyle(SpanStyle(color = color))
                builder.append(word)
                builder.pop()
                i = j
            } else {
                builder.pushStyle(SpanStyle(color = baseColor))
                builder.append(c)
                builder.pop()
                i++
            }
        }
        if (suffix != null) {
            builder.pushStyle(SpanStyle(color = suffixColor))
            if (!compact) builder.append(" ")
            builder.append(suffix)
            builder.pop()
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = offset.coerceIn(0, raw.length)
            // Offsets inside the appended result collapse to the end of the editable text.
            override fun transformedToOriginal(offset: Int): Int = offset.coerceIn(0, raw.length)
        }
        return TransformedText(builder.toAnnotatedString(), mapping)
    }
}

@Composable
fun NoteEditorScreen(
    noteId: String,
    store: AppStore,
    palette: CalcPalette,
    onBack: () -> Unit,
    onOpenCalculator: (CalcMode?) -> Unit = {},
    onNewNote: (String) -> Unit = {},
) {
    val stored = store.notes.firstOrNull { it.id == noteId }
    if (stored == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    var working by remember(noteId) { mutableStateOf(stored) }
    val undoStack = remember(noteId) { mutableStateListOf<NoteData>() }
    val redoStack = remember(noteId) { mutableStateListOf<NoteData>() }
    var activeLineId by remember(noteId) { mutableStateOf<String?>(null) }
    var selectedGraphId by remember(noteId) { mutableStateOf<String?>(null) }
    var handwriting by remember(noteId) { mutableStateOf(false) }
    var inkColor by remember { mutableStateOf(Color.White) }
    var inkWidthDp by remember { mutableStateOf(3.2f) }
    var brushBarOpen by remember { mutableStateOf(false) }
    var inkRecognized by remember(noteId) { mutableStateOf<String?>(null) }
    var inkResult by remember(noteId) { mutableStateOf<String?>(null) }
    var inkShow by remember(noteId) { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var errorDetail by remember { mutableStateOf<String?>(null) }
    var moreMenu by remember { mutableStateOf(false) }
    var modeMenu by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val bottomInset = with(density) { maxOf(imeBottomPx, navBottomPx).toDp() }
    val scroll = rememberScrollState()
    val resultMode = store.settings.resultMode
    val currencyRevision = Currency.revision
    val analysis = remember(working.lines, currencyRevision) { NotesEngine.analyze(working) }
    var undoCoalesceKey by remember { mutableStateOf<Pair<String, Long>?>(null) }

    // Handwriting recognition: after the finger lifts and a short pause, transcribe all
    // strokes with ML Kit Digital Ink and evaluate a trailing "=" like Apple Math Notes.
    LaunchedEffect(working.strokes) {
        val strokes = working.strokes
        inkShow = false
        if (strokes.isEmpty()) {
            inkRecognized = null
            inkResult = null
            return@LaunchedEffect
        }
        delay(650)
        val snapshot = strokes.map { st ->
            val pts = ArrayList<Pair<Float, Float>>()
            var i = 0
            while (i + 1 < st.pts.size) {
                pts.add(st.pts[i] to st.pts[i + 1])
                i += 2
            }
            pts
        }
        Handwriting.recognize(snapshot, density.density) { candidates, _ ->
            if (candidates != null && candidates.isNotEmpty()) {
                var chosen = candidates.first()
                var res: String? = null
                for (c in candidates) {
                    val r = inkResultFor(c)
                    if (r != null) {
                        chosen = c
                        res = r
                        break
                    }
                }
                inkRecognized = chosen
                inkResult = res
            }
        }
    }

    fun apply(new: NoteData, coalesceKey: String? = null) {
        if (new == working) return
        val now = System.currentTimeMillis()
        val last = undoCoalesceKey
        if (coalesceKey != null && last != null && last.first == coalesceKey && now - last.second < 1500) {
            // Coalesce rapid typing into one undo step.
            undoCoalesceKey = coalesceKey to now
        } else {
            undoStack.add(working)
            if (undoStack.size > 120) undoStack.removeAt(0)
            redoStack.clear()
            undoCoalesceKey = coalesceKey?.let { it to now }
        }
        working = new.copy(updated = now)
        store.upsertNote(working)
    }

    fun updateLine(id: String, coalesce: Boolean = true, transform: (NoteLine) -> NoteLine) {
        val list = working.lines.map { if (it.id == id) transform(it) else it }
        apply(working.copy(lines = list), coalesceKey = if (coalesce) "line:$id" else null)
    }

    fun addLineAfter(afterId: String?, text: String = ""): String {
        val line = NoteLine(id = UUID.randomUUID().toString(), text = text)
        val list = working.lines.toMutableList()
        val idx = if (afterId != null) list.indexOfFirst { it.id == afterId } else -1
        if (idx >= 0) list.add(idx + 1, line) else list.add(line)
        apply(working.copy(lines = list), coalesceKey = null)
        return line.id
    }

    fun removeLine(id: String) {
        apply(working.copy(lines = working.lines.filterNot { it.id == id }), coalesceKey = null)
        if (activeLineId == id) activeLineId = null
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.add(working)
        working = prev
        store.upsertNote(prev)
        undoCoalesceKey = null
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.add(working)
        working = next
        store.upsertNote(next)
        undoCoalesceKey = null
    }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val path = store.importImage(uri)
            if (path != null) {
                val newLine = NoteLine(id = UUID.randomUUID().toString(), kind = 1, imagePath = path)
                apply(working.copy(lines = working.lines + newLine), coalesceKey = null)
            }
        }
    }

    fun shareNote() {
        val sb = StringBuilder()
        if (working.title.isNotBlank()) sb.append(working.title).append("\n\n")
        working.lines.forEach { line ->
            if (line.text.isNotBlank()) {
                sb.append(line.text)
                val ev = analysis.evals.getOrNull(working.lines.indexOf(line))
                if (ev?.resultText != null && ev.appended) sb.append(" = ").append(ev.resultText)
                sb.append('\n')
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, working.title.ifBlank { "Math Notes" })
            putExtra(Intent.EXTRA_TEXT, sb.toString().trim())
        }
        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
    }

    fun finishInk() {
        handwriting = false
        brushBarOpen = false
        val first = inkRecognized?.lineSequence()?.map { it.trim() }?.firstOrNull { it.isNotEmpty() }
        if (working.title.isBlank() && !first.isNullOrBlank()) {
            val title = if (inkResult != null) first.trimEnd('=', '＝') + "=" + inkResult else first
            apply(working.copy(title = title.take(40)), coalesceKey = null)
        }
    }

    // Guarantee the latest edit reaches disk if the screen is disposed abruptly.
    DisposableEffect(Unit) {
        onDispose { runCatching { store.upsertNote(working) } }
    }

    Box(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = bottomInset)
    ) {
        Column(Modifier.fillMaxSize()) {
            // ---------------- Top toolbar ----------------
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconCircle(onClick = onBack) {
                    SfIcon("chevron.left", stringResource(R.string.note_back), size = 22.dp, tint = palette.primaryText)
                }
                Spacer(Modifier.weight(1f))
                if (handwriting) {
                    if (working.strokes.isNotEmpty()) {
                        GlassIconCircle(onClick = {
                            apply(working.copy(strokes = working.strokes.dropLast(1)), coalesceKey = null)
                        }) {
                            SfIcon("arrow.uturn.backward", stringResource(R.string.note_undo), size = 20.dp, tint = palette.primaryText)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                } else {
                GlasmioMenu(
                    expanded = modeMenu,
                    onExpandedChange = { modeMenu = it },
                    itemCount = 3,
                    anchor = { open ->
                        GlassIconCircle(onClick = open) {
                            CalculatorGlyph(Modifier.size(22.dp), tint = palette.primaryText)
                        }
                    },
                ) { backdrop, close ->
                    GlasmioMenuItem(stringResource(R.string.mode_basic), {
                        close(); onOpenCalculator(CalcMode.Basic)
                    }, backdrop = backdrop)
                    GlasmioMenuItem(stringResource(R.string.mode_scientific), {
                        close(); onOpenCalculator(CalcMode.Scientific)
                    }, backdrop = backdrop)
                    GlasmioMenuItem(stringResource(R.string.mode_convert), {
                        close(); onOpenCalculator(CalcMode.Convert)
                    }, backdrop = backdrop)
                }
                Spacer(Modifier.width(8.dp))
                GlassIconCircle(onClick = { shareNote() }) {
                    SfIcon("square.and.arrow.up", stringResource(R.string.note_share), size = 20.dp, tint = palette.primaryText)
                }
                }
                Spacer(Modifier.width(8.dp))
                GlasmioMenu(
                    expanded = moreMenu,
                    onExpandedChange = { moreMenu = it },
                    itemCount = 8,
                    reserveCheckmarkSpace = true,
                    expandFromAnchor = Alignment.End,
                    anchor = { open ->
                        GlassIconCircle(onClick = open) {
                            SfIcon("ellipsis", stringResource(R.string.note_more), size = 20.dp, tint = palette.primaryText)
                        }
                    },
                ) { backdrop, close ->
                    val setMode = { mode: Int ->
                        store.updateSettings { it.copy(resultMode = mode) }
                        close()
                    }
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_results_automatic),
                        onClick = { setMode(0) },
                        checked = resultMode == 0,
                        subtitle = stringResource(R.string.note_show_results),
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_results_suggestions),
                        onClick = { setMode(1) },
                        checked = resultMode == 1,
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_results_never),
                        onClick = { setMode(2) },
                        checked = resultMode == 2,
                        backdrop = backdrop,
                    )
                    // Apple's item reads "使用深色背景" and is checked while the dark paper is on.
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_light_background),
                        onClick = {
                            store.updateSettings { it.copy(notesLightBackground = !it.notesLightBackground) }
                            close()
                        },
                        checked = !store.settings.notesLightBackground,
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_show_lines),
                        onClick = {
                            apply(working.copy(paper = if (working.paper == 1) 0 else 1))
                            close()
                        },
                        checked = working.paper == 1,
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_show_grid),
                        onClick = {
                            apply(working.copy(paper = if (working.paper == 2) 0 else 2))
                            close()
                        },
                        checked = working.paper == 2,
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = stringResource(R.string.insert_photo),
                        onClick = {
                            close()
                            runCatching {
                                photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        },
                        systemName = "photo",
                        backdrop = backdrop,
                    )
                    GlasmioMenuItem(
                        title = stringResource(R.string.note_delete),
                        onClick = { close(); deleteConfirm = true },
                        destructive = true,
                        systemName = "trash",
                        backdrop = backdrop,
                    )
                }
                Spacer(Modifier.width(8.dp))
                AccentCheckButton(onClick = {
                    if (handwriting) finishInk() else focusManager.clearFocus()
                })
            }

            // ---------------- Note body ----------------
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (handwriting) {
                    InkCanvas(
                        strokes = working.strokes,
                        inkColor = inkColor,
                        inkWidthDp = inkWidthDp,
                        palette = palette,
                        result = if (resultMode == 0 || inkShow) inkResult else null,
                        onAddStroke = { st ->
                            apply(working.copy(strokes = working.strokes + st), coalesceKey = null)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Suggest Results: Apple offers a "解题" button and inserts the answer when tapped.
                    if (resultMode == 1 && inkResult != null && !inkShow) {
                        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp)) {
                            SuggestionChip(stringResource(R.string.note_solve), palette) { inkShow = true }
                        }
                    }
                } else {
                if (working.paper != 0) {
                    Canvas(Modifier.fillMaxSize()) {
                        val step = 30.dp.toPx()
                        val lineColor = palette.primaryText.copy(alpha = if (working.paper == 1) 0.10f else 0.08f)
                        if (working.paper == 2) {
                            var x = 0f
                            while (x <= size.width) { drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
                        }
                        var y = step
                        while (y <= size.height) { drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1f); y += step }
                    }
                }
                Column(
                    Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 18.dp)
                ) {
                BasicTextField(
                    value = working.title,
                    onValueChange = { t -> apply(working.copy(title = t.replace("\n", "")), coalesceKey = "title") },
                    textStyle = TextStyle(fontFamily = CalcFontFamily, color = palette.primaryText, fontSize = 28.sp, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(palette.accent),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    decorationBox = { inner ->
                        Box {
                            if (working.title.isEmpty()) {
                                Text(
                                    stringResource(R.string.note_title_placeholder),
                                    color = palette.secondaryText,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (working.title.isBlank()) {
                    val stamp = remember(working.created, working.updated) {
                        val t = if (working.created > 0L) working.created else working.updated
                        val zh = java.util.Locale.getDefault().language == "zh"
                        java.text.SimpleDateFormat(if (zh) "yyyy年M月d日 HH:mm" else "MMMM d, yyyy h:mm a", java.util.Locale.getDefault()).format(java.util.Date(t))
                    }
                    Text(
                        text = stamp,
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                // The handwriting stays part of the note canvas when you switch back to typing.
                if (working.strokes.isNotEmpty()) {
                    var maxY = 0f
                    working.strokes.forEach { st ->
                        var i = 1
                        while (i < st.pts.size) {
                            maxY = maxOf(maxY, st.pts[i])
                            i += 2
                        }
                    }
                    val previewH = with(LocalDensity.current) { (maxY + 24f).toDp() }.coerceIn(80.dp, 520.dp)
                    InkCanvas(
                        strokes = working.strokes,
                        inkColor = Color.White,
                        inkWidthDp = 3.2f,
                        palette = palette,
                        result = null,
                        onAddStroke = {},
                        interactive = false,
                        modifier = Modifier.fillMaxWidth().height(previewH),
                    )
                }
                Spacer(Modifier.height(8.dp))
                working.lines.forEachIndexed { index, line ->
                    key(line.id) {
                        val lineEval = analysis.evals.getOrNull(index) ?: LineEval()
                        val env = analysis.envBefore.getOrNull(index) ?: emptyMap()
                        val focusRequester = remember { FocusRequester() }
                        val bringIntoView = remember { BringIntoViewRequester() }
                        LaunchedEffect(activeLineId) {
                            if (activeLineId == line.id) {
                                runCatching { focusRequester.requestFocus() }
                                delay(160)
                                runCatching { bringIntoView.bringIntoView() }
                            }
                        }
                        if (line.kind == 1 && line.imagePath != null) {
                            val bitmap = remember(line.imagePath) {
                                runCatching { BitmapFactory.decodeFile(store.imageFile(line.imagePath).absolutePath) }.getOrNull()
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(4.dp)),
                                )
                            }
                        } else {
                            val endsWithEq = line.text.trimEnd().endsWith("=") || line.text.trimEnd().endsWith("＝")
                            val showResult = lineEval.resultText != null && lineEval.appended && when (resultMode) {
                                0 -> true
                                1 -> line.committed // Suggest Results: only after tapping the Solve button
                                else -> false
                            }
                            val suffix = if (showResult && lineEval.resultText != null) {
                                if (endsWithEq) lineEval.resultText else "= " + lineEval.resultText
                            } else null
                            val vars = env.keys + listOfNotNull(lineEval.variableName)
                            val transform = MathLineTransform(
                                suffix = suffix,
                                suffixColor = palette.accent,
                                variables = vars,
                                variableColor = palette.accent,
                                baseColor = palette.primaryText,
                                compact = endsWithEq,
                            )
                            val showError = lineEval.error != null && line.text.any { it.isDigit() || it == '=' }
                            Column(Modifier.fillMaxWidth().padding(vertical = 2.dp).bringIntoViewRequester(bringIntoView)) {
                                Box(
                                    Modifier.fillMaxWidth().pointerInput(line.id, showError) {
                                        if (showError) {
                                            // Apple: "Tap any dotted red lines to see details about the error."
                                            // The text field consumes normal taps, so watch the raw gesture
                                            // (requireUnconsumed = false) and treat down+up without slop as a tap.
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                var moved = false
                                                var released = false
                                                while (!released) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                                                    if (!change.pressed) released = true
                                                }
                                                if (!moved && released) errorDetail = noteErrorDetail(lineEval.error)
                                            }
                                        } else {
                                            detectTapGestures(onTap = {
                                                selectedGraphId = null
                                                activeLineId = line.id
                                            })
                                        }
                                    }
                                ) {
                                    BasicTextField(
                                        value = line.text,
                                        onValueChange = { raw ->
                                            val nl = raw.indexOf('\n')
                                            if (nl >= 0) {
                                                // Soft keyboards send a newline for the return key: split into a new line.
                                                val head = raw.substring(0, nl)
                                                val tail = raw.substring(nl + 1)
                                                updateLine(line.id) { it.copy(text = head) }
                                                val newId = addLineAfter(line.id, tail)
                                                activeLineId = newId
                                            } else {
                                                val text = raw
                                                val justSpaced = text.endsWith(" ") && lineEval.resultText != null && lineEval.appended
                                                if (justSpaced) {
                                                    updateLine(line.id) { it.copy(text = text.trimEnd(), committed = true) }
                                                } else {
                                                    updateLine(line.id) { it.copy(text = text) }
                                                }
                                            }
                                        },
                                        textStyle = TextStyle(fontFamily = CalcFontFamily, 
                                            color = palette.primaryText,
                                            fontSize = 19.sp,
                                            lineHeight = 26.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        cursorBrush = SolidColor(palette.accent),
                                        singleLine = false,
                                        visualTransformation = transform,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = {
                                            val newId = addLineAfter(line.id)
                                            activeLineId = newId
                                        }),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .onFocusChanged { state -> if (state.isFocused) activeLineId = line.id }
                                            .dottedUnderline(showError),
                                        decorationBox = { inner ->
                                            val bodyEmpty = working.lines.all { it.text.isBlank() && it.kind != 1 && it.graph == null }
                                            Box {
                                                if (line.text.isEmpty() && bodyEmpty && index == 0) {
                                                    Text(
                                                        stringResource(R.string.note_body_placeholder),
                                                        color = palette.secondaryText.copy(alpha = 0.6f),
                                                        fontSize = 19.sp,
                                                    )
                                                }
                                                inner()
                                            }
                                        },
                                    )
                                }
                                // Graph attached below this line
                                line.graph?.let { graph ->
                                    val plan = lineEval.graphPlan
                                    val rhs = NotesEngine.splitEquation(line.text)?.second?.trim()?.trimEnd('=')?.trim()
                                    if (plan != null && !rhs.isNullOrBlank()) {
                                        val selected = selectedGraphId == graph.id
                                        val commonModifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                        val duplicate = {
                                            val dup = NoteLine(
                                                id = UUID.randomUUID().toString(),
                                                text = line.text,
                                                graph = graph.copy(id = UUID.randomUUID().toString()),
                                            )
                                            val list = working.lines.toMutableList()
                                            list.add(index + 1, dup)
                                            apply(working.copy(lines = list), coalesceKey = null)
                                        }
                                        if (plan.dim == 3 && plan.x3Var != null && plan.y3Var != null) {
                                            Graph3DView(
                                                rhs = rhs,
                                                env = env,
                                                xVar = plan.x3Var,
                                                yVar = plan.y3Var,
                                                showGrid = graph.showGrid,
                                                selected = selected,
                                                onSelect = { selectedGraphId = graph.id },
                                                onDeselect = { if (selectedGraphId == graph.id) selectedGraphId = null },
                                                onToggleGrid = {
                                                    updateLine(line.id, coalesce = false) {
                                                        it.copy(graph = graph.copy(showGrid = !graph.showGrid))
                                                    }
                                                },
                                                onDuplicate = duplicate,
                                                onDelete = { updateLine(line.id, coalesce = false) { it.copy(graph = null) } },
                                                modifier = commonModifier,
                                                palette = palette,
                                            )
                                        } else if (plan.dim == 2 && plan.xVar != null) {
                                            Graph2DView(
                                                rhs = rhs,
                                                env = env,
                                                xVar = plan.xVar,
                                                yVar = plan.yVar ?: "",
                                                showGrid = graph.showGrid,
                                                selected = selected,
                                                onSelect = { selectedGraphId = graph.id },
                                                onDeselect = { if (selectedGraphId == graph.id) selectedGraphId = null },
                                                onToggleGrid = {
                                                    updateLine(line.id, coalesce = false) {
                                                        it.copy(graph = graph.copy(showGrid = !graph.showGrid))
                                                    }
                                                },
                                                onDuplicate = duplicate,
                                                onDelete = { updateLine(line.id, coalesce = false) { it.copy(graph = null) } },
                                                modifier = commonModifier,
                                                palette = palette,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // The rest of the page behaves like the Notes canvas: a tap drops a new empty
                // line at the end of the document (there is no "Add line" button on iPhone).
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .pointerInput(working.lines.size) {
                            detectTapGestures(onTap = {
                                val last = working.lines.lastOrNull()
                                val id = if (last == null || last.text.isNotBlank() || last.kind == 1) {
                                    addLineAfter(last?.id)
                                } else last.id
                                activeLineId = id
                            })
                        },
                )
                Spacer(Modifier.height(110.dp))
                }
            }

            // ---------------- Suggestions / insert-graph chips ----------------
            val activeIndex = working.lines.indexOfFirst { it.id == activeLineId }
            if (activeIndex >= 0) {
                val activeLine = working.lines[activeIndex]
                val activeEval = analysis.evals.getOrNull(activeIndex)
                val activeEndsEq = activeLine.text.trimEnd().endsWith("=") || activeLine.text.trimEnd().endsWith("＝")
                val plan = activeEval?.graphPlan
                val showGraphChip = plan != null && activeLine.graph == null
                // Apple: with Suggest Results a "Solve" button appears once an equal sign is typed
                // (or a solvable problem is selected) and inserts the answer when tapped.
                val showResultChip = resultMode == 1 && activeEval?.resultText != null &&
                    !activeLine.committed && !activeEval.literal && activeEval.graphPlan == null
                val isEquation = activeLine.text.contains('=') || activeLine.text.contains('＝')
                if (showGraphChip || showResultChip || isEquation) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 84.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (showResultChip && activeEval?.resultText != null) {
                            SuggestionChip(stringResource(R.string.note_solve), palette) {
                                val resultText = activeEval.resultText
                                updateLine(activeLine.id, coalesce = false) { it.copy(committed = true) }
                                if (resultText != null) activeLineId = activeLine.id
                                focusManager.clearFocus()
                            }
                        }
                        if (showGraphChip && plan != null) {
                            SuggestionChip(
                                stringResource(if (plan.dim == 3) R.string.insert_3d_graph else R.string.insert_graph),
                                palette,
                            ) {
                                updateLine(activeLine.id, coalesce = false) {
                                    it.copy(graph = GraphSpec(UUID.randomUUID().toString(), plan.dim))
                                }
                            }
                        }
                        if (isEquation) {
                            SuggestionChip(stringResource(R.string.copy_expression), palette) {
                                clipboard.setText(AnnotatedString(activeLine.text))
                                Toast.makeText(context, context.getString(R.string.copied), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                }
            }
        }

        // ---------------- Bottom area ----------------
        if (handwriting) {
            Row(
                Modifier.align(Alignment.BottomStart).padding(start = 16.dp).padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (brushBarOpen) {
                    GlassSurface(
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(50),
                        material = NavigationGlassMaterial.RegularSmall,
                        navigationSurfaceColor = if (palette.dark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6),
                    ) {
                        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            BarIcon("pencil.tip", stringResource(R.string.note_handwriting), palette, tint = inkColor) {
                                brushBarOpen = false
                            }
                            listOf(
                                Color.White, Color(0xFFFFD60A), Color(0xFFFF9300), Color(0xFFFF453A),
                                Color(0xFFFF2D55), Color(0xFFBF5AF2), Color(0xFF0A84FF), Color(0xFF30D158),
                            ).forEach { c ->
                                Box(
                                    Modifier.size(44.dp).clip(CircleShape).clickable { inkColor = c },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(Modifier.size(18.dp).clip(CircleShape).background(c))
                                }
                            }
                        }
                    }
                } else {
                    GlassIconCircle(onClick = { brushBarOpen = true }, size = 52.dp) {
                        SfIcon("pencil.tip", stringResource(R.string.note_handwriting), size = 22.dp, tint = inkColor)
                    }
                }
            }
        } else {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val keyboardUp = imeBottomPx > 100
                if (keyboardUp) {
                    GlassSurface(
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(50),
                        material = NavigationGlassMaterial.RegularSmall,
                        navigationSurfaceColor = if (palette.dark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Text(
                                stringResource(R.string.note_format),
                                color = palette.primaryText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            BarIcon("checklist", stringResource(R.string.note_checklist), palette) {}
                            BarIcon("tablecells", stringResource(R.string.note_table), palette) {}
                            BarIcon("pencil.tip", stringResource(R.string.note_handwriting), palette) {
                                focusManager.clearFocus()
                                handwriting = true
                                brushBarOpen = false
                            }
                            BarIcon("textformat", "A", palette) {}
                            BarIcon("bold", "B", palette) {}
                        }
                    }
                } else {
                    GlassSurface(
                        modifier = Modifier.height(52.dp),
                        shape = RoundedCornerShape(50),
                        material = NavigationGlassMaterial.RegularSmall,
                        navigationSurfaceColor = if (palette.dark) Color(0xFF3A3A3C) else Color(0xFFD1D1D6),
                    ) {
                        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            BarIcon("checklist", stringResource(R.string.note_checklist), palette) {}
                            BarIcon("pencil.tip", stringResource(R.string.note_handwriting), palette) {
                                handwriting = true
                                brushBarOpen = false
                            }
                            BarIcon("textformat", "A", palette) {}
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    GlassIconCircle(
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
                            onNewNote(id)
                        },
                        size = 52.dp,
                    ) {
                        SfIcon("square.and.pencil", stringResource(R.string.notes_new), size = 22.dp, tint = palette.primaryText)
                    }
                }
            }
        }
    }

    errorDetail?.let { detail ->
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { errorDetail = null },
            title = stringResource(R.string.error),
            message = detail,
            buttons = listOf(
                GlasmioAlertButtonSpec(stringResource(R.string.ok), { errorDetail = null }),
            ),
        )
    }

    if (deleteConfirm) {
        GlasmioAlertDialog(
            visible = true,
            onDismissRequest = { deleteConfirm = false },
            title = stringResource(R.string.note_delete_confirm),
            buttons = listOf(
                GlasmioAlertButtonSpec(stringResource(R.string.cancel), { deleteConfirm = false }, GlasmioAlertButtonRole.Cancel),
                GlasmioAlertButtonSpec(stringResource(R.string.delete), {
                    deleteConfirm = false
                    store.deleteNote(noteId)
                    onBack()
                }, GlasmioAlertButtonRole.Destructive),
            ),
        )
    }
}

/**
 * Turns a recognition candidate into the orange answer Apple would show:
 *  - a horizontal expression ending in "=" is evaluated by the notes engine;
 *  - a stack of plain numbers (vertical math: numbers + a drawn line) is summed.
 */
private fun inkResultFor(raw: String): String? {
    val norm = raw.replace('＝', '=').trim()
    val ls = norm.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    if (ls.isEmpty()) return null
    val eq = ls.lastOrNull { it.endsWith("=") }
    if (eq != null) {
        val tmp = NoteData(id = "ink", lines = listOf(NoteLine(id = "l", text = eq)))
        val an = NotesEngine.analyze(tmp)
        an.evals.lastOrNull()?.resultText?.let { return it }
    }
    if (ls.size >= 2) {
        val nums = ArrayList<Double>()
        var allNum = true
        for (l in ls) {
            val cleaned = l.replace(",", "").replace(" ", "").trimEnd('.')
            val v = cleaned.toDoubleOrNull()
            if (v != null) nums.add(v) else allNum = false
        }
        if (allNum) {
            val sum = nums.sum()
            return Fmt.formatPlain(sum)
        }
    }
    return null
}

@Composable
private fun SuggestionChip(
    text: String,
    palette: CalcPalette,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (palette.dark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(text = text, color = palette.accent, fontSize = 17.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun BarIcon(
    icon: String,
    description: String,
    palette: CalcPalette,
    tint: Color = palette.primaryText,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SfIcon(icon, description, size = 19.dp, tint = tint)
    }
}

@Composable
private fun AccentCheckButton(onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFFF9300)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        SfIcon("checkmark", null, size = 18.dp, tint = Color.White)
    }
}

private fun Modifier.dottedUnderline(show: Boolean): Modifier =
    if (!show) this else this.then(
        Modifier.drawBehind {
            drawLine(
                color = Color(0xFFFF453A).copy(alpha = 0.7f),
                start = androidx.compose.ui.geometry.Offset(0f, size.height - 1.dp.toPx()),
                end = androidx.compose.ui.geometry.Offset(size.width, size.height - 1.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
            )
        }
    )


/** Friendly explanation for a red-dotted Math Notes line (Apple shows details when tapped). */
private fun noteErrorDetail(raw: String?): String {
    val r = raw ?: ""
    val zh = java.util.Locale.getDefault().language == "zh"
    return when {
        r.contains("Divide by zero", ignoreCase = true) ->
            if (zh) "无法计算：不能除以零。" else "Can't divide by zero."
        r.contains("not finite", ignoreCase = true) ->
            if (zh) "无法计算：结果无效。" else "Invalid result."
        r.contains("Factorial", ignoreCase = true) ->
            if (zh) "阶乘无定义（需要 0–170 的整数）。" else "Factorial is undefined."
        r.contains("Even root", ignoreCase = true) ->
            if (zh) "负数不能开偶次方根。" else "Even root of a negative number."
        r.contains("Undefined variable", ignoreCase = true) ->
            if (zh) "这是一个未定义的变量。" else "This variable isn't defined."
        r.contains("Incompatible units", ignoreCase = true) || r.contains("No unit", ignoreCase = true) ||
            r.contains("Cannot convert", ignoreCase = true) ->
            if (zh) "单位不匹配，无法换算。" else "Incompatible units."
        else ->
            if (zh) "无法识别的数学表达式。" else "Unrecognized math expression."
    }
}
