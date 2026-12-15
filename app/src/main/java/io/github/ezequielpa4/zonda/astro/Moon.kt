package io.github.ezequielpa4.zonda.astro

import java.time.Instant
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan

/**
 * La luna, sin datos de internet: fase, iluminación, próxima llena, salida y puesta.
 * Fórmulas de Meeus (capítulos 47 y 49), las mismas del widget de referencia.
 */
object Moon {
    enum class Phase { NEW, WAXING_CRESCENT, FIRST_QUARTER, WAXING_GIBBOUS, FULL, WANING_GIBBOUS, LAST_QUARTER, WANING_CRESCENT }

    data class State(
        /** Fracción del ciclo: 0 nueva, 0,5 llena. */
        val turn: Double,
        /** Fracción iluminada, de 0 a 1. */
        val lit: Double,
        val waxing: Boolean,
        val phase: Phase,
        val nextFull: Long,
    )

    private const val DAY = 86_400_000.0
    private const val R = PI / 180
    private const val MOON_0 = 10962.76
    private const val MONTH = 29.530588861

    /** Momento de la fase k (entero: nueva; ,25 cuarto creciente; ,5 llena; ,75 cuarto menguante). */
    fun phaseAt(k: Double): Long {
        val t = k / 1236.85
        val e = 1 - 0.002516 * t
        val q = round(((k % 1 + 1) % 1) * 4).toInt()
        val m = (2.5534 + 29.1053567 * k) * R
        val a = (201.5643 + 385.81693528 * k + 0.0107582 * t * t) * R
        val f = (160.7108 + 390.67050284 * k - 0.0016118 * t * t) * R
        val o = (124.7746 - 1.56375588 * k) * R
        val fix = if (q % 2 == 0) {
            val nq = q != 0
            (if (nq) -0.40614 else -0.4072) * sin(a) + (if (nq) 0.17302 else 0.17241) * e * sin(m) +
                (if (nq) 0.01614 else 0.01608) * sin(2 * a) + (if (nq) 0.01043 else 0.01039) * sin(2 * f) +
                (if (nq) 0.00734 else 0.00739) * e * sin(a - m) - (if (nq) 0.00515 else 0.00514) * e * sin(a + m) +
                (if (nq) 0.00209 else 0.00208) * e * e * sin(2 * m) -
                0.00111 * sin(a - 2 * f) - 0.00057 * sin(a + 2 * f) + 0.00056 * e * sin(2 * a + m) - 0.00042 * sin(3 * a) +
                0.00042 * e * sin(m + 2 * f) + 0.00038 * e * sin(m - 2 * f) - 0.00024 * e * sin(2 * a - m) - 0.00017 * sin(o)
        } else {
            -0.62801 * sin(a) + 0.17172 * e * sin(m) - 0.01183 * e * sin(a + m) + 0.00862 * sin(2 * a) + 0.00804 * sin(2 * f) +
                0.00454 * e * sin(a - m) + 0.00204 * e * e * sin(2 * m) - 0.0018 * sin(a - 2 * f) - 0.0007 * sin(a + 2 * f) -
                0.0004 * sin(3 * a) - 0.00034 * e * sin(2 * a - m) + 0.00032 * e * sin(m + 2 * f) + 0.00032 * e * sin(m - 2 * f) -
                0.00028 * e * e * sin(a + 2 * m) + 0.00027 * e * sin(2 * a + m) - 0.00017 * sin(o) +
                (if (q == 1) 1 else -1) * (0.00306 - 0.00038 * e * cos(m) + 0.00026 * cos(a))
        }
        return ((2451550.09766 + 29.530588861 * k + 0.00015437 * t * t + fix - 2440587.5) * DAY - 70000).toLong()
    }

    /** Las próximas n fases principales a partir de [now]: (momento, índice 0 nueva, 1 cuarto creciente, 2 llena, 3 cuarto menguante). */
    fun nextPhases(now: Long, n: Int = 4): List<Pair<Long, Int>> {
        var k = floor((now / DAY - MOON_0) / MONTH * 4) / 4 - 0.5
        while (phaseAt(k) <= now) k += 0.25
        return (0 until n).map { i ->
            val kk = k + i / 4.0
            phaseAt(kk) to (round(((kk % 1 + 1) % 1) * 4).toInt() % 4)
        }
    }

