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

    GlasmioBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.unit_title),
        visible = visible,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = sheetPadding.calculateTopPadding())
                .weight(1f)
        ) {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlasmioTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.unit_search),
                )
            }
            Spacer(Modifier.height(10.dp))
            val chipState = rememberLazyListState(
                initialFirstVisibleItemIndex = categories.indexOfFirst { it.id == categoryId }.coerceAtLeast(0)
            )
            LazyRow(
                state = chipState,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories, key = { it.id }) { cat ->
                    val selected = cat.id == categoryId && query.isBlank()
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                            .clickable {
                                query = ""
                                categoryId = cat.id
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = cat.name(zh),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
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
                    modifier = Modifier.padding(start = 20.dp, top = 10.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = sheetPadding.calculateBottomPadding() + 16.dp),
            ) {
                items(filtered, key = { "${it.categoryId}:${it.unit.id}" }) { ref ->
                    val unit = ref.unit
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(ref) }
                            .padding(horizontal = 20.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(unit.name(zh), color = Color.White, fontSize = 17.sp)
                            if (unit.currency) {
                                Text(unit.id, color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                            }
                        }
                        Text(unit.id, color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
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
