package io.github.ezequielpa4.zonda.data.source

import io.github.ezequielpa4.zonda.data.Condition
import io.github.ezequielpa4.zonda.data.DayPoint
import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.HourPoint
import io.github.ezequielpa4.zonda.data.Place
import io.github.ezequielpa4.zonda.data.Source
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.contentOrNull

/**
 * Open-Meteo, la fuente principal. Sin clave, uso no comercial. Pide siempre °C y km/h:
 * la conversión a otras unidades se hace al mostrar.
 * Varios lugares van en una sola consulta (coordenadas separadas por comas).
 */
class OpenMeteoSource(private val http: HttpClient) : WeatherSource {

    override suspend fun fetch(places: List<Place>, now: Long): List<Forecast> {
        require(places.isNotEmpty())
        val body = http.get(url(places), emptyMap()).requireOk().body
        val root = try { Json.parseToJsonElement(body) } catch (e: Exception) { throw FetchException(FetchError.BAD_DATA, e) }
        val items: List<JsonElement> = if (root is JsonArray) root else listOf(root)
        if (items.size != places.size) throw FetchException(FetchError.BAD_DATA)
        return items.mapIndexed { i, el -> parse(el.jsonObject, places[i], now) }
    }

    internal fun url(places: List<Place>): String {
        fun fmt(v: Double) = "%.2f".format(java.util.Locale.ROOT, v)
        return "https://api.open-meteo.com/v1/forecast" +
            "?latitude=" + places.joinToString(",") { fmt(it.latitude) } +
            "&longitude=" + places.joinToString(",") { fmt(it.longitude) } +
            "&current=" + CURRENT.joinToString(",") +
            "&hourly=" + HOURLY.joinToString(",") +
            "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&forecast_hours=72&forecast_days=4&past_hours=1" +
            "&timezone=auto&timeformat=unixtime&wind_speed_unit=kmh&temperature_unit=celsius"
    }

    internal fun parse(o: JsonObject, place: Place, now: Long): Forecast {
        try {
            val zone = o["timezone"]?.jsonPrimitive?.contentOrNull ?: "UTC"
            val c = o["current"]!!.jsonObject
            val visUnit = o["hourly_units"]?.jsonObject?.get("visibility")?.jsonPrimitive?.contentOrNull
            val meters = if (visUnit == "ft") 0.3048 else 1.0
            val current = HourPoint(
                time = c.long("time")!! * 1000,
                temperature = c.double("temperature_2m") ?: Double.NaN,
                condition = Condition.withWind(Condition.fromWmo(c.int("weather_code")), c.double("wind_speed_10m"), c.double("wind_gusts_10m")),
                apparentTemperature = c.double("apparent_temperature"),
                humidity = c.double("relative_humidity_2m"),
                windSpeedKmh = c.double("wind_speed_10m"),
                windGustKmh = c.double("wind_gusts_10m"),
                windFromDegrees = c.double("wind_direction_10m"),
                pressureHpa = c.double("pressure_msl"),
                dewPoint = c.double("dew_point_2m"),
                visibilityMeters = c.double("visibility")?.times(meters),
                uvIndex = c.double("uv_index"),
            )
            val h = o["hourly"]!!.jsonObject
            val times = h.array("time")
            val hours = times.indices.mapNotNull { i ->
                val t = times[i].jsonPrimitive.longOrNull ?: return@mapNotNull null
                val temp = h.at("temperature_2m", i) ?: return@mapNotNull null
                HourPoint(
                    time = t * 1000, temperature = temp,
                    condition = Condition.withWind(Condition.fromWmo(h.at("weather_code", i)?.toInt()), h.at("wind_speed_10m", i), h.at("wind_gusts_10m", i)),
                    apparentTemperature = h.at("apparent_temperature", i), humidity = h.at("relative_humidity_2m", i),
                    windSpeedKmh = h.at("wind_speed_10m", i), windGustKmh = h.at("wind_gusts_10m", i),
                    windFromDegrees = h.at("wind_direction_10m", i), pressureHpa = h.at("pressure_msl", i),
                    dewPoint = h.at("dew_point_2m", i), visibilityMeters = h.at("visibility", i)?.times(meters),
                    uvIndex = h.at("uv_index", i), precipitationProbability = h.at("precipitation_probability", i),
                )
            }
            val d = o["daily"]!!.jsonObject
            val days = d.array("time").indices.mapNotNull { i ->
                val t = d.array("time")[i].jsonPrimitive.longOrNull ?: return@mapNotNull null
                DayPoint(t * 1000, d.at("temperature_2m_max", i), d.at("temperature_2m_min", i), d.at("precipitation_probability_max", i))
            }
            // La probabilidad de lluvia de la hora actual sale del pronóstico por hora.
            val currentRain = hours.lastOrNull { it.time <= current.time }?.precipitationProbability
            return Forecast(place, Source.OPEN_METEO, now, zone, current.copy(precipitationProbability = currentRain), hours, days)
        } catch (e: FetchException) {
            throw e
        } catch (e: Exception) {
            throw FetchException(FetchError.BAD_DATA, e)
        }
    }

    private fun JsonObject.double(k: String) = this[k]?.jsonPrimitive?.doubleOrNull
    private fun JsonObject.long(k: String) = this[k]?.jsonPrimitive?.longOrNull
    private fun JsonObject.int(k: String) = this[k]?.jsonPrimitive?.intOrNull
    private fun JsonObject.array(k: String): JsonArray = this[k]?.jsonArray ?: JsonArray(emptyList())
    private fun JsonObject.at(k: String, i: Int): Double? = (this[k] as? JsonArray)?.getOrNull(i)?.jsonPrimitive?.doubleOrNull

    companion object {
        val CURRENT = listOf(
            "temperature_2m", "relative_humidity_2m", "apparent_temperature", "weather_code", "wind_speed_10m",
            "wind_direction_10m", "wind_gusts_10m", "pressure_msl", "dew_point_2m", "visibility", "uv_index",
        )
        val HOURLY = listOf(
            "temperature_2m", "weather_code", "relative_humidity_2m", "apparent_temperature", "wind_speed_10m",
            "wind_direction_10m", "wind_gusts_10m", "pressure_msl", "dew_point_2m", "visibility", "uv_index",
            "precipitation_probability",
        )
    }
}
