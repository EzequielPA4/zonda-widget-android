package io.github.ezequielpa4.zonda.data

import androidx.annotation.StringRes
import io.github.ezequielpa4.zonda.R

/**
 * Condiciones que muestra ZONDA. Cada una tiene su ícono de la familia propia y su texto en español.
 * El orden importa: cuanto más abajo, más importante (sirve para decidir qué mostrar).
 */
enum class Condition(@param:StringRes val label: Int, val hasNightVariant: Boolean = false) {
    UNKNOWN(R.string.cond_unknown),
    CLEAR(R.string.cond_clear, true),
    MOSTLY_CLEAR(R.string.cond_mostly_clear, true),
    PARTLY_CLOUDY(R.string.cond_partly_cloudy, true),
    CLOUDY(R.string.cond_cloudy),
    STRONG_WIND(R.string.cond_strong_wind),
    FOG(R.string.cond_fog),
    DRIZZLE(R.string.cond_drizzle),
    RAIN(R.string.cond_rain),
    SHOWERS(R.string.cond_showers, true),
    HEAVY_RAIN(R.string.cond_heavy_rain),
    FREEZING_RAIN(R.string.cond_freezing_rain),
    SNOW(R.string.cond_snow),
    THUNDERSTORM(R.string.cond_thunderstorm),
    THUNDERSTORM_HAIL(R.string.cond_thunderstorm_hail);

    companion object {
        /** Viento medio desde el que se muestra "viento fuerte" (Beaufort 6). */
        const val STRONG_WIND_KMH = 40.0
        /** Ráfagas desde las que se muestra "viento fuerte". */
        const val STRONG_GUST_KMH = 60.0

        /** Códigos WMO que usa Open-Meteo. Un código desconocido da UNKNOWN, nunca un vacío. */
        fun fromWmo(code: Int?): Condition = when (code) {
            0 -> CLEAR
            1 -> MOSTLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57, 66, 67 -> FREEZING_RAIN
            61, 63 -> RAIN
            65 -> HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            80, 81 -> SHOWERS
            82 -> HEAVY_RAIN
            95 -> THUNDERSTORM
            96, 99 -> THUNDERSTORM_HAIL
            else -> UNKNOWN
        }

        /**
         * Códigos de símbolo de MET Norway, como "rainshowers_day" o "heavysleetandthunder".
         * Se quita el sufijo _day, _night o _polartwilight antes de comparar.
         */
        fun fromMetSymbol(symbol: String?): Condition {
            if (symbol.isNullOrBlank()) return UNKNOWN
            val s = symbol.substringBefore('_')
            return when {
                s.contains("thunder") && (s.contains("sleet") || s.contains("snow")) -> THUNDERSTORM_HAIL
                s.contains("thunder") -> THUNDERSTORM
                s == "clearsky" -> CLEAR
                s == "fair" -> MOSTLY_CLEAR
                s == "partlycloudy" -> PARTLY_CLOUDY
                s == "cloudy" -> CLOUDY
                s == "fog" -> FOG
                s.contains("sleet") -> FREEZING_RAIN
                s.contains("snow") -> SNOW
                s == "heavyrain" || s == "heavyrainshowers" -> HEAVY_RAIN
                s.contains("rainshowers") -> SHOWERS
                s == "lightrain" -> DRIZZLE
                s.contains("rain") -> RAIN
                else -> UNKNOWN
            }
        }

        /**
         * Viento fuerte solo reemplaza a despejado o nubes. Nunca tapa niebla, lluvia, nieve ni tormenta.
         */
        fun withWind(base: Condition, windKmh: Double?, gustKmh: Double?): Condition {
            val windy = (windKmh ?: 0.0) >= STRONG_WIND_KMH || (gustKmh ?: 0.0) >= STRONG_GUST_KMH
            val calmSky = base == CLEAR || base == MOSTLY_CLEAR || base == PARTLY_CLOUDY || base == CLOUDY
            return if (windy && calmSky) STRONG_WIND else base
        }
    }
}
