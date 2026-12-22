package io.github.world303.ios27calculator

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.glasmioTypography
import io.github.world303.ios27calculator.calc.CalcMode
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.data.AppStore
import io.github.world303.ios27calculator.data.CurrencyRates
import io.github.world303.ios27calculator.ui.AppRoute
import io.github.world303.ios27calculator.ui.AppRouter
import io.github.world303.ios27calculator.ui.CalcFontFamily
import io.github.world303.ios27calculator.ui.CalculatorApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var store: AppStore
    private lateinit var calcState: CalculatorState
    private val router = AppRouter()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyRotationPolicy()

        store = AppStore(applicationContext)
        store.loadCurrencyCache()
        calcState = CalculatorState(store, store.session)
        handleLaunchIntent(intent)

        setContent {
            val dark = isSystemInDarkTheme()
            LaunchedEffect(Unit) {
                val fetched = withContext(Dispatchers.IO) { CurrencyRates.fetch() }
                if (fetched != null) {
                    store.saveCurrencyCache(fetched.first, fetched.second)
                    Currency.setRates(fetched.first, fetched.second)
                }
            }
            GlasmioTheme(isDark = dark, typography = remember { glasmioTypography(CalcFontFamily) }) {
                CalculatorApp(store = store, calcState = calcState, router = router)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyRotationPolicy()
    }

    /**
     * Follow the system rotation policy exactly like any other app:
     * - main display: leave the orientation to Android (UNSPECIFIED). With the system rotation
     *   lock on, the activity stays at the locked orientation (normally portrait) even when the
     *   phone is held sideways at launch; with the lock off it rotates freely with the sensors.
     * - secondary / virtual displays: keep the display's current orientation, because the
     *   system default rotates those displays by 90 degrees.
     */
    private fun applyRotationPolicy() {
        val displayId = display?.displayId ?: Display.DEFAULT_DISPLAY
        val target = if (displayId == Display.DEFAULT_DISPLAY) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        }
        if (requestedOrientation != target) requestedOrientation = target
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    /** Handles launcher shortcuts (long-press the app icon) and the quick settings tile. */
    private fun handleLaunchIntent(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_CALC_MODE)) {
            "basic" -> {
                calcState.selectMode(CalcMode.Basic)
                router.route = AppRoute.Calculator
            }
            "scientific" -> {
                calcState.selectMode(CalcMode.Scientific)
                router.route = AppRoute.Calculator
            }
            "convert" -> {
                calcState.selectMode(CalcMode.Convert)
                router.route = AppRoute.Calculator
            }
            "notes" -> router.route = AppRoute.Notes
        }
    }

    companion object {
        const val EXTRA_CALC_MODE = "calc_mode"
    }
}
