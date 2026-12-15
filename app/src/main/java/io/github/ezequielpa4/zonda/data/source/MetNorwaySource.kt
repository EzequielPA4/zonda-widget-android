package io.github.ezequielpa4.zonda.data.source

import io.github.ezequielpa4.zonda.data.Condition
import io.github.ezequielpa4.zonda.data.DayPoint
import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.HourPoint
import io.github.ezequielpa4.zonda.data.Place
import io.github.ezequielpa4.zonda.data.Source
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.ZoneId

/**
 * MET Norway (Locationforecast 2.0, "complete"). Respaldo cuando Open-Meteo falla.
 * Términos: User-Agent que identifique la app, como mucho 4 decimales, respetar Expires,
 * atribución, y no bajar datos mientras la app no está en uso (ver [WeatherConfig]).
 *
 * No da visibilidad; ráfagas y probabilidad de lluvia faltan fuera del norte de Europa.
 * Lo que falta queda en null ("s/d"). El UV es con cielo despejado.
 * Pide un lugar por consulta.
 */
class MetNorwaySource(
    private val http: HttpClient,
    private val userAgent: String,
    /** Zona horaria del lugar, para armar máxima y mínima por día. MET responde en UTC. */
    private val zoneFor: (Place) -> String,
) : WeatherSource {

    /** Lo que devolvió MET Norway la última vez por lugar, para respetar Expires. */
    data class Cached(val forecast: Forecast, val expiresAt: Long)
    private val cache = mutableMapOf<String, Cached>()

    override suspend fun fetch(places: List<Place>, now: Long): List<Forecast> = places.map { place ->
        cache[place.key]?.takeIf { now < it.expiresAt }?.let { return@map it.forecast }
        val res = http.get(url(place), mapOf("User-Agent" to userAgent)).requireOk()
        val f = parse(res.body, place, now)
        val expires = res.headers["expires"]?.let(::parseHttpDate) ?: (now + 30 * 60_000L)
        cache[place.key] = Cached(f, expires)
        f
    }

    internal fun url(p: Place): String {
        fun fmt(v: Double) = "%.2f".format(java.util.Locale.ROOT, v)
        return "https://api.met.no/weatherapi/locationforecast/2.0/complete?lat=${fmt(p.latitude)}&lon=${fmt(p.longitude)}"
    }

    internal fun parse(body: String, place: Place, now: Long): Forecast {
        try {
            val zone = zoneFor(place)
            val series = Json.parseToJsonElement(body).jsonObject["properties"]!!.jsonObject["timeseries"]!!.jsonArray
            val until = now + 72 * 3_600_000L
            val points = series.mapNotNull { el ->
                val o = el.jsonObject
                val t = Instant.parse(o["time"]!!.jsonPrimitive.content).toEpochMilli()
                if (t > until) return@mapNotNull null
                val data = o["data"]!!.jsonObject
                val d = data["instant"]!!.jsonObject["details"]!!.jsonObject
                val temp = d.num("air_temperature") ?: return@mapNotNull null
                val next = (data["next_1_hours"] ?: data["next_6_hours"])?.jsonObject
                val symbol = next?.get("summary")?.jsonObject?.get("symbol_code")?.jsonPrimitive?.contentOrNull
                val wind = d.num("wind_speed")?.times(3.6)
                val gust = d.num("wind_speed_of_gust")?.times(3.6)
                HourPoint(
                    time = t, temperature = temp,
                    condition = Condition.withWind(Condition.fromMetSymbol(symbol), wind, gust),
                    apparentTemperature = d.num("apparent_air_temperature"),
                    humidity = d.num("relative_humidity"), windSpeedKmh = wind, windGustKmh = gust,
                    windFromDegrees = d.num("wind_from_direction"), pressureHpa = d.num("air_pressure_at_sea_level"),
                    dewPoint = d.num("dew_point_temperature"),
                    uvIndex = d.num("ultraviolet_index_clear_sky"), uvIsClearSky = true,
                    precipitationProbability = next?.get("details")?.jsonObject?.num("probability_of_precipitation"),
                )
            }
            if (points.isEmpty()) throw FetchException(FetchError.BAD_DATA)
            val current = points.lastOrNull { it.time <= now } ?: points.first()
            val z = ZoneId.of(zone)
            val days = points.groupBy { Instant.ofEpochMilli(it.time).atZone(z).toLocalDate() }.map { (date, list) ->
                DayPoint(
                    date = date.atStartOfDay(z).toInstant().toEpochMilli(),
                    max = list.maxOf { it.temperature }, min = list.minOf { it.temperature },
                    precipitationProbabilityMax = list.mapNotNull { it.precipitationProbability }.maxOrNull(),
                )
            }
            return Forecast(place, Source.MET_NORWAY, now, zone, current, points, days)
        } catch (e: FetchException) {
            throw e
        } catch (e: Exception) {
            throw FetchException(FetchError.BAD_DATA, e)
        }
    }

    private fun JsonObject.num(k: String) = this[k]?.jsonPrimitive?.doubleOrNull

    private fun parseHttpDate(s: String): Long? = try {
        java.time.ZonedDateTime.parse(s, java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
    } catch (_: Exception) { null }
}
