package io.github.ezequielpa4.zonda.data

import io.github.ezequielpa4.zonda.data.source.FetchError
import io.github.ezequielpa4.zonda.data.source.FetchException
import io.github.ezequielpa4.zonda.data.source.HttpResponse
import io.github.ezequielpa4.zonda.data.source.MetNorwaySource
import io.github.ezequielpa4.zonda.data.source.OpenMeteoSource
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Lee respuestas reales guardadas el 15/12/2026 para Córdoba. */
class ParseTest {
    private fun res(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()
    private val place = Place.of("Córdoba", -31.41, -64.18)
    private val now = 1_797_343_200_000L + 5 * 60_000L

    @Test fun openMeteoFullResponse() {
        val f = OpenMeteoSource { _, _ -> HttpResponse(200, "", emptyMap()) }
            .parse(Json.parseToJsonElement(res("open_meteo_cordoba.json")).jsonObject, place, now)
        assertEquals(Source.OPEN_METEO, f.source)
        assertEquals("America/Argentina/Cordoba", f.zoneId)
        assertEquals(26.6, f.current.temperature, 0.0)
        assertEquals(Condition.CLEAR, f.current.condition)
        assertEquals(48.0, f.current.humidity!!, 0.0)
        assertEquals(1014.4, f.current.pressureHpa!!, 0.0)
        assertTrue(f.hours.size >= 72)
        assertEquals(4, f.days.size)
        assertTrue(Validator.check(f, now) is Validator.Result.Valid)
    }

    @Test fun openMeteoWithMissingFieldsGivesNoDataNotACrash() {
        val o = Json.parseToJsonElement(res("open_meteo_cordoba.json")).jsonObject
        val cur = o["current"]!!.jsonObject.toMutableMap().apply { remove("uv_index"); remove("visibility"); this["relative_humidity_2m"] = JsonPrimitive(null as String?) }
        val hourly = o["hourly"]!!.jsonObject.toMutableMap().apply { remove("precipitation_probability"); remove("uv_index") }
        val trimmed = JsonObject(o.toMutableMap().apply { this["current"] = JsonObject(cur); this["hourly"] = JsonObject(hourly); remove("daily_units") })
        val f = OpenMeteoSource { _, _ -> HttpResponse(200, "", emptyMap()) }.parse(trimmed, place, now)
        assertNull(f.current.uvIndex); assertNull(f.current.visibilityMeters); assertNull(f.current.humidity)
        assertNull(f.current.precipitationProbability)
        assertEquals(26.6, f.current.temperature, 0.0)
    }

    @Test fun openMeteoWithoutCurrentIsBadData() {
        val o = Json.parseToJsonElement(res("open_meteo_cordoba.json")).jsonObject
        try {
            OpenMeteoSource { _, _ -> HttpResponse(200, "", emptyMap()) }.parse(JsonObject(o - "current"), place, now)
            fail()
        } catch (e: FetchException) { assertEquals(FetchError.BAD_DATA, e.kind) }
    }

    @Test fun openMeteoTwoCitiesInOneCall() = runBlocking {
        val two = listOf(place, Place.of("Buenos Aires", -34.61, -58.38))
        var calls = 0
        val src = OpenMeteoSource { url, _ -> calls++; assertTrue(url.contains("latitude=-31.41,-34.61")); HttpResponse(200, res("open_meteo_two.json"), emptyMap()) }
        val list = src.fetch(two, now)
        assertEquals(1, calls)
        assertEquals(listOf("Córdoba", "Buenos Aires"), list.map { it.place.name })
        assertEquals("America/Argentina/Buenos_Aires", list[1].zoneId)
    }

    @Test fun openMeteoUrlUsesTwoDecimalsAndHttps() {
        val url = OpenMeteoSource { _, _ -> error("") }.url(listOf(Place.of("X", -31.41349, -64.18105)))
        assertTrue(url.startsWith("https://"))
        assertTrue(url.contains("latitude=-31.41&longitude=-64.18&"))
    }

    @Test fun metNorwayResponse() {
        val src = MetNorwaySource({ _, _ -> error("") }, "ZONDA/test", { "America/Argentina/Cordoba" })
        val f = src.parse(res("met_cordoba.json"), place, now)
        assertEquals(Source.MET_NORWAY, f.source)
        assertEquals(26.6, f.current.temperature, 0.0)
        assertTrue(f.current.uvIsClearSky)
        assertNull(f.current.visibilityMeters)
        assertFalse(f.hours.isEmpty())
        assertEquals(7.2, f.current.windSpeedKmh!!, 0.01)
        assertTrue(Validator.check(f, now) is Validator.Result.Valid)
    }

    @Test fun metNorwaySendsUserAgentAndRespectsExpires() = runBlocking {
        var calls = 0
        val src = MetNorwaySource({ url, h ->
            calls++
            assertEquals("ZONDA/test", h["User-Agent"])
            assertTrue(url.contains("lat=-31.41&lon=-64.18"))
            HttpResponse(200, res("met_cordoba.json"), mapOf("expires" to "Tue, 15 Dec 2026 14:31:47 GMT"))
        }, "ZONDA/test", { "America/Argentina/Cordoba" })
        src.fetch(listOf(place), now)
        src.fetch(listOf(place), now + 60_000)
        assertEquals(1, calls)
    }
}
