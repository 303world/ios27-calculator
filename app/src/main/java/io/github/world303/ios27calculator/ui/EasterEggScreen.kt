package io.github.world303.ios27calculator.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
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
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.world303.ios27calculator.R
import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.normalizeCustomFormula
import io.github.world303.ios27calculator.data.AppStore

/** Hidden page: long-press the "+/−" key for 10 seconds in the calculator to enter. */
@Composable
fun EasterEggScreen(
    store: AppStore,
    palette: CalcPalette,
    onBack: () -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var formula by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val accent = Color(0xFFFF9F0A)
    val entries = store.easterEggs

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconCircle(onClick = { if (adding) { adding = false } else onBack() }) {
                    SfIcon("chevron.left", stringResource(R.string.note_back), size = 22.dp, tint = palette.primaryText)
                }
                Spacer(Modifier.weight(1f))
            }
            Text(
                text = "彩蛋设置",
                color = palette.primaryText,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 20.dp, top = 2.dp, bottom = 10.dp),
            )
            if (adding) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text("新建彩蛋", color = palette.secondaryText, fontSize = 15.sp)
                    Spacer(Modifier.height(10.dp))
                    GlasmioTextField(
                        value = formula,
                        onValueChange = { formula = it.take(20); error = null },
                        placeholder = "公式，如 12-9（最多8位，仅数字 + - × ÷ .）",
                    )
                    Spacer(Modifier.height(10.dp))
                    GlasmioTextField(
                        value = content,
                        onValueChange = { content = it.take(30); error = null },
                        placeholder = "显示内容（最多12个字）",
                    )
                    error?.let {
                        Text(
                            text = it,
                            color = Color(0xFFFF453A),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EggButton("取消", Color.White.copy(alpha = 0.14f), Color.White, Modifier.weight(1f)) {
                            adding = false
                        }
                        EggButton("保存", accent, Color.Black, Modifier.weight(1f)) {
                            val norm = normalizeCustomFormula(formula)
                            val formulaError = validateEggFormula(norm)
                            val contentError = when {
                                content.isBlank() -> "请输入要显示的内容"
                                content.length > 12 -> "显示内容最多 12 个字"
                                else -> null
                            }
                            when {
                                formulaError != null -> error = formulaError
                                contentError != null -> error = contentError
                                store.easterEggs.any { normalizeCustomFormula(it.formula) == norm } ->
                                    error = "这个公式已经存在了"
                                else -> {
                                    store.addEasterEgg(norm, content.trim())
                                    formula = ""
                                    content = ""
                                    error = null
                                    adding = false
                                }
                            }
                        }
                    }
                    Text(
                        "提示：仅在基础模式（非转换）下输入这个公式再按 =，才会显示自定义内容。",
                        color = palette.secondaryText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
            } else if (entries.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(horizontal = 30.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "还没有彩蛋。\n点右下角 + 新建一个。",
                        color = palette.secondaryText,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 110.dp),
                ) {
                    items(entries, key = { it.id }) { e ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.formula, color = palette.primaryText, fontSize = 21.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(2.dp))
                                Text(e.content, color = accent, fontSize = 16.sp)
                            }
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(50)).clickable { store.deleteEasterEgg(e.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                SfIcon("trash", stringResource(R.string.delete), size = 18.dp, tint = Color(0xFFFF453A))
                            }
                        }
                        HorizontalDivider(Modifier.padding(start = 20.dp), color = Color.White.copy(alpha = 0.08f))
                    }
                }
            }
        }
        if (!adding) {
            GlassIconCircle(
                onClick = { formula = ""; content = ""; error = null; adding = true },
                size = 52.dp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 24.dp),
            ) {
                SfIcon("plus", "新建", size = 22.dp, tint = palette.primaryText)
            }
        }
    }
}

@Composable
private fun EggButton(
    label: String,
    background: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(background).clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = contentColor, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun validateEggFormula(norm: String): String? {
    if (norm.isEmpty()) return "请输入公式"
    if (norm.length > 8) return "公式最多 8 位（小数点也算一位）"
    if (norm.any { !(it.isDigit() || it == '+' || it == '−' || it == '×' || it == '÷' || it == '.') }) {
        return "只能包含数字、+ - × ÷ 和小数点"
    }
    if (norm.none { it.isDigit() }) return "公式需要包含数字"
    return null
}