    /** Fracción iluminada por el ángulo entre la luna y el sol. */
    fun lit(ms: Long): Double {
        val n = ms / DAY + 2440587.5 - 2451545
        val t = n / 36525
        val d = 297.8502 + 445267.1115 * t
        val s = 357.5291 + 35999.0503 * t
        val a = 134.9634 + 477198.8676 * t
        fun sn(x: Double) = sin(x * R)
        return (1 - cos((d + 6.289 * sn(a) - 2.1 * sn(s) + 1.274 * sn(2 * d - a) + 0.658 * sn(2 * d) + 0.214 * sn(2 * a) + 0.11 * sn(d)) * R)) / 2
    }

    fun state(now: Long, zone: ZoneId): State {
        val (nextAt, q) = nextPhases(now, 1)[0]
        val k = round((nextAt / DAY - MOON_0) / MONTH * 4) / 4
        val before = phaseAt(k - 0.25)
        val turn = (((q - 1 + (now - before).toDouble() / (nextAt - before)) / 4) % 1 + 1) % 1
        fun day(t: Long) = Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
        val today = day(now)
        val main = arrayOf(Phase.NEW, Phase.FIRST_QUARTER, Phase.FULL, Phase.LAST_QUARTER)
        val between = arrayOf(Phase.WAXING_CRESCENT, Phase.WAXING_GIBBOUS, Phase.WANING_GIBBOUS, Phase.WANING_CRESCENT)
        val phase = when {
            day(nextAt) == today -> main[q]
            day(before) == today -> main[(q + 3) % 4]
            else -> between[floor(turn * 4).toInt().coerceIn(0, 3)]
        }
        val full = nextPhases(now, 4).first { it.second == 2 }.first
        return State(turn, lit(now), turn < 0.5, phase, full)
    }

    /** Altura de la luna sobre el horizonte en grados, con refracción y paralaje. */
    fun height(ms: Long, lat: Double, lon: Double): Double {
        fun s(x: Double) = sin(x * R)
        fun c(x: Double) = cos(x * R)
        val n = ms / DAY + 2440587.5 - 2451545
        val t = n / 36525
        val l = 218.3165 + 481267.8813 * t
        val d = 297.8502 + 445267.1115 * t
        val sm = 357.5291 + 35999.0503 * t
        val a = 134.9634 + 477198.8676 * t
        val f = 93.2721 + 483202.0175 * t
        val x = l + 6.289 * s(a) + 1.274 * s(2 * d - a) + 0.658 * s(2 * d) + 0.214 * s(2 * a) - 0.185 * s(sm) - 0.114 * s(2 * f) +
            0.059 * s(2 * d - 2 * a) + 0.057 * s(2 * d - sm - a) + 0.053 * s(2 * d + a) + 0.046 * s(2 * d - sm) - 0.041 * s(sm - a) -
            0.035 * s(d) - 0.03 * s(sm + a)
        val y = 5.128 * s(f) + 0.281 * s(a + f) + 0.278 * s(a - f) + 0.173 * s(2 * d - f) + 0.055 * s(2 * d - a + f) +
            0.046 * s(2 * d - a - f) + 0.033 * s(2 * d + f)
        val p = 0.9508 + 0.0518 * c(a) + 0.0095 * c(2 * d - a) + 0.0078 * c(2 * d) + 0.0028 * c(2 * a)
        val e = 23.439 - 0.013 * t
        val dec = asin(s(y) * c(e) + c(y) * s(e) * s(x)) / R
        val ra = atan2(s(x) * c(e) - tan(y * R) * s(e), c(x)) / R
        val h = 280.4606 + 360.98564737 * n + lon - ra
        return asin(s(lat) * s(dec) + c(lat) * c(dec) * c(h)) / R - 0.7275 * p + 0.567
    }

    /** Salida y puesta del día local: se busca de a 10 minutos desde la medianoche. Cualquiera puede faltar. */
    fun riseSet(dayStart: Long, lat: Double, lon: Double): Pair<Long?, Long?> {
        var rise: Long? = null
        var set: Long? = null
        val step = 600_000L
        var t = dayStart
        var a = height(t, lat, lon)
        while (t < dayStart + 24 * 3_600_000L && (rise == null || set == null)) {
            val b = height(t + step, lat, lon)
            if (a * b < 0) {
                val at = t + (step * a / (a - b)).toLong()
                if (a < 0) { if (rise == null) rise = at } else { if (set == null) set = at }
            }
            a = b
            t += step
        }
        return rise to set
    }
}
