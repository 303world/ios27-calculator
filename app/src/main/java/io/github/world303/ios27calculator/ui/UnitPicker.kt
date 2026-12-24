package io.github.world303.ios27calculator.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.calc.UnitRef
import io.github.world303.ios27calculator.calc.Units
import java.text.DateFormat
import java.util.Date
import java.util.Locale

private val UnitAccent = Color(0xFFFF9F0A)
private val SheetBg = Color(0xFF1A1A1D)
private val StripBg = Color(0xFF0F0F11)
private val SearchBg = Color(0xFF2B2B30)

/** Thick rounded check mark used by the done button and the selected row. */
@Composable
private fun ThickCheck(tint: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path()
        path.moveTo(0.10f * w, 0.54f * h)
        path.lineTo(0.40f * w, 0.82f * h)
        path.lineTo(0.92f * w, 0.18f * h)
        drawPath(
            path,
            tint,
            style = Stroke(width = 0.19f * w, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Unit picker sheet styled after the iOS 26 screenshot: solid dark sheet (no grabber),
 * centered title + orange check button, orange category chips, list rows with a thick
 * orange check for the selected unit, a distinct rate-updated footer strip, and a
 * capsule search field below it.
 */
@Composable
fun UnitPickerSheet(
    initial: UnitRef?,
    onPick: (UnitRef) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    if (!visible) return
    val zh = Units.isZh
    var query by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: "length") }
    val currencyRevision = Currency.revision
    val categories = Units.categories
    val currentCategory = categories.firstOrNull { it.id == categoryId } ?: categories.first()

    val filtered = remember(query, categoryId, currencyRevision) {
        if (query.isNotBlank()) {
            val q = query.trim().lowercase(Locale.ROOT)
            categories.flatMap { cat -> cat.units.map { cat to it } }
                .filter { (cat, unit) ->
                    unit.id.lowercase(Locale.ROOT).contains(q) ||
                        unit.en.lowercase(Locale.ROOT).contains(q) ||
                        unit.zh.contains(q) ||
                        cat.en.lowercase(Locale.ROOT).contains(q) ||
                        cat.zh.contains(q)
                }
                .map { (cat, unit) -> UnitRef(cat.id, unit) }
        } else {
            currentCategory.units.map { UnitRef(currentCategory.id, it) }
        }
    }

    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        slide.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = (1f - slide.value).coerceIn(0f, 1f) }
                    .background(Color.Black.copy(alpha = 0.45f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            )
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.95f)
                    .graphicsLayer { translationY = slide.value * size.height }
                    .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                    .background(SheetBg)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                // Header: centered title + orange circular check button (no grabber).
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(40.dp))
                    Text(
                        text = stringResource(R.string.unit_title),
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(UnitAccent).clickable { onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        ThickCheck(tint = Color.White, size = 22.dp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                val chipState = rememberLazyListState(
                    initialFirstVisibleItemIndex = categories.indexOfFirst { it.id == categoryId }.coerceAtLeast(0)
                )
                LazyRow(
                    state = chipState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val selected = cat.id == categoryId && query.isBlank()
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) UnitAccent else Color.Transparent)
                                .clickable {
                                    query = ""
                                    categoryId = cat.id
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = cat.name(zh),
                                color = if (selected) Color.White else UnitAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                val initialSelected = remember(categoryId) {
                    if (query.isBlank()) {
                        filtered.indexOfFirst { it.categoryId == initial?.categoryId && it.unit.id == initial?.unit?.id }
                    } else -1
                }
                val listState = rememberLazyListState(
                    initialFirstVisibleItemIndex = if (initialSelected > 0) initialSelected else 0
                )
                LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(filtered, key = { "${it.categoryId}:${it.unit.id}" }) { ref ->
                        val unit = ref.unit
                        val selected = initial != null && initial.categoryId == ref.categoryId && initial.unit.id == unit.id
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(ref) }
                                .padding(start = 12.dp, end = 20.dp, top = 11.dp, bottom = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
                                if (selected) ThickCheck(tint = UnitAccent, size = 17.dp)
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    unit.name(zh),
                                    color = if (selected) UnitAccent else Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    unit.id,
                                    color = if (selected) UnitAccent.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.5f),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        HorizontalDivider(
                            Modifier.padding(start = 44.dp, end = 20.dp),
                            color = Color.White.copy(alpha = 0.08f),
                        )
                    }
                }
                // Footer strip: exchange-rate freshness on a distinct background.
                if (query.isBlank() && categoryId == Currency.CATEGORY_ID) {
                    val updated = Currency.updatedAt
                    val label = if (updated > 0) {
                        stringResource(
                            R.string.currency_updated,
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(updated)),
                        )
                    } else {
                        stringResource(R.string.currency_offline)
                    }
                    Box(
                        Modifier.fillMaxWidth().background(StripBg).padding(horizontal = 20.dp, vertical = 9.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Text(
                            text = label,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.End,
                        )
                    }
                }
                // Capsule search field below the footer strip.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(SearchBg)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SfIcon("magnifyingglass", null, size = 18.dp, tint = Color.White.copy(alpha = 0.55f))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = CalcFontFamily,
                            color = Color.White,
                            fontSize = 17.sp,
                        ),
                        cursorBrush = SolidColor(UnitAccent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.unit_search),
                                        color = Color.White.copy(alpha = 0.45f),
                                        fontSize = 17.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier.size(24.dp).clip(CircleShape).clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            SfIcon("xmark.circle.fill", null, size = 18.dp, tint = Color.White.copy(alpha = 0.5f))
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
