package io.github.ezequielpa4.zonda.data

import kotlinx.serialization.Serializable

/** Un lugar con coordenadas redondeadas a dos decimales (unos 1,1 km), como pide la privacidad. */
@Serializable
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Provincia o estado, solo para mostrar en la app. */
    val region: String? = null,
    val country: String? = null,
) {
    /** Clave para agrupar widgets que muestran el mismo lugar en una sola consulta. */
    val key: String get() = "%.2f,%.2f".format(java.util.Locale.ROOT, latitude, longitude)

    companion object {
        fun round(v: Double): Double = Math.round(v * 100.0) / 100.0
        fun of(name: String, lat: Double, lon: Double, region: String? = null, country: String? = null) =
            Place(name, round(lat), round(lon), region, country)
    }
}

/** De dónde salió un dato. */
@Serializable
enum class Source { OPEN_METEO, MET_NORWAY, SAVED_FORECAST }

/** Una hora del pronóstico. Los datos que un proveedor no da quedan en null y se muestran como "s/d". */
@Serializable
data class HourPoint(
    val time: Long,
    val temperature: Double,
    val condition: Condition,
    val apparentTemperature: Double? = null,
    val humidity: Double? = null,
    val windSpeedKmh: Double? = null,
    val windGustKmh: Double? = null,
    val windFromDegrees: Double? = null,
    val pressureHpa: Double? = null,
    val dewPoint: Double? = null,
    val visibilityMeters: Double? = null,
    val uvIndex: Double? = null,
    /** true cuando el UV es con cielo despejado (MET Norway), no el real. */
    val uvIsClearSky: Boolean = false,
    val precipitationProbability: Double? = null,
)

/** Un día: máxima, mínima y lluvia. Amanecer y anochecer se calculan en el teléfono. */
@Serializable
data class DayPoint(
    /** Medianoche local del día, en milisegundos UTC. */
    val date: Long,
    val max: Double?,
    val min: Double?,
    val precipitationProbabilityMax: Double?,
)

/** Una respuesta completa y validada de un proveedor, lista para guardar. */
@Serializable
data class Forecast(
    val place: Place,
    val source: Source,
    val fetchedAt: Long,
    /** Zona horaria del lugar, para el sol y la luna en hora local. */
    val zoneId: String,
    val current: HourPoint,
    val hours: List<HourPoint>,
    val days: List<DayPoint>,
)
