package io.github.world303.ios27calculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.world303.ios27calculator.calc.CalculatorState
import io.github.world303.ios27calculator.calc.Currency
import io.github.world303.ios27calculator.data.AppStore
import io.github.world303.ios27calculator.data.CurrencyRates
import io.github.world303.ios27calculator.ui.CalculatorApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val store = AppStore(applicationContext)
        store.loadCurrencyCache()
        val calcState = CalculatorState(store)

        setContent {
            val dark = isSystemInDarkTheme()
            LaunchedEffect(Unit) {
                val fetched = withContext(Dispatchers.IO) { CurrencyRates.fetch() }
                if (fetched != null) {
                    store.saveCurrencyCache(fetched.first, fetched.second)
                    Currency.setRates(fetched.first, fetched.second)
                }
            }
            GlasmioTheme(isDark = dark) {
                CalculatorApp(store = store, calcState = calcState)
            }
        }
    }
}
