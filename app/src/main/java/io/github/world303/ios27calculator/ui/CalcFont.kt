package io.github.world303.ios27calculator.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.world303.ios27calculator.R

/**
 * Bundled Latin/digit typeface. Apple's SF Pro and PingFang are proprietary and cannot be
 * redistributed, so the app ships Inter (SIL OFL, the closest open design to SF Pro) for
 * digits and Latin; Chinese glyphs fall back to the phone's system font.
 */
val CalcFontFamily: FontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)
