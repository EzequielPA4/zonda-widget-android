package io.github.ezequielpa4.zonda.data

import io.github.ezequielpa4.zonda.data.source.FetchError
import io.github.ezequielpa4.zonda.data.source.FetchException
import io.github.ezequielpa4.zonda.data.source.WeatherSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.TimeoutCancellationException

/**
 * La cadena de respaldo:
 * 1. Open-Meteo; si falla, una espera corta y un reintento.
 * 2. MET Norway, en la misma actualización (en segundo plano solo si [WeatherConfig.MET_NORWAY_IN_BACKGROUND]).
 * 3. El pronóstico guardado, para la hora que corresponde.
 * Cada vez se empieza por Open-Meteo, así que cuando vuelve se usa solo.
 */
class WeatherRepository(
    private val primary: WeatherSource,
    private val backup: WeatherSource,
    private val store: Store,
    private val clock: () -> Long = System::currentTimeMillis,
    private val retryDelayMs: Long = WeatherConfig.RETRY_DELAY_MS,
    private val timeoutMs: Long = WeatherConfig.REQUEST_TIMEOUT_MS,
    private val metInBackground: Boolean = WeatherConfig.MET_NORWAY_IN_BACKGROUND,
    private val dailyCap: Int = WeatherConfig.DAILY_CALL_CAP,
    /** Día local del teléfono como número aaaammdd. */
    private val dayOf: (Long) -> Int = { t -> java.time.Instant.ofEpochMilli(t).atZone(java.time.ZoneId.systemDefault()).toLocalDate().let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth } },
) {
    private var calls = 0
    /** Resultado por lugar: lo que hay que mostrar y si es dato nuevo. */
    data class Outcome(val shown: Map<String, Forecast>, val source: Source?, val fresh: Boolean, val error: FetchError?)

    suspend fun refresh(places: List<Place>, trigger: Trigger): Outcome {
        val unique = places.distinctBy { it.key }
        val now = clock()
        var status = store.loadStatus()
        status = status.copy(
            lastAttemptAt = now, runsTotal = status.runsTotal + 1,
            runsBackground = status.runsBackground + if (trigger == Trigger.BACKGROUND) 1 else 0,
        )
        if (unique.isEmpty()) { store.saveStatus(status); return Outcome(emptyMap(), status.currentSource, false, null) }
        val day = dayOf(now)
        if (status.callsDay != day) status = status.copy(callsDay = day, callsToday = 0)
        calls = status.callsToday
        // Tope diario alcanzado: se muestra lo guardado, nunca un error.
        if (calls >= dailyCap) {
            status = status.copy(capHits = status.capHits + 1)
            store.saveStatus(status)
            val shown = savedFor(unique, now)
            return Outcome(shown, shown.values.firstOrNull()?.source ?: status.currentSource, false, null)
        }

        var error: FetchError? = null
        var errorSource: Source? = null
        var got: List<Forecast>? = null

        for (attempt in 0..1) {
            if (attempt == 1) { if (calls >= dailyCap) break; delay(retryDelayMs) }
            when (val r = tryFetch(primary, unique, now)) {
                is Try.Ok -> { got = r.list; break }
                is Try.Fail -> { error = r.error; errorSource = Source.OPEN_METEO }
            }
        }
        val metAllowed = trigger != Trigger.BACKGROUND || metInBackground
        if (got == null && metAllowed && calls < dailyCap) {
            when (val r = tryFetch(backup, unique, now)) {
                is Try.Ok -> got = r.list
                is Try.Fail -> { error = r.error; errorSource = Source.MET_NORWAY }
            }
        }

        status = status.copy(callsToday = calls)
        if (got != null) {
            got.forEach { f ->
                // Un dato de respaldo no pisa el pronóstico largo de Open-Meteo si este sigue vigente:
                // se guarda igual, porque es el más nuevo, pero cada uno con su fuente.
                store.saveForecast(f)
            }
            val src = got.first().source
            store.saveStatus(status.copy(
                lastSuccessAt = now, currentSource = src, consecutiveFailures = 0, runsOk = status.runsOk + 1,
                lastError = if (src == Source.OPEN_METEO) null else error,
                lastErrorAt = if (src == Source.OPEN_METEO) status.lastErrorAt else now,
                lastErrorSource = if (src == Source.OPEN_METEO) status.lastErrorSource else errorSource,
            ))
            return Outcome(got.associateBy { it.place.key }, src, true, if (src == Source.OPEN_METEO) null else error)
        }

        // Ninguna fuente respondió: se avanza con lo guardado.
        val shown = savedFor(unique, now)
        store.saveStatus(status.copy(
            lastError = error, lastErrorAt = now, lastErrorSource = errorSource,
            consecutiveFailures = status.consecutiveFailures + 1,
            currentSource = shown.values.firstOrNull()?.source ?: status.currentSource,
        ))
        return Outcome(shown, if (shown.isNotEmpty()) Source.SAVED_FORECAST else null, false, error)
    }

    private fun savedFor(places: List<Place>, now: Long): Map<String, Forecast> =
        places.mapNotNull { p -> store.loadForecast(p.key)?.let { savedForHour(it, now) }?.let { p.key to it } }.toMap()

    /** Lo guardado, sin red: para dibujar el widget en cualquier momento. */
    fun cached(place: Place): Forecast? = store.loadForecast(place.key)?.let { savedForHour(it, clock()) }

    private sealed interface Try {
        data class Ok(val list: List<Forecast>) : Try
        data class Fail(val error: FetchError) : Try
    }

    private suspend fun tryFetch(source: WeatherSource, places: List<Place>, now: Long): Try = try {
        calls++
        val list = withTimeout(timeoutMs) { source.fetch(places, now) }
        val valid = list.map { f ->
            when (val v = Validator.check(f, now)) {
                is Validator.Result.Valid -> v.forecast
                is Validator.Result.Invalid -> return Try.Fail(FetchError.BAD_DATA)
            }
        }
        Try.Ok(valid)
    } catch (e: TimeoutCancellationException) {
        Try.Fail(FetchError.TIMEOUT)
    } catch (e: FetchException) {
        Try.Fail(e.kind)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Try.Fail(FetchError.BAD_DATA)
    }

    companion object {
        /**
         * Si el dato guardado tiene más de una hora, se usa la hora del pronóstico que corresponde a ahora,
         * marcada como pronóstico. Pasadas las 72 h se sigue mostrando el último, viejo pero no en blanco.
         */
        fun savedForHour(f: Forecast, now: Long): Forecast {
            if (now - f.current.time < 3_600_000L) return f
            val hour = f.hours.lastOrNull { it.time <= now } ?: return f
            if (now - hour.time > 3_600_000L) return f
            return f.copy(source = Source.SAVED_FORECAST, current = hour)
        }
    }
}
