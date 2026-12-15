package io.github.ezequielpa4.zonda.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

class AstroTest {
    private val cba = ZoneId.of("America/Argentina/Cordoba")
    private val lat = -31.41
    private val lon = -64.18
    private fun at(s: String) = LocalDateTime.parse(s).atZone(cba).toInstant().toEpochMilli()
    private fun local(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(cba).toLocalTime()
    private fun minutes(ms: Long) = local(ms).let { it.hour * 60 + it.minute }
    private fun hm(s: String) = s.split(":").let { it[0].toInt() * 60 + it[1].toInt() }

    /** Control del encargo: Córdoba, 12/12/2026 02:54 → 9 % iluminada, sale 08:57, se pone 23:14. */
    @Test fun moonCheckCordoba() {
        val now = at("2026-12-12T02:54")
        val lit = Moon.lit(now) * 100
        assertEquals(9.0, lit, 1.5)
        val (rise, set) = Moon.riseSet(at("2026-12-12T00:00"), lat, lon)
        assertTrue("salida ${local(rise!!)}", abs(minutes(rise) - hm("08:57")) <= 5)
        assertTrue("puesta ${local(set!!)}", abs(minutes(set) - hm("23:14")) <= 5)
        val st = Moon.state(now, cba)
        // Sale de mañana y se pone de noche, después del sol: es creciente (luna nueva el 9/12).
        assertEquals(Moon.Phase.WAXING_CRESCENT, st.phase)
        assertTrue(st.waxing)
    }

    @Test fun nextFullMoonAfterDecember15() {
        // Luna llena de diciembre de 2026: 24/12 alrededor de las 01:28 UTC (23/12 22:28 en Córdoba).
        val full = Moon.state(at("2026-12-15T12:00"), cba).nextFull
        val expected = at("2026-12-23T22:28")
        assertTrue("llena ${local(full)}", abs(full - expected) < 30 * 60_000L)
    }

    @Test fun sunCordobaDecember15() {
        val d = Sun.day(LocalDate.of(2026, 12, 15), lat, lon, cba)
        // Otras fuentes: amanece 06:06 y anochece 20:17 (hora de Argentina).
        assertTrue("amanece ${local(d.rise!!)}", abs(minutes(d.rise) - hm("06:06")) <= 3)
        assertTrue("anochece ${local(d.set!!)}", abs(minutes(d.set) - hm("20:17")) <= 3)
        assertTrue(d.isDay(at("2026-12-15T13:00")))
        assertTrue(!d.isDay(at("2026-12-15T22:00")))
    }

    @Test fun polarNightHasNoSunrise() {
        val d = Sun.day(LocalDate.of(2026, 12, 21), 78.2, 15.6, ZoneId.of("Arctic/Longyearbyen"))
        assertEquals(null, d.rise)
    }
}
