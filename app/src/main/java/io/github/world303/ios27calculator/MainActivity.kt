package io.github.world303.ios27calculator

import android.content.Intent
import android.content.pm.ActivityInfo
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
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
    private var rotationObserver: ContentObserver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        applyRotationPolicy()
        rotationObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = applyRotationPolicy()
        }.also {
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, it)
            contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.USER_ROTATION), false, it)
        }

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

    override fun onDestroy() {
        rotationObserver?.let { contentResolver.unregisterContentObserver(it) }
        rotationObserver = null
        super.onDestroy()
    }

    /**
     * Like the iPhone Calculator, the app follows the system rotation lock: with rotation
     * lock on it stays at the locked orientation (normally portrait); with rotation lock off
     * it rotates freely with the sensors.
     */
    private fun applyRotationPolicy() {
        val locked = Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 0
        // LOCKED keeps whatever orientation the screen already has (portrait on a phone held
        // upright); it must not be PORTRAIT, which is relative to the display's natural
        // orientation and rotates virtual/secondary displays by 90 degrees.
        val target = if (locked) ActivityInfo.SCREEN_ORIENTATION_LOCKED else ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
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
