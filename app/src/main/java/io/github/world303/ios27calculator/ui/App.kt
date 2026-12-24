package io.github.world303.ios27calculator.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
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
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.data.AppStore
import kotlinx.coroutines.delay

sealed interface AppRoute {
    data object Calculator : AppRoute
    data object Notes : AppRoute
    data class Editor(val noteId: String) : AppRoute
    data object EasterEgg : AppRoute
}

/** Small navigation holder so launcher shortcuts can land straight on a mode or the notes list. */
class AppRouter(initial: AppRoute = AppRoute.Calculator) {
    var route by mutableStateOf(initial)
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
    router: AppRouter = remember { AppRouter() },
) {
    // iPhone Calculator is dark in both system appearances. Math Notes follows Apple's
    // "dark background by default" with an explicit "Use Light Background" switch.
    val typography = remember { glasmioTypography(CalcFontFamily) }
    // Keep the last input/result across launches (the iPhone Calculator restores it too).
    LaunchedEffect(calcState, store) {
        snapshotFlow { calcState.sessionSnapshot() }.collect { store.saveSession(it) }
    }
    val notesLight = store.settings.notesLightBackground
    val calcColors = remember { calcPalette(true) }
    val notesPalette = remember(notesLight) { calcPalette(dark = !notesLight) }

    val route = router.route
    var historyOpen by remember { mutableStateOf(false) }
    // Keep the sheet composed while its dismiss animation plays (visible=false animates it out).
    var historyMounted by remember { mutableStateOf(false) }
    LaunchedEffect(historyOpen) {
        if (historyOpen) historyMounted = true
        else {
            delay(520)
            historyMounted = false
        }
    }
    val calculatorVisible = route == AppRoute.Calculator

    // Keep status/navigation bar icons legible on both the black calculator and the
    // light Math Notes paper.
    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        val noteDark = !notesLight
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
            route is AppRoute.Editor -> router.route = AppRoute.Notes
            route == AppRoute.Notes -> router.route = AppRoute.Calculator
            route == AppRoute.EasterEgg -> router.route = AppRoute.Calculator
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
                    transitionSpec = {
                        val from = routeDepth(initialState)
                        val to = routeDepth(targetState)
                        val spec = tween<androidx.compose.ui.unit.IntOffset>(350, easing = FastOutSlowInEasing)
                        val fadeSpec = tween<Float>(350, easing = FastOutSlowInEasing)
                        val fromEditor = initialState as? AppRoute.Editor
                        val toEditor = targetState as? AppRoute.Editor
                        val newNoteOpen = fromEditor != null && toEditor != null && fromEditor.noteId != toEditor.noteId
                        val pushing = to > from || newNoteOpen
                        when {
                            // iOS pushes Math Notes and the note editor in from the right.
                            pushing -> (slideInHorizontally(spec) { it } + fadeIn(fadeSpec)) togetherWith
                                (slideOutHorizontally(spec) { -it / 3 } + fadeOut(fadeSpec))
                            // Back pops to the right.
                            to < from -> (slideInHorizontally(spec) { -it / 3 } + fadeIn(fadeSpec)) togetherWith
                                (slideOutHorizontally(spec) { it } + fadeOut(fadeSpec))
                            else -> fadeIn(tween(150)) togetherWith fadeOut(tween(110))
                        }
                    },
                    label = "route",
                ) { r ->
                    when (r) {
                        AppRoute.Calculator -> GlasmioTheme(isDark = true, typography = typography) {
                            Box(Modifier.fillMaxSize().background(calcColors.background)) {
                                CalculatorScreen(
                                    state = calcState,
                                    palette = calcColors,
                                    onOpenHistory = { historyOpen = true },
                                    onOpenNotes = { router.route = AppRoute.Notes },
                                    onOpenEasterEgg = { router.route = AppRoute.EasterEgg },
                                )
                            }
                        }
                        AppRoute.Notes -> GlasmioTheme(isDark = !notesLight, typography = typography) {
                            Box(Modifier.fillMaxSize().background(notesPalette.background)) {
                                NotesListScreen(
                                    store = store,
                                    palette = notesPalette,
                                    onBack = { router.route = AppRoute.Calculator },
                                    onOpenNote = { id -> router.route = AppRoute.Editor(id) },
                                )
                            }
                        }
                        AppRoute.EasterEgg -> GlasmioTheme(isDark = true, typography = typography) {
                            Box(Modifier.fillMaxSize().background(calcColors.background)) {
                                EasterEggScreen(
                                    store = store,
                                    palette = calcColors,
                                    onBack = { router.route = AppRoute.Calculator },
                                )
                            }
                        }
                        is AppRoute.Editor -> GlasmioTheme(isDark = !notesLight, typography = typography) {
                            Box(Modifier.fillMaxSize().background(notesPalette.background)) {
                                NoteEditorScreen(
                                    noteId = r.noteId,
                                    store = store,
                                    palette = notesPalette,
                                    onBack = { router.route = AppRoute.Notes },
                                    onOpenCalculator = { mode ->
                                        if (mode != null) calcState.selectMode(mode)
                                        router.route = AppRoute.Calculator
                                    },
                                    onNewNote = { id -> router.route = AppRoute.Editor(id) },
                                )
                            }
                        }
                    }
                }
                if (historyMounted) {
                    GlasmioTheme(isDark = true, typography = typography) {
                        HistorySheet(
                            state = calcState,
                            store = store,
                            onDismiss = { historyOpen = false },
                            visible = historyOpen,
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

private fun routeDepth(route: AppRoute): Int = when (route) {
    AppRoute.Calculator -> 0
    AppRoute.Notes -> 1
    AppRoute.EasterEgg -> 1
    is AppRoute.Editor -> 2
}
