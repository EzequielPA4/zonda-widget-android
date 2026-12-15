package io.github.ezequielpa4.zonda.data

/**
 * Revisa una respuesta antes de guardarla.
 * - Si la temperatura actual o la fecha no sirven, se descarta toda la respuesta.
 * - Si un dato secundario está fuera de rango, solo ese dato pasa a null ("s/d").
 */
object Validator {
    val TEMPERATURE = -90.0..60.0
    val HUMIDITY = 0.0..100.0
    val PRESSURE = 850.0..1100.0
    val WIND = 0.0..500.0
    val DEGREES = 0.0..360.0
    val VISIBILITY = 0.0..1_000_000.0
    val UV = 0.0..20.0
    val PERCENT = 0.0..100.0

    /** Margen para aceptar un dato con fecha "actual": ni del futuro lejano ni de hace más de 3 h. */
    private const val MAX_AGE_MS = 3 * 3_600_000L
    private const val MAX_FUTURE_MS = 2 * 3_600_000L

    sealed interface Result {
        data class Valid(val forecast: Forecast) : Result
        data class Invalid(val reason: Reason) : Result
    }

    enum class Reason { NO_TEMPERATURE, BAD_TIME, NO_HOURS }

    fun check(f: Forecast, now: Long): Result {
        if (!f.current.temperature.isFinite() || f.current.temperature !in TEMPERATURE) return Result.Invalid(Reason.NO_TEMPERATURE)
        if (f.current.time < now - MAX_AGE_MS || f.current.time > now + MAX_FUTURE_MS) return Result.Invalid(Reason.BAD_TIME)
        val hours = f.hours.filter { it.temperature.isFinite() && it.temperature in TEMPERATURE }.map(::clean)
        if (hours.isEmpty()) return Result.Invalid(Reason.NO_HOURS)
        val days = f.days.map {
            it.copy(max = it.max.inRange(TEMPERATURE), min = it.min.inRange(TEMPERATURE),
                precipitationProbabilityMax = it.precipitationProbabilityMax.inRange(PERCENT))
        }
        return Result.Valid(f.copy(current = clean(f.current), hours = hours, days = days))
    }

    fun clean(h: HourPoint): HourPoint = h.copy(
        apparentTemperature = h.apparentTemperature.inRange(TEMPERATURE),
        humidity = h.humidity.inRange(HUMIDITY),
        windSpeedKmh = h.windSpeedKmh.inRange(WIND),
        windGustKmh = h.windGustKmh.inRange(WIND),
        windFromDegrees = h.windFromDegrees.inRange(DEGREES),
        pressureHpa = h.pressureHpa.inRange(PRESSURE),
        dewPoint = h.dewPoint.inRange(TEMPERATURE),
        visibilityMeters = h.visibilityMeters.inRange(VISIBILITY),
        uvIndex = h.uvIndex.inRange(UV),
        precipitationProbability = h.precipitationProbability.inRange(PERCENT),
    )

    private fun Double?.inRange(r: ClosedFloatingPointRange<Double>): Double? = this?.takeIf { it.isFinite() && it in r }
}
