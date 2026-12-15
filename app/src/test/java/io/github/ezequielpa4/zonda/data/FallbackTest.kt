package io.github.ezequielpa4.zonda.data

import io.github.ezequielpa4.zonda.data.source.FetchError
import io.github.ezequielpa4.zonda.data.source.FetchException
import io.github.ezequielpa4.zonda.data.source.HttpResponse
import io.github.ezequielpa4.zonda.data.source.MetNorwaySource
import io.github.ezequielpa4.zonda.data.source.OpenMeteoSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La cadena de respaldo con proveedores simulados: Open-Meteo sin respuesta, lento, con error
 * y con datos absurdos; MET Norway que entra; el pronóstico guardado; y la vuelta a Open-Meteo.
 */
class FallbackTest {
    private fun res(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()
    private val place = Place.of("Córdoba", -31.41, -64.18)
    private var now = 1_797_343_200_000L + 5 * 60_000L

    /** Comportamiento de Open-Meteo que se cambia en cada prueba. */
    private var om: suspend () -> HttpResponse = { HttpResponse(200, res("open_meteo_cordoba.json"), emptyMap()) }
    private var met: suspend () -> HttpResponse = { HttpResponse(200, res("met_cordoba.json"), emptyMap()) }
    private var omCalls = 0
    private var metCalls = 0
    private val store = MemoryStore()

    private var day = 20261215
    private fun repo(metInBackground: Boolean = false, cap: Int = 72) = WeatherRepository(
        primary = OpenMeteoSource { _, _ -> omCalls++; om() },
        backup = MetNorwaySource({ _, _ -> metCalls++; met() }, "ZONDA/test", { "America/Argentina/Cordoba" }),
        store = store, clock = { now }, retryDelayMs = 1_000, timeoutMs = 25_000, metInBackground = metInBackground,
        dailyCap = cap, dayOf = { day },
    )

    private val down: suspend () -> HttpResponse = { throw FetchException(FetchError.NO_CONNECTION) }

    @Test fun openMeteoOkNeverCallsMet() = runTest {
        val out = repo().refresh(listOf(place), Trigger.MANUAL_REFRESH)
        assertEquals(Source.OPEN_METEO, out.source)
        assertEquals(1, omCalls); assertEquals(0, metCalls)
        assertTrue(out.fresh)
    }

    @Test fun noResponseRetriesOnceThenMet() = runTest {
        om = down
        val out = repo().refresh(listOf(place), Trigger.MANUAL_REFRESH)
        assertEquals(2, omCalls); assertEquals(1, metCalls)
        assertEquals(Source.MET_NORWAY, out.source)
        assertEquals(Source.MET_NORWAY, store.status.currentSource)
        assertEquals(FetchError.NO_CONNECTION, store.status.lastError)
    }

    @Test fun tooSlowCountsAsTimeoutThenMet() = runTest {
        om = { delay(60_000); HttpResponse(200, res("open_meteo_cordoba.json"), emptyMap()) }
        val out = repo().refresh(listOf(place), Trigger.APP_OPEN)
        assertEquals(Source.MET_NORWAY, out.source)
        assertEquals(FetchError.TIMEOUT, store.status.lastError)
    }

    @Test fun serverErrorThenMet() = runTest {
        om = { HttpResponse(500, "{\"error\":true}", emptyMap()) }
        assertEquals(Source.MET_NORWAY, repo().refresh(listOf(place), Trigger.MANUAL_REFRESH).source)
        assertEquals(FetchError.SERVER_ERROR, store.status.lastError)
    }

    @Test fun absurdDataThenMet() = runTest {
        om = { HttpResponse(200, res("open_meteo_cordoba.json").replace("\"temperature_2m\":26.6", "\"temperature_2m\":260.6"), emptyMap()) }
        assertEquals(Source.MET_NORWAY, repo().refresh(listOf(place), Trigger.MANUAL_REFRESH).source)
        assertEquals(FetchError.BAD_DATA, store.status.lastError)
        om = { HttpResponse(200, "<html>mantenimiento</html>", emptyMap()) }
        assertEquals(Source.MET_NORWAY, repo().refresh(listOf(place), Trigger.MANUAL_REFRESH).source)
    }

    @Test fun backgroundDoesNotUseMetWhileSwitchIsOff() = runTest {
        om = down
        repo().refresh(listOf(place), Trigger.BACKGROUND)
        assertEquals(0, metCalls)
        // Con el interruptor encendido, sí.
        repo(metInBackground = true).refresh(listOf(place), Trigger.BACKGROUND)
        assertEquals(1, metCalls)
    }

    @Test fun nothingRespondsUsesSavedForecastForTheRightHour() = runTest {
        repo().refresh(listOf(place), Trigger.MANUAL_REFRESH)   // guarda 72 h de Open-Meteo
        om = down; met = down
        now += 5 * 3_600_000L                                    // cinco horas después, sin red
        val out = repo().refresh(listOf(place), Trigger.MANUAL_REFRESH)
        assertFalse(out.fresh)
        assertEquals(Source.SAVED_FORECAST, out.source)
        val shown = out.shown.getValue(place.key)
        assertEquals(Source.SAVED_FORECAST, shown.source)
        assertTrue(shown.current.time <= now && now - shown.current.time < 3_600_000L)
        assertEquals(1, store.status.consecutiveFailures)
    }

    @Test fun nothingSavedAndNothingRespondsGivesEmptyButNoCrash() = runTest {
        om = down; met = down
        val out = repo().refresh(listOf(place), Trigger.MANUAL_REFRESH)
        assertTrue(out.shown.isEmpty()); assertNull(out.source)
        assertEquals(FetchError.NO_CONNECTION, store.status.lastError)
    }

    @Test fun whenOpenMeteoComesBackItIsUsedAgain() = runTest {
        om = down
        assertEquals(Source.MET_NORWAY, repo().refresh(listOf(place), Trigger.MANUAL_REFRESH).source)
        om = { HttpResponse(200, res("open_meteo_cordoba.json"), emptyMap()) }
        val out = repo().refresh(listOf(place), Trigger.MANUAL_REFRESH)
        assertEquals(Source.OPEN_METEO, out.source)
        assertEquals(Source.OPEN_METEO, store.status.currentSource)
        assertNull(store.status.lastError)
    }

    @Test fun sameCityTwiceIsOneQuery() = runTest {
        repo().refresh(listOf(place, place.copy(name = "Córdoba capital")), Trigger.MANUAL_REFRESH)
        assertEquals(1, omCalls)
        assertNotNull(store.forecasts[place.key])
    }

    @Test fun savedForecastPrefersFreshData() {
        val f = Forecast(place, Source.OPEN_METEO, now, "UTC",
            HourPoint(now, 20.0, Condition.CLEAR), listOf(HourPoint(now, 20.0, Condition.CLEAR)), emptyList())
        assertEquals(Source.OPEN_METEO, WeatherRepository.savedForHour(f, now + 30 * 60_000L).source)
    }

    @Test fun dailyCapStopsCallingAndShowsSavedData() = runTest {
        val r = repo(cap = 3)
        r.refresh(listOf(place), Trigger.MANUAL_REFRESH)          // 1 consulta
        om = down; met = down
        r.refresh(listOf(place), Trigger.MANUAL_REFRESH)          // llega al tope en el reintento
        assertEquals(3, store.status.callsToday)
        val before = omCalls + metCalls
        val out = r.refresh(listOf(place), Trigger.MANUAL_REFRESH)
        assertEquals(before, omCalls + metCalls)                  // no sale a internet
        assertTrue(out.shown.isNotEmpty())                        // muestra lo guardado
        assertNull(out.error)
        assertEquals(1, store.status.capHits)
    }

    @Test fun dailyCapResetsNextDay() = runTest {
        store.status = UpdateStatus(callsDay = 20261215, callsToday = 72)
        repo().refresh(listOf(place), Trigger.BACKGROUND)
        assertEquals(0, omCalls)
        day = 20261216
        repo().refresh(listOf(place), Trigger.BACKGROUND)
        assertEquals(1, omCalls)
        assertEquals(1, store.status.callsToday)
    }
}
