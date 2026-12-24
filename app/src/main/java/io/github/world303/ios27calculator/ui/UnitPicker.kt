package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.calc.UnitRef
import io.github.world303.ios27calculator.calc.Units
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UnitPickerSheet(
    initial: UnitRef?,
    onPick: (UnitRef) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    val zh = Units.isZh
    var query by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: "length") }
    val sheetPadding = LocalGlasmioSheetContentPadding.current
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

    val chipState = rememberLazyListState(
        initialFirstVisibleItemIndex = categories.indexOfFirst { it.id == categoryId }.coerceAtLeast(0)
    )
    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.unit_title),
        visible = visible,
        // Liquid-glass chrome: the title + category chips stay pinned over a blurred bar
        // while the list scrolls underneath (official iOS 26 picker).
        topBarBlurProgress = 1f,
        topBar = {
            val accent = Color(0xFFFF9F0A)
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(36.dp))
                    Text(
                        text = stringResource(R.string.unit_title),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(accent).clickable { onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) {
                        SfIcon("checkmark", null, size = 19.dp, tint = Color.White)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    state = chipState,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(categories, key = { it.id }) { cat ->
                        val selected = cat.id == categoryId && query.isBlank()
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) accent else Color.Transparent)
                                .clickable {
                                    query = ""
                                    categoryId = cat.id
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = cat.name(zh),
                                color = if (selected) Color.White else accent,
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        },
    ) {
        val accent = Color(0xFFFF9F0A)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = sheetPadding.calculateTopPadding())
                .weight(1f)
        ) {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(top = 4.dp),
            ) {
                items(filtered, key = { "${it.categoryId}:${it.unit.id}" }) { ref ->
                    val unit = ref.unit
                    val selected = initial != null && initial.categoryId == ref.categoryId && initial.unit.id == unit.id
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(ref) }
                            .padding(start = 12.dp, end = 20.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(30.dp), contentAlignment = Alignment.CenterStart) {
                            if (selected) SfIcon("checkmark", null, size = 18.dp, tint = accent)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                unit.name(zh),
                                color = if (selected) accent else Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                unit.id,
                                color = if (selected) accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.5f),
                                fontSize = 14.sp,
                            )
                        }
                    }
                    HorizontalDivider(
                        Modifier.padding(start = 42.dp, end = 20.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    )
                }
            }
            // Bottom: exchange-rate freshness (right aligned) and the search field, per官方截图.
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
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
                    Text(
                        label,
                        color = Color.White.copy(alpha = 0.55f),
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    )
                }
                GlasmioTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.unit_search),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(sheetPadding.calculateBottomPadding().coerceAtLeast(8.dp) + 6.dp))
            }
        }
    }
}
