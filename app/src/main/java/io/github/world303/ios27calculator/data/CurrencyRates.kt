package io.github.world303.ios27calculator.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object CurrencyRates {
    private val endpoints = listOf(
        "https://open.er-api.com/v6/latest/USD",
        "https://api.exchangerate-api.com/v4/latest/USD",
    )

    /** Returns (1 USD = rate per code, updatedAtMillis) or null when offline. */
    fun fetch(): Pair<Map<String, Double>, Long>? {
        for (url in endpoints) {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android)")
                }
                try {
                    if (conn.responseCode != 200) continue
                    val text = conn.inputStream.bufferedReader().use { it.readText() }
                    val root = JSONObject(text)
                    val ratesObj = root.optJSONObject("rates") ?: continue
                    val map = HashMap<String, Double>()
                    val keys = ratesObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = ratesObj.optDouble(k, Double.NaN)
                        if (!v.isNaN() && v > 0) map[k] = v
                    }
                    if (map.isEmpty()) continue
                    val unix = root.optLong("time_last_update_unix", 0L)
                    val ts = if (unix > 0) unix * 1000L else System.currentTimeMillis()
                    return map to ts
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                // try the next endpoint
            }
        }
        return null
    }
}
