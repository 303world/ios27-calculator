package io.github.world303.ios27calculator.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.data.AppStore

sealed interface AppRoute {
    data object Calculator : AppRoute
    data object Notes : AppRoute
    data class Editor(val noteId: String) : AppRoute
}

@Composable
fun CalculatorApp(
    store: AppStore,
    calcState: CalculatorState,
) {
    val colors = GlasmioTheme.colors
    val palette = calcPalette(colors.isDark)

    var route by remember { mutableStateOf<AppRoute>(AppRoute.Calculator) }
    var historyOpen by remember { mutableStateOf(false) }

    BackHandler(enabled = historyOpen || route != AppRoute.Calculator) {
        when {
            historyOpen -> historyOpen = false
            route is AppRoute.Editor -> route = AppRoute.Notes
            route == AppRoute.Notes -> route = AppRoute.Calculator
            else -> Unit
        }
    }

    GlasmioBackdropHost(
        sampledColor = palette.background,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize().background(palette.background)) {
            AnimatedContent(
                targetState = route,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "route",
            ) { r ->
                when (r) {
                    AppRoute.Calculator -> CalculatorScreen(
                        state = calcState,
                        palette = palette,
                        onOpenHistory = { historyOpen = true },
                        onOpenNotes = { route = AppRoute.Notes },
                    )
                    AppRoute.Notes -> NotesListScreen(
                        store = store,
                        palette = palette,
                        onBack = { route = AppRoute.Calculator },
                        onOpenNote = { id -> route = AppRoute.Editor(id) },
                    )
                    is AppRoute.Editor -> NoteEditorScreen(
                        noteId = r.noteId,
                        store = store,
                        palette = palette,
                        onBack = { route = AppRoute.Notes },
                        onOpenCalculator = { mode ->
                            if (mode != null) calcState.selectMode(mode)
                            route = AppRoute.Calculator
                        },
                    )
                }
            }
            if (historyOpen) {
                HistorySheet(
                    state = calcState,
                    store = store,
                    onDismiss = { historyOpen = false },
                )
            }
        }
    }
}
