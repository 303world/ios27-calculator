package io.github.world303.ios27calculator.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.world303.ios27calculator.R

/**
 * PingFang SC (the iOS 26 variable font file supplied by the user) used for every glyph.
 * The weight axis values follow PingFang's own named instances so text keeps the iPhone's
 * weight: Light 250, Regular 330, Medium 380, Semibold 520, Bold 630.
 */
private fun wght(value: Int) = FontVariation.Settings(FontVariation.weight(value))

val CalcFontFamily: FontFamily = FontFamily(
    Font(R.font.pingfang_sc, FontWeight.Light, FontStyle.Normal, wght(250)),
    Font(R.font.pingfang_sc, FontWeight.Normal, FontStyle.Normal, wght(330)),
    Font(R.font.pingfang_sc, FontWeight.Medium, FontStyle.Normal, wght(380)),
    Font(R.font.pingfang_sc, FontWeight.SemiBold, FontStyle.Normal, wght(520)),
    Font(R.font.pingfang_sc, FontWeight.Bold, FontStyle.Normal, wght(630)),
)
