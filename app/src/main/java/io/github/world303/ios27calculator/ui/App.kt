package io.github.world303.ios27calculator.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.data.AppStore

sealed interface AppRoute {
    data object Calculator : AppRoute
    data object Notes : AppRoute
    data class Editor(val noteId: String) : AppRoute
}

/** Virtual design sizes used to shrink the whole UI inside small freeform windows. */
private const val PORTRAIT_BASE_W = 360f
private const val PORTRAIT_BASE_H = 600f
private const val LANDSCAPE_BASE_W = 640f
private const val LANDSCAPE_BASE_H = 320f

@Composable
fun CalculatorApp(
    store: AppStore,
    calcState: CalculatorState,
) {
    val systemDark = GlasmioTheme.colors.isDark
    // iPhone Calculator keeps its dark look in both system appearances; only the
    // Notes-family screens (Math Notes) follow the system light/dark setting.
    val calcColors = remember { calcPalette(true) }
    val notesPalette = remember(systemDark) { calcPalette(systemDark) }

    var route by remember { mutableStateOf<AppRoute>(AppRoute.Calculator) }
    var historyOpen by remember { mutableStateOf(false) }
    val calculatorVisible = route == AppRoute.Calculator

    // Keep status/navigation bar icons legible on both the black calculator and the
    // light Math Notes paper.
    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        val noteDark = systemDark
        val lightBackground = when {
            calculatorVisible && !historyOpen -> false
            else -> !noteDark
        }
        controller.isAppearanceLightStatusBars = lightBackground
        controller.isAppearanceLightNavigationBars = lightBackground
    }

    BackHandler(enabled = historyOpen || route != AppRoute.Calculator) {
        when {
            historyOpen -> historyOpen = false
            route is AppRoute.Editor -> route = AppRoute.Notes
            route == AppRoute.Notes -> route = AppRoute.Calculator
            else -> Unit
        }
    }

    ResponsiveRoot {
        GlasmioBackdropHost(
            sampledColor = if (calculatorVisible) calcColors.background else notesPalette.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = route,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "route",
                ) { r ->
                    when (r) {
                        AppRoute.Calculator -> GlasmioTheme(isDark = true) {
                            Box(Modifier.fillMaxSize().background(calcColors.background)) {
                                CalculatorScreen(
                                    state = calcState,
                                    palette = calcColors,
                                    onOpenHistory = { historyOpen = true },
                                    onOpenNotes = { route = AppRoute.Notes },
                                )
                            }
                        }
                        AppRoute.Notes -> GlasmioTheme(isDark = systemDark) {
                            Box(Modifier.fillMaxSize().background(notesPalette.background)) {
                                NotesListScreen(
                                    store = store,
                                    palette = notesPalette,
                                    onBack = { route = AppRoute.Calculator },
                                    onOpenNote = { id -> route = AppRoute.Editor(id) },
                                )
                            }
                        }
                        is AppRoute.Editor -> GlasmioTheme(isDark = systemDark) {
                            Box(Modifier.fillMaxSize().background(notesPalette.background)) {
                                NoteEditorScreen(
                                    noteId = r.noteId,
                                    store = store,
                                    palette = notesPalette,
                                    onBack = { route = AppRoute.Notes },
                                    onOpenCalculator = { mode ->
                                        if (mode != null) calcState.selectMode(mode)
                                        route = AppRoute.Calculator
                                    },
                                )
                            }
                        }
                    }
                }
                if (historyOpen) {
                    GlasmioTheme(isDark = true) {
                        HistorySheet(
                            state = calcState,
                            store = store,
                            onDismiss = { historyOpen = false },
                        )
                    }
                }
            }
        }
    }
}

private tailrec fun android.content.Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Small-window / freeform support: when the window is smaller than a comfortable
 * phone size, lay the UI out on a virtual canvas (360x600dp portrait, 640x320dp
 * landscape) and scale the density so every screen fits without clipping.
 */
@Composable
private fun ResponsiveRoot(content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = maxWidth.value
        val h = maxHeight.value
        if (w <= 0f || h <= 0f) {
            content()
            return@BoxWithConstraints
        }
        val landscape = w > h
        val baseW = if (landscape) LANDSCAPE_BASE_W else PORTRAIT_BASE_W
        val baseH = if (landscape) LANDSCAPE_BASE_H else PORTRAIT_BASE_H
        val scale = minOf(1f, w / baseW, h / baseH)
        if (scale < 0.97f) {
            CompositionLocalProvider(
                LocalDensity provides Density(density.density * scale, density.fontScale)
            ) { content() }
        } else {
            content()
        }
    }
}
