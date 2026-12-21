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
    Font(R.font.pingfang_sc, weight = FontWeight.Light, style = FontStyle.Normal, variationSettings = wght(250)),
    Font(R.font.pingfang_sc, weight = FontWeight.Normal, style = FontStyle.Normal, variationSettings = wght(330)),
    Font(R.font.pingfang_sc, weight = FontWeight.Medium, style = FontStyle.Normal, variationSettings = wght(380)),
    Font(R.font.pingfang_sc, weight = FontWeight.SemiBold, style = FontStyle.Normal, variationSettings = wght(520)),
    Font(R.font.pingfang_sc, weight = FontWeight.Bold, style = FontStyle.Normal, variationSettings = wght(630)),
)
