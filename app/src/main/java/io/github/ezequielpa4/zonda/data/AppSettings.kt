package io.github.ezequielpa4.zonda.data

import android.content.Context
import androidx.core.content.edit
import kotlin.math.roundToInt

enum class TempUnit { C, F }
enum class WindUnit { KMH, MS, MPH, KNOTS }
enum class HourFormat { AUTO, H24, H12 }

/** Unidades y formato de hora, para toda la app y todos los widgets. */
data class Units(val temp: TempUnit = TempUnit.C, val wind: WindUnit = WindUnit.KMH, val hour: HourFormat = HourFormat.AUTO) {
    fun temp(c: Double): Int = (if (temp == TempUnit.F) c * 9 / 5 + 32 else c).roundToInt()
    val tempSymbol get() = if (temp == TempUnit.F) "°F" else "°C"
    fun wind(kmh: Double): String = when (wind) {
        WindUnit.KMH -> "${kmh.roundToInt()} km/h"
        WindUnit.MS -> "${(kmh / 3.6).roundToInt()} m/s"
        WindUnit.MPH -> "${(kmh / 1.609344).roundToInt()} mph"
        WindUnit.KNOTS -> "${(kmh / 1.852).roundToInt()} kt"
    }
}

class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("app", Context.MODE_PRIVATE)

    var units: Units
        get() = Units(
            runCatching { TempUnit.valueOf(prefs.getString("temp", null) ?: "C") }.getOrDefault(TempUnit.C),
            runCatching { WindUnit.valueOf(prefs.getString("wind", null) ?: "KMH") }.getOrDefault(WindUnit.KMH),
            runCatching { HourFormat.valueOf(prefs.getString("hour", null) ?: "AUTO") }.getOrDefault(HourFormat.AUTO),
        )
        set(u) = prefs.edit { putString("temp", u.temp.name); putString("wind", u.wind.name); putString("hour", u.hour.name) }

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    /** El lugar elegido en el menú principal: lo usan todos los widgets y los que se coloquen después. */
    var place: Place
        get() = prefs.getString("place", null)?.let { runCatching { json.decodeFromString(Place.serializer(), it) }.getOrNull() } ?: DEFAULT_PLACE
        set(p) = prefs.edit { putString("place", json.encodeToString(Place.serializer(), p)) }

    var useLocation: Boolean
        get() = prefs.getBoolean("use_location", false)
        set(v) = prefs.edit { putBoolean("use_location", v) }
}
