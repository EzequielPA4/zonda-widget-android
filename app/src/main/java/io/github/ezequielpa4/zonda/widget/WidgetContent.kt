package io.github.ezequielpa4.zonda.widget

import android.content.Context
import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.astro.Moon
import io.github.ezequielpa4.zonda.astro.Sun
import io.github.ezequielpa4.zonda.data.Condition
import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.Place
import io.github.ezequielpa4.zonda.data.Units
import io.github.ezequielpa4.zonda.data.Source
import io.github.ezequielpa4.zonda.data.WeatherConfig
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** Todos los textos del widget, ya armados. Los tamaños eligen cuáles mostrar. */
data class WidgetContent(
    val dateShort: String,
    val dateLong: String,
    val temp: String,
    val tempShort: String,
    val condition: Condition,
    val night: Boolean,
    val conditionText: String,
    /** Condición, o "Dato de hace 3 h", o "Pronóstico". */
    val state: String,
    val hiLo: String,
    val place: String,
    val placeLine: String,
    val facts: List<Pair<String, String>>,
    val sunTitle: String,
    val rise: String,
    val set: String,
    val today: Sun.Day,
    val moonLit: Double,
    val moonLitOnRight: Boolean,
    val moonPercent: String,
    val moonPhase: String,
    val moonFull: String,
    val moonRise: String,
    val moonSet: String,
    val describeSky: String,
    val describeSun: String,
    val describeMoon: String,
) {
    companion object {
        private val FROM = arrayOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        /** Flecha hacia donde va el viento (viene del norte → apunta al sur). */
        private val TO = arrayOf("↓", "↙", "←", "↖", "↑", "↗", "→", "↘")
        private val ES = Locale.forLanguageTag("es-AR")

        fun build(context: Context, place: Place, f: Forecast?, now: Long, is24h: Boolean, units: Units = Units()): WidgetContent {
            val sd = context.getString(R.string.no_data)
            val zone = f?.zoneId?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
            val phone = ZoneId.systemDefault()
            val today = Sun.today(now, place.latitude, place.longitude, zone)
            val night = !today.isDay(now)
            fun cap(s: String) = s.replaceFirstChar { it.titlecase(ES) }
            val nowPhone = Instant.ofEpochMilli(now).atZone(phone)
            val dateShort = cap(DateTimeFormatter.ofPattern("EEE d MMM", ES).format(nowPhone).replace(".", ""))
            val dateLong = cap(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", ES).format(nowPhone))
            val clock = DateTimeFormatter.ofPattern(if (is24h) "H:mm" else "h:mm", ES)
            fun time(ms: Long?) = ms?.let { clock.format(Instant.ofEpochMilli(it).atZone(zone)) } ?: sd
            fun deg(v: Double?) = v?.let { "${units.temp(it)}°" } ?: sd
            fun pct(v: Double?) = v?.let { "${it.roundToInt()} %" } ?: sd

            val cur = f?.current
            val day = f?.days?.lastOrNull { it.date <= now } ?: f?.days?.firstOrNull()
            val hiLo = if (day != null) "${deg(day.max)} / ${deg(day.min)}" else sd
            val condition = cur?.condition ?: Condition.UNKNOWN
            val condText = if (cur == null) context.getString(R.string.widget_waiting) else context.getString(condition.label)
            val age = f?.let { now - it.fetchedAt } ?: 0L
            val state = when {
                f == null -> condText
                age > WeatherConfig.SHOW_AGE_AFTER_MS -> context.getString(R.string.widget_age_hours, (age / 3_600_000L).toInt())
                f.source == Source.SAVED_FORECAST -> context.getString(R.string.widget_forecast_short, condText)
                else -> condText
            }
            val way = cur?.windFromDegrees?.let { ((it / 45).roundToInt()) % 8 }
            val wind = cur?.windSpeedKmh?.let { units.wind(it) + (way?.let { w -> " " + TO[w] } ?: "") } ?: sd
            val vis = cur?.visibilityMeters?.let { m ->
                val km = m / 1000
                when { km >= 10 -> "+10 km"; km < 1 -> String.format(ES, "%.1f km", km); else -> "${km.roundToInt()} km" }
            } ?: sd
            val uv = cur?.uvIndex?.roundToInt()?.let { "$it · " + context.getString(uvWord(it)) } ?: sd
            val facts = listOf(
                context.getString(R.string.fact_wind) + (way?.let { " " + FROM[it] } ?: "") to wind,
                context.getString(R.string.fact_humidity) to pct(cur?.humidity),
                context.getString(R.string.fact_feels) to deg(cur?.apparentTemperature),
                context.getString(R.string.fact_visibility) to vis,
                context.getString(R.string.fact_uv) to uv,
                context.getString(R.string.fact_pressure) to (cur?.pressureHpa?.let { "${it.roundToInt()} hPa" } ?: sd),
                context.getString(R.string.fact_dew) to deg(cur?.dewPoint),
                context.getString(R.string.fact_rain_today) to pct(day?.precipitationProbabilityMax),
            )
            val len = today.lengthMinutes
            val sunTitle = if (len != null) context.getString(R.string.sun_title, (len / 60).toInt(), (len % 60).toInt()) else context.getString(R.string.sun_title_none)

            val moon = Moon.state(now, zone)
            val (mRise, mSet) = Moon.riseSet(today.start, place.latitude, place.longitude)
            val phase = context.getString(when (moon.phase) {
                Moon.Phase.NEW -> R.string.moon_new
                Moon.Phase.FULL -> R.string.moon_full
                else -> if (moon.waxing) R.string.moon_waxing else R.string.moon_waning
            })
            val fullDay = DateTimeFormatter.ofPattern("d MMM", ES).format(Instant.ofEpochMilli(moon.nextFull).atZone(zone)).replace(".", "")
            val temp = cur?.let { "${units.temp(it.temperature)}${units.tempSymbol}" } ?: "--°"
            val percent = "${(moon.lit * 100).roundToInt()} %"
            return WidgetContent(
                dateShort = dateShort, dateLong = dateLong,
                temp = temp, tempShort = cur?.let { "${units.temp(it.temperature)}°" } ?: "--°",
                condition = condition, night = night, conditionText = condText, state = state,
                hiLo = hiLo, place = place.name, placeLine = "${place.name} · $hiLo",
                facts = facts, sunTitle = sunTitle, rise = time(today.rise), set = time(today.set), today = today,
                moonLit = moon.lit,
                // En el sur la creciente se ilumina a la izquierda.
                moonLitOnRight = (place.latitude >= 0) == moon.waxing,
                moonPercent = percent, moonPhase = phase,
                moonFull = context.getString(R.string.moon_full_on, fullDay),
                moonRise = time(mRise), moonSet = time(mSet),
                describeSky = "$condText, $temp",
                describeSun = context.getString(if (today.isDay(now)) R.string.sun_up else R.string.sun_down),
                describeMoon = context.getString(R.string.moon_describe, phase, percent),
            )
        }

        private fun uvWord(v: Int) = when {
            v < 3 -> R.string.uv_low; v < 6 -> R.string.uv_moderate; v < 8 -> R.string.uv_high
            v < 11 -> R.string.uv_very_high; else -> R.string.uv_extreme
        }
    }
}
